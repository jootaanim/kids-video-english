package com.jootaanim.kidsvideoenglish.ai

/** Which conversation engine is active. */
enum class AiProvider(val key: String, val displayName: String) {
    BUILT_IN("builtin", "Free mode"),
    OPENAI("openai", "OpenAI"),
    GEMINI("gemini", "Gemini");

    fun defaultModel(): String = when (this) {
        OPENAI -> "gpt-4o-mini"
        // v1.1.1: gemini-3.5-flash-lite (MINIMAL thinking) answers much faster for short kid turns
        // than gemini-3.8-flash (MEDIUM thinking), and it matches the first "recommended" dropdown entry.
        GEMINI -> "gemini-3.5-flash-lite"
        BUILT_IN -> ""
    }

    companion object {
        fun fromKey(key: String?): AiProvider = entries.firstOrNull { it.key == key } ?: BUILT_IN
    }
}

/** User-configured AI engine settings. */
data class AiSettings(
    val provider: AiProvider = AiProvider.BUILT_IN,
    val apiKey: String = "",
    val model: String = ""
) {
    val resolvedModel: String
        get() = ModelNames.migrateLegacy(provider, ModelNames.normalize(model))
            .ifBlank { provider.defaultModel() }
}

object ModelNames {
    private val VALID = Regex("^[A-Za-z0-9][A-Za-z0-9._-]{1,63}$")

    fun normalize(input: String?): String = input.orEmpty().trim().removePrefix("models/")

    fun isValid(model: String?): Boolean = VALID.matches(normalize(model))

    /**
     * gemini-2.0-flash was deprecated in 2026. The app used to save it as the default, so a stored
     * legacy name is upgraded to the current default instead of sending a dead model request.
     */
    fun migrateLegacy(provider: AiProvider, normalized: String): String {
        if (provider == AiProvider.GEMINI && normalized.equals(LEGACY_GEMINI_FLASH, ignoreCase = true)) {
            return provider.defaultModel()
        }
        return normalized
    }

    const val LEGACY_GEMINI_FLASH = "gemini-2.0-flash"
}

/**
 * v1.1.1: quick-pick model entries for the Gemini one-line dropdown. [ALL] are the preset model
 * ids; any other value means the user chose "custom input" and typed a model name.
 */
object GeminiModelPresets {
    const val LITE = "gemini-3.5-flash-lite"
    const val FLASH = "gemini-3.8-flash"
    const val ALT = "gemini-3.6-flash"
    val ALL = listOf(LITE, FLASH, ALT)

    /** Index of [model] in [ALL], or -1 when it is a custom model name. */
    fun indexOf(model: String?): Int = indexIn(ALL, model)
}

/** v1.1.1: quick-pick model entries for the OpenAI one-line dropdown. */
object OpenAiModelPresets {
    const val MINI = "gpt-4o-mini"
    const val FORTY_ONE_MINI = "gpt-4.1-mini"
    const val FORTY = "gpt-4o"
    val ALL = listOf(MINI, FORTY_ONE_MINI, FORTY)

    /** Index of [model] in [ALL], or -1 when it is a custom model name. */
    fun indexOf(model: String?): Int = indexIn(ALL, model)
}

private fun indexIn(presets: List<String>, model: String?): Int {
    val normalized = ModelNames.normalize(model)
    return presets.indexOfFirst { it.equals(normalized, ignoreCase = true) }
}
