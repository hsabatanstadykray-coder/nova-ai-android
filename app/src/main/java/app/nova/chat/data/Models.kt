package app.nova.chat.data

import androidx.compose.runtime.Immutable
import java.util.UUID

enum class ProviderType {
    OPENAI,
    GEMINI
}

@Immutable
data class Provider(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val type: ProviderType,
    val baseUrl: String,
    val apiKey: String = "",
    val model: String,
    val models: List<String> = emptyList(),
    val colorHex: String = "#8B7CFF",
    val mark: String = "AI"
) {
    val allModels: List<String>
        get() = (listOf(model) + models).map { it.trim() }.filter { it.isNotEmpty() }.distinct()

    val isConfigured: Boolean
        get() = apiKey.isNotBlank() || isLocalEndpoint()

    private fun isLocalEndpoint(): Boolean {
        val url = baseUrl.lowercase()
        return url.contains("127.0.0.1") ||
            url.contains("localhost") ||
            url.contains("0.0.0.0") ||
            url.contains("10.0.2.2")
    }
}

enum class MessageRole {
    USER,
    ASSISTANT,
    SYSTEM
}

@Immutable
data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val role: MessageRole,
    val content: String,
    val reasoning: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val providerName: String = "",
    val model: String = "",
    val isError: Boolean = false,
    val stopped: Boolean = false
)

@Immutable
data class Chat(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "محادثة جديدة",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val providerId: String? = null,
    val model: String = "",
    val messages: List<ChatMessage> = emptyList()
)

@Immutable
data class AppSettings(
    val systemPrompt: String = "",
    val temperature: Float = 0.7f,
    val showReasoning: Boolean = true,
    val contextLimit: Int = 30,
    val themeMode: String = "dark",
    val lastProviderId: String? = null,
    val lastModel: String = ""
)

data class ModelFetchResult(
    val models: List<String> = emptyList(),
    val error: String? = null
)
