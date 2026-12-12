package app.nova.chat.data

import java.util.UUID

data class ProviderPreset(
    val key: String,
    val name: String,
    val type: ProviderType,
    val baseUrl: String,
    val model: String,
    val models: List<String>,
    val colorHex: String,
    val mark: String
)

object ProviderPresets {
    val all = listOf(
        ProviderPreset(
            key = "openai",
            name = "OpenAI",
            type = ProviderType.OPENAI,
            baseUrl = "https://api.openai.com/v1",
            model = "gpt-4o-mini",
            models = listOf("gpt-4o-mini", "gpt-4o", "gpt-4.1-mini", "gpt-4.1", "o3-mini"),
            colorHex = "#10A37F",
            mark = "AI"
        ),
        ProviderPreset(
            key = "openrouter",
            name = "OpenRouter",
            type = ProviderType.OPENAI,
            baseUrl = "https://openrouter.ai/api/v1",
            model = "openrouter/auto",
            models = listOf(
                "openrouter/auto",
                "openai/gpt-4o-mini",
                "anthropic/claude-3.5-sonnet",
                "google/gemini-2.0-flash-001",
                "deepseek/deepseek-chat"
            ),
            colorHex = "#7C6CFF",
            mark = "OR"
        ),
        ProviderPreset(
            key = "nvidia",
            name = "NVIDIA",
            type = ProviderType.OPENAI,
            baseUrl = "https://integrate.api.nvidia.com/v1",
            model = "meta/llama-3.1-70b-instruct",
            models = listOf(
                "meta/llama-3.1-8b-instruct",
                "meta/llama-3.1-70b-instruct",
                "nvidia/llama-3.1-nemotron-70b-instruct",
                "mistralai/mistral-7b-instruct-v0.3"
            ),
            colorHex = "#76B900",
            mark = "NV"
        ),
        ProviderPreset(
            key = "xai",
            name = "Grok / xAI",
            type = ProviderType.OPENAI,
            baseUrl = "https://api.x.ai/v1",
            model = "grok-3-mini",
            models = listOf("grok-3-mini", "grok-3", "grok-2-1212"),
            colorHex = "#E8E9EE",
            mark = "X"
        ),
        ProviderPreset(
            key = "deepseek",
            name = "DeepSeek",
            type = ProviderType.OPENAI,
            baseUrl = "https://api.deepseek.com/v1",
            model = "deepseek-chat",
            models = listOf("deepseek-chat", "deepseek-reasoner"),
            colorHex = "#4D6BFE",
            mark = "DS"
        ),
        ProviderPreset(
            key = "gemini",
            name = "Google Gemini",
            type = ProviderType.GEMINI,
            baseUrl = "https://generativelanguage.googleapis.com/v1beta",
            model = "gemini-2.5-flash",
            models = listOf("gemini-2.5-flash", "gemini-2.5-pro", "gemini-2.0-flash"),
            colorHex = "#4285F4",
            mark = "G"
        ),
        ProviderPreset(
            key = "custom",
            name = "مزوّد مخصص",
            type = ProviderType.OPENAI,
            baseUrl = "",
            model = "",
            models = emptyList(),
            colorHex = "#22C7A9",
            mark = "+"
        )
    )

    fun defaultProviders(): List<Provider> = all
        .filter { it.key != "custom" }
        .map { preset ->
            Provider(
                id = "preset-" + preset.key + "-" + UUID.randomUUID().toString().take(6),
                name = preset.name,
                type = preset.type,
                baseUrl = preset.baseUrl,
                model = preset.model,
                models = preset.models,
                colorHex = preset.colorHex,
                mark = preset.mark
            )
        }

    fun byKey(key: String): ProviderPreset = all.firstOrNull { it.key == key } ?: all.last()

    fun providerFromPreset(preset: ProviderPreset): Provider = Provider(
        name = preset.name,
        type = preset.type,
        baseUrl = preset.baseUrl,
        model = preset.model,
        models = preset.models,
        colorHex = preset.colorHex,
        mark = preset.mark
    )
}
