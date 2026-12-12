package app.nova.chat

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.nova.chat.data.AppRepository
import app.nova.chat.data.AppSettings
import app.nova.chat.data.Chat
import app.nova.chat.data.ChatMessage
import app.nova.chat.data.MessageRole
import app.nova.chat.data.ModelFetchResult
import app.nova.chat.data.Provider
import app.nova.chat.network.ChatClient
import app.nova.chat.network.StreamEvent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.util.UUID

class ChatViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = AppRepository(application)
    private val chatClient = ChatClient()
    private var streamJob: Job? = null
    private var stopRequested = false

    var providers by mutableStateOf(repository.loadProviders())
        private set

    var chats by mutableStateOf(repository.loadChats().sortedByDescending { it.updatedAt })
        private set

    var settings by mutableStateOf(repository.loadSettings())
        private set

    var activeChatId by mutableStateOf<String?>(chats.firstOrNull()?.id)
        private set

    var currentProviderId by mutableStateOf<String?>(null)
        private set

    var currentModel by mutableStateOf("")
        private set

    var isStreaming by mutableStateOf(false)
        private set

    var streamingMessageId by mutableStateOf<String?>(null)
        private set

    var notice by mutableStateOf<String?>(null)
        private set

    val activeChat: Chat?
        get() = chats.firstOrNull { it.id == activeChatId }

    val currentProvider: Provider?
        get() = providers.firstOrNull { it.id == currentProviderId } ?: providers.firstOrNull()

    val effectiveModel: String
        get() = currentModel.ifBlank { currentProvider?.model.orEmpty() }

    init {
        val initialChat = activeChat
        val rememberedProvider = providers.firstOrNull {
            it.id == (initialChat?.providerId ?: settings.lastProviderId)
        } ?: providers.firstOrNull()
        currentProviderId = rememberedProvider?.id
        currentModel = when {
            !initialChat?.model.isNullOrBlank() -> initialChat?.model.orEmpty()
            rememberedProvider?.id == settings.lastProviderId && settings.lastModel.isNotBlank() -> settings.lastModel
            rememberedProvider?.model?.isNotBlank() == true -> rememberedProvider?.model.orEmpty()
            else -> rememberedProvider?.models?.firstOrNull().orEmpty()
        }
    }

    fun selectChat(chatId: String) {
        val chat = chats.firstOrNull { it.id == chatId } ?: return
        activeChatId = chat.id
        val provider = providers.firstOrNull { it.id == chat.providerId }
        if (provider != null) {
            currentProviderId = provider.id
            currentModel = chat.model.ifBlank { provider.model }
        }
    }

    fun newChat() {
        activeChatId = null
        val provider = currentProvider ?: providers.firstOrNull()
        currentProviderId = provider?.id
        currentModel = provider?.model.orEmpty()
    }

    fun selectProvider(providerId: String) {
        val provider = providers.firstOrNull { it.id == providerId } ?: return
        currentProviderId = provider.id
        currentModel = provider.model.ifBlank { provider.models.firstOrNull().orEmpty() }
        persistSelection(provider.id, currentModel)
    }

    fun setModel(model: String) {
        currentModel = model
        persistSelection(currentProviderId, model)
    }

    private fun persistSelection(providerId: String?, model: String) {
        settings = settings.copy(lastProviderId = providerId, lastModel = model)
        repository.saveSettings(settings)
        val chat = activeChat
        if (chat != null && providerId != null) {
            replaceChat(chat.copy(providerId = providerId, model = model, updatedAt = chat.updatedAt))
        }
    }

    fun sendMessage(rawText: String) {
        val text = rawText.trim()
        if (text.isEmpty() || isStreaming) return
        val provider = currentProvider
        if (provider == null) {
            notice = "أضف مزوّدًا أولًا من الإعدادات."
            return
        }
        if (!provider.isConfigured) {
            notice = "أضف مفتاح API للمزوّد ثم أعد المحاولة."
            return
        }
        val model = effectiveModel.ifBlank { provider.model }
        if (model.isBlank()) {
            notice = "اكتب اسم الموديل المطلوب أولًا."
            return
        }

        var chat = activeChat
        if (chat == null) {
            chat = Chat(
                id = UUID.randomUUID().toString(),
                title = titleFrom(text),
                providerId = provider.id,
                model = model
            )
            chats = (listOf(chat) + chats)
            activeChatId = chat.id
        }

        val userMessage = ChatMessage(
            role = MessageRole.USER,
            content = text,
            providerName = provider.name,
            model = model
        )
        val updated = chat.copy(
            providerId = provider.id,
            model = model,
            messages = chat.messages + userMessage,
            updatedAt = System.currentTimeMillis()
        )
        replaceChat(updated)
        repository.saveChats(chats)
        startGeneration(updated.id, updated.messages, provider, model)
    }

    private fun startGeneration(
        chatId: String,
        context: List<ChatMessage>,
        provider: Provider,
        model: String
    ) {
        val assistantId = UUID.randomUUID().toString()
        val placeholder = ChatMessage(
            id = assistantId,
            role = MessageRole.ASSISTANT,
            content = "",
            providerName = provider.name,
            model = model
        )
        updateChat(chatId) { chat ->
            chat.copy(messages = chat.messages + placeholder, updatedAt = System.currentTimeMillis())
        }

        isStreaming = true
        streamingMessageId = assistantId
        stopRequested = false
        val content = StringBuilder()
        val reasoning = StringBuilder()

        streamJob = viewModelScope.launch {
            var failure: String? = null
            try {
                chatClient.streamChat(
                    provider = provider,
                    model = model,
                    history = context,
                    systemPrompt = settings.systemPrompt,
                    temperature = settings.temperature,
                    contextLimit = settings.contextLimit
                ).collect { event ->
                    when (event) {
                        is StreamEvent.Delta -> {
                            content.append(event.text)
                            reasoning.append(event.reasoning)
                            updateMessage(chatId, assistantId) { message ->
                                message.copy(
                                    content = content.toString(),
                                    reasoning = reasoning.toString()
                                )
                            }
                        }
                        is StreamEvent.Failure -> failure = event.message
                        StreamEvent.Complete -> Unit
                    }
                }
            } catch (_: CancellationException) {
                // The partial reply is kept and marked as stopped below.
            } finally {
                val wasStopped = stopRequested
                updateMessage(chatId, assistantId) { message ->
                    when {
                        failure != null && content.isBlank() -> message.copy(
                            content = failure.orEmpty(),
                            reasoning = reasoning.toString(),
                            isError = true
                        )
                        failure != null -> message.copy(
                            content = content.toString() + "\n\n> ⚠️ " + failure.orEmpty(),
                            reasoning = reasoning.toString()
                        )
                        wasStopped -> message.copy(
                            content = content.toString().ifBlank { "تم إيقاف الرد قبل وصول نص." },
                            reasoning = reasoning.toString(),
                            stopped = content.isNotBlank()
                        )
                        content.isBlank() && reasoning.isBlank() -> message.copy(
                            content = "لم يصل أي نص من المزوّد. جرّب موديلًا آخر أو تحقق من الرابط.",
                            isError = true
                        )
                        else -> message.copy(
                            content = content.toString(),
                            reasoning = reasoning.toString()
                        )
                    }
                }
                isStreaming = false
                streamingMessageId = null
                stopRequested = false
                repository.saveChats(chats)
            }
        }
    }

    fun stopStreaming() {
        if (!isStreaming) return
        stopRequested = true
        chatClient.cancel()
        streamJob?.cancel()
        streamJob = null
    }

    fun regenerateLast() {
        if (isStreaming) return
        val chat = activeChat ?: return
        val lastAssistantIndex = chat.messages.indexOfLast { it.role == MessageRole.ASSISTANT }
        if (lastAssistantIndex < 0) return
        val context = chat.messages.take(lastAssistantIndex)
        if (context.none { it.role == MessageRole.USER && !it.isError }) return
        val provider = providers.firstOrNull { it.id == (chat.providerId ?: currentProviderId) }
            ?: currentProvider ?: return
        val model = chat.model.ifBlank { effectiveModel }.ifBlank { provider.model }
        val cleaned = chat.copy(messages = context, updatedAt = System.currentTimeMillis())
        replaceChat(cleaned)
        startGeneration(cleaned.id, context, provider, model)
    }

    fun renameChat(chatId: String, title: String) {
        val clean = title.trim().ifBlank { "محادثة بدون عنوان" }
        updateChat(chatId) { it.copy(title = clean) }
        repository.saveChats(chats)
    }

    fun deleteChat(chatId: String) {
        chats = chats.filterNot { it.id == chatId }
        if (activeChatId == chatId) activeChatId = chats.firstOrNull()?.id
        repository.saveChats(chats)
    }

    fun clearChats() {
        chats = emptyList()
        activeChatId = null
        repository.clearChats()
    }

    fun addOrUpdateProvider(provider: Provider) {
        val index = providers.indexOfFirst { it.id == provider.id }
        providers = if (index >= 0) {
            providers.toMutableList().also { it[index] = provider }
        } else {
            providers + provider
        }
        repository.saveProviders(providers)
        if (currentProviderId == null || index < 0) {
            currentProviderId = provider.id
            currentModel = provider.model.ifBlank { provider.models.firstOrNull().orEmpty() }
            persistSelection(provider.id, currentModel)
        }
    }

    fun deleteProvider(providerId: String) {
        providers = providers.filterNot { it.id == providerId }
        repository.saveProviders(providers)
        if (currentProviderId == providerId) {
            val replacement = providers.firstOrNull()
            currentProviderId = replacement?.id
            currentModel = replacement?.model.orEmpty()
            if (replacement != null) persistSelection(replacement.id, currentModel)
        }
    }

    fun updateSettings(newSettings: AppSettings) {
        settings = newSettings
        repository.saveSettings(settings)
    }

    fun fetchModels(provider: Provider, callback: (ModelFetchResult) -> Unit) {
        viewModelScope.launch {
            callback(chatClient.fetchModels(provider))
        }
    }

    fun consumeNotice() {
        notice = null
    }

    fun showNotice(message: String) {
        notice = message
    }

    fun exportJson(): String = repository.exportJson()

    fun storageBytes(): Long = repository.storageBytes()

    private fun titleFrom(text: String): String {
        val singleLine = text.replace(Regex("\\s+"), " ").trim()
        return if (singleLine.length <= 52) singleLine else singleLine.take(52).trimEnd() + "…"
    }

    private fun replaceChat(chat: Chat) {
        chats = (chats.filterNot { it.id == chat.id } + chat).sortedByDescending { it.updatedAt }
    }

    private fun updateChat(chatId: String, transform: (Chat) -> Chat) {
        chats = chats.map { chat -> if (chat.id == chatId) transform(chat) else chat }
            .sortedByDescending { it.updatedAt }
    }

    private fun updateMessage(chatId: String, messageId: String, transform: (ChatMessage) -> ChatMessage) {
        updateChat(chatId) { chat ->
            chat.copy(
                messages = chat.messages.map { message ->
                    if (message.id == messageId) transform(message) else message
                }
            )
        }
    }

    override fun onCleared() {
        chatClient.cancel()
        super.onCleared()
    }
}
