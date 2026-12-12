package app.nova.chat.network

import app.nova.chat.data.ChatMessage
import app.nova.chat.data.MessageRole
import app.nova.chat.data.ModelFetchResult
import app.nova.chat.data.Provider
import app.nova.chat.data.ProviderType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.job
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okio.BufferedSource
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

sealed interface StreamEvent {
    data class Delta(val text: String = "", val reasoning: String = "") : StreamEvent
    data object Complete : StreamEvent
    data class Failure(val message: String) : StreamEvent
}

class ChatClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .retryOnConnectionFailure(true)
        .build()

    @Volatile
    private var activeCall: Call? = null

    fun cancel() {
        activeCall?.cancel()
    }

    fun streamChat(
        provider: Provider,
        model: String,
        history: List<ChatMessage>,
        systemPrompt: String,
        temperature: Float,
        contextLimit: Int
    ): Flow<StreamEvent> = flow {
        if (provider.baseUrl.isBlank()) {
            emit(StreamEvent.Failure("رابط API فارغ. أضف رابط المزوّد من الإعدادات."))
            return@flow
        }
        if (model.isBlank()) {
            emit(StreamEvent.Failure("لم يتم اختيار موديل. اكتب اسم الموديل أولًا."))
            return@flow
        }
        if (provider.apiKey.isBlank() && !provider.isConfigured) {
            emit(StreamEvent.Failure("أضف مفتاح API لهذا المزوّد من الإعدادات ثم أعد المحاولة."))
            return@flow
        }

        val request = when (provider.type) {
            ProviderType.OPENAI -> openAiRequest(provider, model, history, systemPrompt, temperature, contextLimit)
            ProviderType.GEMINI -> geminiRequest(provider, model, history, systemPrompt, temperature, contextLimit)
        }

        val call = client.newCall(request)
        activeCall = call
        val cancellation = currentCoroutineContext().job.invokeOnCompletion { call.cancel() }
        try {
            call.execute().use { response ->
                if (!response.isSuccessful) {
                    val message = responseErrorMessage(response.code, response.body?.string().orEmpty())
                    emit(StreamEvent.Failure(message))
                    return@use
                }
                val body = response.body ?: run {
                    emit(StreamEvent.Failure("أعاد الخادم استجابة فارغة."))
                    return@use
                }
                val contentType = response.header("Content-Type").orEmpty().lowercase()
                val source = body.source()
                if (contentType.contains("application/json") && !contentType.contains("event-stream")) {
                    when (provider.type) {
                        ProviderType.OPENAI -> parseOpenAiJson(source.readUtf8())
                        ProviderType.GEMINI -> parseGeminiJson(source.readUtf8())
                    }.forEach { emit(it) }
                } else if (provider.type == ProviderType.OPENAI) {
                    parseOpenAiStream(source, this)
                } else {
                    parseGeminiStream(source, this)
                }
                emit(StreamEvent.Complete)
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: UnknownHostException) {
            emit(StreamEvent.Failure("تعذر الاتصال بالخادم. تحقق من الرابط والإنترنت."))
        } catch (error: SocketTimeoutException) {
            emit(StreamEvent.Failure("انتهت مهلة الاتصال بالخادم. حاول مرة أخرى."))
        } catch (error: IOException) {
            if (currentCoroutineContext().isActive) {
                emit(StreamEvent.Failure(networkMessage(error)))
            }
        } catch (error: Exception) {
            emit(StreamEvent.Failure(error.message ?: "حدث خطأ غير متوقع أثناء الاتصال."))
        } finally {
            cancellation.dispose()
            if (activeCall === call) activeCall = null
        }
    }.flowOn(Dispatchers.IO)

    suspend fun fetchModels(provider: Provider): ModelFetchResult = withContext(Dispatchers.IO) {
        if (provider.baseUrl.isBlank()) {
            return@withContext ModelFetchResult(error = "أضف رابط API أولًا.")
        }
        val url = when (provider.type) {
            ProviderType.OPENAI -> modelsUrl(provider.baseUrl)
            ProviderType.GEMINI -> modelsUrl(provider.baseUrl) + "?pageSize=200"
        }
        val requestBuilder = Request.Builder().url(url).get()
        when (provider.type) {
            ProviderType.OPENAI -> {
                if (provider.apiKey.isNotBlank()) {
                    requestBuilder.header("Authorization", "Bearer ${provider.apiKey.trim()}")
                }
                requestBuilder.header("Accept", "application/json")
            }
            ProviderType.GEMINI -> {
                if (provider.apiKey.isNotBlank()) {
                    requestBuilder.header("x-goog-api-key", provider.apiKey.trim())
                }
                requestBuilder.header("Accept", "application/json")
            }
        }
        val call = client.newCall(requestBuilder.build())
        activeCall = call
        try {
            call.execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext ModelFetchResult(error = responseErrorMessage(response.code, raw))
                }
                val models = when (provider.type) {
                    ProviderType.OPENAI -> parseOpenAiModels(raw)
                    ProviderType.GEMINI -> parseGeminiModels(raw)
                }
                if (models.isEmpty()) {
                    ModelFetchResult(error = "لم يعد الخادم أي موديلات. يمكنك كتابة اسم الموديل يدويًا.")
                } else {
                    ModelFetchResult(models = models.distinct().sorted())
                }
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            ModelFetchResult(error = networkMessage(error))
        } finally {
            if (activeCall === call) activeCall = null
        }
    }

    private fun openAiRequest(
        provider: Provider,
        model: String,
        history: List<ChatMessage>,
        systemPrompt: String,
        temperature: Float,
        contextLimit: Int
    ): Request {
        val body = JSONObject()
            .put("model", model)
            .put("stream", true)
            .put("messages", openAiMessages(history, systemPrompt, contextLimit))
        if (supportsTemperature(model)) body.put("temperature", temperature.toDouble())

        val request = Request.Builder()
            .url(chatCompletionsUrl(provider.baseUrl))
            .post(body.toString().toRequestBody(JSON))
            .header("Accept", "text/event-stream")
        if (provider.apiKey.isNotBlank()) {
            request.header("Authorization", "Bearer ${provider.apiKey.trim()}")
        }
        if (provider.baseUrl.contains("openrouter.ai", ignoreCase = true)) {
            request.header("X-Title", "Nova AI")
        }
        return request.build()
    }

    private fun geminiRequest(
        provider: Provider,
        model: String,
        history: List<ChatMessage>,
        systemPrompt: String,
        temperature: Float,
        contextLimit: Int
    ): Request {
        val cleanModel = model.trim().removePrefix("models/")
        val body = JSONObject()
            .put("contents", geminiContents(history, contextLimit))
            .put(
                "generationConfig",
                JSONObject().put("temperature", temperature.toDouble())
            )
        if (systemPrompt.isNotBlank()) {
            body.put(
                "systemInstruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt)))
            )
        }

        val request = Request.Builder()
            .url(geminiStreamUrl(provider.baseUrl, cleanModel))
            .post(body.toString().toRequestBody(JSON))
            .header("Accept", "text/event-stream")
        if (provider.apiKey.isNotBlank()) {
            request.header("x-goog-api-key", provider.apiKey.trim())
        }
        return request.build()
    }

    private suspend fun parseOpenAiStream(source: BufferedSource, collector: FlowCollector<StreamEvent>) {
        while (true) {
            currentCoroutineContext().ensureActive()
            val line = source.readUtf8Line() ?: break
            val trimmed = line.trim()
            if (!trimmed.startsWith("data:")) continue
            val payload = trimmed.removePrefix("data:").trim()
            if (payload.isEmpty() || payload == "[DONE]") continue
            val json = runCatching { JSONObject(payload) }.getOrNull() ?: continue
            json.optJSONObject("error")?.let { error ->
                throw IllegalStateException(error.optString("message", "أعاد المزوّد خطأ غير معروف."))
            }
            val choices = json.optJSONArray("choices") ?: continue
            if (choices.length() == 0) continue
            val choice = choices.optJSONObject(0) ?: continue
            val delta = choice.optJSONObject("delta") ?: choice.optJSONObject("message")
            if (delta != null) {
                val text = delta.optString("content", "")
                val reasoning = delta.optString("reasoning_content", "")
                    .ifBlank { delta.optString("reasoning", "") }
                if (text.isNotEmpty() || reasoning.isNotEmpty()) {
                    collector.emit(StreamEvent.Delta(text = text, reasoning = reasoning))
                }
            }
        }
    }

    private suspend fun parseGeminiStream(source: BufferedSource, collector: FlowCollector<StreamEvent>) {
        while (true) {
            currentCoroutineContext().ensureActive()
            val line = source.readUtf8Line() ?: break
            val trimmed = line.trim()
            if (!trimmed.startsWith("data:")) continue
            val payload = trimmed.removePrefix("data:").trim()
            if (payload.isEmpty()) continue
            val json = runCatching { JSONObject(payload) }.getOrNull() ?: continue
            extractGemini(json).forEach { collector.emit(it) }
        }
    }

    private fun parseOpenAiJson(raw: String): List<StreamEvent> {
        val json = JSONObject(raw)
        json.optJSONObject("error")?.let { error ->
            return listOf(StreamEvent.Failure(error.optString("message", "أعاد المزوّد خطأ غير معروف.")))
        }
        val choice = json.optJSONArray("choices")?.optJSONObject(0)
            ?: return listOf(StreamEvent.Failure("لم يتم العثور على نص في استجابة المزوّد."))
        val message = choice.optJSONObject("message") ?: choice.optJSONObject("delta")
            ?: return listOf(StreamEvent.Failure("لم يتم العثور على نص في استجابة المزوّد."))
        val text = message.optString("content", "")
        val reasoning = message.optString("reasoning_content", "")
            .ifBlank { message.optString("reasoning", "") }
        return buildList {
            if (text.isNotEmpty() || reasoning.isNotEmpty()) add(StreamEvent.Delta(text, reasoning))
        }
    }

    private fun parseGeminiJson(raw: String): List<StreamEvent> {
        val trimmed = raw.trim()
        if (trimmed.startsWith("[")) {
            val array = JSONArray(trimmed)
            return buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    addAll(extractGemini(item))
                }
            }
        }
        return extractGemini(JSONObject(trimmed))
    }

    private fun extractGemini(json: JSONObject): List<StreamEvent> {
        json.optJSONObject("error")?.let { error ->
            return listOf(StreamEvent.Failure(error.optString("message", "أعاد Gemini خطأ غير معروف.")))
        }
        val candidate = json.optJSONArray("candidates")?.optJSONObject(0) ?: return emptyList()
        val parts = candidate.optJSONObject("content")?.optJSONArray("parts") ?: return emptyList()
        val text = StringBuilder()
        val reasoning = StringBuilder()
        for (index in 0 until parts.length()) {
            val part = parts.optJSONObject(index) ?: continue
            val value = part.optString("text", "")
            if (value.isBlank()) continue
            if (part.optBoolean("thought", false)) reasoning.append(value) else text.append(value)
        }
        if (text.isEmpty() && reasoning.isEmpty()) return emptyList()
        return listOf(StreamEvent.Delta(text.toString(), reasoning.toString()))
    }

    private fun openAiMessages(
        history: List<ChatMessage>,
        systemPrompt: String,
        contextLimit: Int
    ): JSONArray {
        val array = JSONArray()
        if (systemPrompt.isNotBlank()) {
            array.put(JSONObject().put("role", "system").put("content", systemPrompt))
        }
        history.asSequence()
            .filter { !it.isError && it.content.isNotBlank() && it.role != MessageRole.SYSTEM }
            .toList()
            .takeLast(contextLimit.coerceIn(4, 100))
            .forEach { message ->
                array.put(
                    JSONObject()
                        .put("role", if (message.role == MessageRole.ASSISTANT) "assistant" else "user")
                        .put("content", message.content)
                )
            }
        return array
    }

    private fun geminiContents(history: List<ChatMessage>, contextLimit: Int): JSONArray {
        val contents = JSONArray()
        var lastRole = ""
        var lastParts: JSONArray? = null
        history.asSequence()
            .filter { !it.isError && it.content.isNotBlank() && it.role != MessageRole.SYSTEM }
            .toList()
            .takeLast(contextLimit.coerceIn(4, 100))
            .forEach { message ->
                val role = if (message.role == MessageRole.ASSISTANT) "model" else "user"
                val part = JSONObject().put("text", message.content)
                if (role == lastRole && lastParts != null) {
                    lastParts?.put(part)
                } else {
                    val parts = JSONArray().put(part)
                    contents.put(JSONObject().put("role", role).put("parts", parts))
                    lastRole = role
                    lastParts = parts
                }
            }
        return contents
    }

    private fun parseOpenAiModels(raw: String): List<String> {
        val root = JSONObject(raw)
        val array = root.optJSONArray("data") ?: root.optJSONArray("models") ?: return emptyList()
        return buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val id = item.optString("id").ifBlank { item.optString("name") }.trim()
                if (id.isNotBlank()) add(id.removePrefix("models/"))
            }
        }
    }

    private fun parseGeminiModels(raw: String): List<String> {
        val root = JSONObject(raw)
        val array = root.optJSONArray("models") ?: return emptyList()
        return buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val methods = item.optJSONArray("supportedGenerationMethods")
                var supportsChat = methods == null
                if (methods != null) {
                    for (methodIndex in 0 until methods.length()) {
                        if (methods.optString(methodIndex) == "generateContent") supportsChat = true
                    }
                }
                if (!supportsChat) continue
                val name = item.optString("name").removePrefix("models/").trim()
                if (name.isNotBlank()) add(name)
            }
        }
    }

    private fun responseErrorMessage(code: Int, raw: String): String {
        val serverMessage = runCatching {
            val json = JSONObject(raw)
            val error = json.optJSONObject("error")
            error?.optString("message")?.takeIf { it.isNotBlank() }
                ?: json.optString("message").takeIf { it.isNotBlank() }
                ?: json.optString("detail").takeIf { it.isNotBlank() }
        }.getOrNull()
        val prefix = when (code) {
            400 -> "طلب غير صالح"
            401 -> "مفتاح API غير صالح أو منتهي"
            402 -> "الرصيد غير كافٍ"
            403 -> "الوصول مرفوض لهذا الموديل"
            404 -> "الرابط أو اسم الموديل غير صحيح"
            408 -> "انتهت مهلة الخادم"
            413 -> "الطلب أكبر من الحد المسموح"
            429 -> "تم تجاوز الحد أو الحصة"
            in 500..599 -> "خطأ مؤقت في خادم المزوّد"
            else -> "فشل الطلب (HTTP $code)"
        }
        return if (serverMessage.isNullOrBlank()) prefix else "$prefix: $serverMessage"
    }

    private fun networkMessage(error: Throwable): String = when (error) {
        is UnknownHostException -> "تعذر الوصول إلى الخادم. تحقق من الرابط والإنترنت."
        is SocketTimeoutException -> "انتهت مهلة الاتصال. حاول مرة أخرى."
        else -> error.message?.takeIf { it.isNotBlank() }
            ?: "تعذر إكمال الطلب. تحقق من اتصالك وإعدادات المزوّد."
    }

    private fun supportsTemperature(model: String): Boolean {
        val id = model.lowercase()
        return !(id.startsWith("o1") || id.startsWith("o3") || id.startsWith("o4") ||
            id.startsWith("gpt-5") || id.contains("reasoner") || id.startsWith("grok-4"))
    }

    private fun chatCompletionsUrl(baseUrl: String): String {
        val trimmed = baseUrl.trim().trimEnd('/')
        return if (trimmed.endsWith("/chat/completions")) trimmed else "$trimmed/chat/completions"
    }

    private fun modelsUrl(baseUrl: String): String {
        val trimmed = baseUrl.trim().trimEnd('/')
        return if (trimmed.endsWith("/models")) trimmed else "$trimmed/models"
    }

    private fun geminiStreamUrl(baseUrl: String, model: String): String {
        val trimmed = baseUrl.trim().trimEnd('/')
        return "$trimmed/models/$model:streamGenerateContent?alt=sse"
    }

    private companion object {
        val JSON = "application/json; charset=utf-8".toMediaType()
    }
}
