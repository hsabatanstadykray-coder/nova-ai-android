package app.nova.chat.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class AppRepository(context: Context) {
    private val prefs = context.getSharedPreferences("nova_ai_prefs", Context.MODE_PRIVATE)

    fun loadProviders(): List<Provider> {
        if (!prefs.contains(KEY_PROVIDERS)) {
            val defaults = ProviderPresets.defaultProviders()
            saveProviders(defaults)
            return defaults
        }
        return runCatching {
            val array = JSONArray(prefs.getString(KEY_PROVIDERS, "[]") ?: "[]")
            List(array.length()) { index -> providerFromJson(array.getJSONObject(index)) }
        }.getOrDefault(emptyList())
    }

    fun saveProviders(providers: List<Provider>): Boolean = runCatching {
        val array = JSONArray()
        providers.forEach { array.put(providerToJson(it)) }
        prefs.edit().putString(KEY_PROVIDERS, array.toString()).apply()
        true
    }.getOrDefault(false)

    fun loadChats(): List<Chat> = runCatching {
        val array = JSONArray(prefs.getString(KEY_CHATS, "[]") ?: "[]")
        List(array.length()) { index -> chatFromJson(array.getJSONObject(index)) }
            .sortedByDescending { it.updatedAt }
    }.getOrDefault(emptyList())

    fun saveChats(chats: List<Chat>): Boolean = runCatching {
        val array = JSONArray()
        chats.sortedByDescending { it.updatedAt }.forEach { array.put(chatToJson(it)) }
        prefs.edit().putString(KEY_CHATS, array.toString()).apply()
        true
    }.getOrDefault(false)

    fun loadSettings(): AppSettings = runCatching {
        val raw = prefs.getString(KEY_SETTINGS, null) ?: return@runCatching AppSettings()
        val json = JSONObject(raw)
        AppSettings(
            systemPrompt = json.optString("systemPrompt", ""),
            temperature = json.optDouble("temperature", 0.7).toFloat().coerceIn(0f, 2f),
            showReasoning = json.optBoolean("showReasoning", true),
            contextLimit = json.optInt("contextLimit", 30).coerceIn(4, 100),
            themeMode = json.optString("themeMode", "dark"),
            lastProviderId = json.optString("lastProviderId").takeIf { it.isNotBlank() },
            lastModel = json.optString("lastModel", "")
        )
    }.getOrDefault(AppSettings())

    fun saveSettings(settings: AppSettings): Boolean = runCatching {
        val json = JSONObject()
            .put("systemPrompt", settings.systemPrompt)
            .put("temperature", settings.temperature.toDouble())
            .put("showReasoning", settings.showReasoning)
            .put("contextLimit", settings.contextLimit)
            .put("themeMode", settings.themeMode)
            .put("lastProviderId", settings.lastProviderId ?: "")
            .put("lastModel", settings.lastModel)
        prefs.edit().putString(KEY_SETTINGS, json.toString()).apply()
        true
    }.getOrDefault(false)

    fun clearChats(): Boolean = runCatching {
        prefs.edit().remove(KEY_CHATS).apply()
        true
    }.getOrDefault(false)

    fun clearEverything(): Boolean = runCatching {
        prefs.edit().clear().apply()
        true
    }.getOrDefault(false)

    fun exportJson(): String {
        val root = JSONObject()
        root.put("app", "Nova AI")
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())

        val providerArray = JSONArray()
        loadProviders().forEach {
            providerArray.put(providerToJson(it).put("apiKey", ""))
        }
        root.put("providers", providerArray)

        val chatArray = JSONArray()
        loadChats().forEach { chatArray.put(chatToJson(it)) }
        root.put("chats", chatArray)

        val settings = loadSettings()
        root.put(
            "settings",
            JSONObject()
                .put("systemPrompt", settings.systemPrompt)
                .put("temperature", settings.temperature.toDouble())
                .put("showReasoning", settings.showReasoning)
                .put("contextLimit", settings.contextLimit)
                .put("themeMode", settings.themeMode)
        )
        return root.toString(2)
    }

    fun storageBytes(): Long {
        var total = 0L
        listOf(KEY_PROVIDERS, KEY_CHATS, KEY_SETTINGS).forEach { key ->
            val value = prefs.getString(key, null)
            if (value != null) total += value.length.toLong() * 2L
        }
        return total
    }

    private fun providerToJson(provider: Provider): JSONObject {
        val models = JSONArray()
        provider.models.forEach { models.put(it) }
        return JSONObject()
            .put("id", provider.id)
            .put("name", provider.name)
            .put("type", provider.type.name)
            .put("baseUrl", provider.baseUrl)
            .put("apiKey", provider.apiKey)
            .put("model", provider.model)
            .put("models", models)
            .put("colorHex", provider.colorHex)
            .put("mark", provider.mark)
    }

    private fun providerFromJson(json: JSONObject): Provider {
        val models = mutableListOf<String>()
        json.optJSONArray("models")?.let { array ->
            for (index in 0 until array.length()) {
                val model = array.optString(index).trim()
                if (model.isNotEmpty()) models.add(model)
            }
        }
        val model = json.optString("model").trim()
        if (model.isNotEmpty() && model !in models) models.add(0, model)
        return Provider(
            id = json.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
            name = json.optString("name", "مزوّد"),
            type = runCatching { ProviderType.valueOf(json.optString("type", "OPENAI")) }
                .getOrDefault(ProviderType.OPENAI),
            baseUrl = json.optString("baseUrl", ""),
            apiKey = json.optString("apiKey", ""),
            model = model,
            models = models.distinct(),
            colorHex = json.optString("colorHex", "#8B7CFF"),
            mark = json.optString("mark", "AI").take(3)
        )
    }

    private fun chatToJson(chat: Chat): JSONObject {
        val messages = JSONArray()
        chat.messages.forEach { message ->
            messages.put(
                JSONObject()
                    .put("id", message.id)
                    .put("role", message.role.name)
                    .put("content", message.content)
                    .put("reasoning", message.reasoning)
                    .put("createdAt", message.createdAt)
                    .put("providerName", message.providerName)
                    .put("model", message.model)
                    .put("isError", message.isError)
                    .put("stopped", message.stopped)
            )
        }
        return JSONObject()
            .put("id", chat.id)
            .put("title", chat.title)
            .put("createdAt", chat.createdAt)
            .put("updatedAt", chat.updatedAt)
            .put("providerId", chat.providerId ?: JSONObject.NULL)
            .put("model", chat.model)
            .put("messages", messages)
    }

    private fun chatFromJson(json: JSONObject): Chat {
        val messages = mutableListOf<ChatMessage>()
        json.optJSONArray("messages")?.let { array ->
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                messages.add(
                    ChatMessage(
                        id = item.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                        role = runCatching { MessageRole.valueOf(item.optString("role", "USER")) }
                            .getOrDefault(MessageRole.USER),
                        content = item.optString("content", ""),
                        reasoning = item.optString("reasoning", ""),
                        createdAt = item.optLong("createdAt", System.currentTimeMillis()),
                        providerName = item.optString("providerName", ""),
                        model = item.optString("model", ""),
                        isError = item.optBoolean("isError", false),
                        stopped = item.optBoolean("stopped", false)
                    )
                )
            }
        }
        return Chat(
            id = json.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
            title = json.optString("title", "محادثة جديدة"),
            createdAt = json.optLong("createdAt", System.currentTimeMillis()),
            updatedAt = json.optLong("updatedAt", System.currentTimeMillis()),
            providerId = if (json.isNull("providerId")) null else json.optString("providerId").ifBlank { null },
            model = json.optString("model", ""),
            messages = messages
        )
    }

    private companion object {
        const val KEY_PROVIDERS = "providers_v1"
        const val KEY_CHATS = "chats_v1"
        const val KEY_SETTINGS = "settings_v1"
    }
}
