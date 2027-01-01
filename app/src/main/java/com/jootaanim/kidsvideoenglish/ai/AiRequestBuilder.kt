package com.jootaanim.kidsvideoenglish.ai

import org.json.JSONArray
import org.json.JSONObject

/**
 * Builds HTTPS request payloads for the official OpenAI and Google Gemini endpoints.
 * The API key is never placed in the request body.
 */
object OpenAiRequestBuilder {
    const val ENDPOINT = "https://api.openai.com/v1/chat/completions"
    const val TEST_PROMPT = "Reply with the single word OK."

    fun headers(apiKey: String): Map<String, String> = mapOf(
        "Authorization" to "Bearer ${apiKey.trim()}",
        "Content-Type" to "application/json",
        "Accept" to "application/json"
    )

    fun conversationBody(
        model: String,
        systemPrompt: String,
        history: List<ChatTurn>,
        childText: String
    ): String {
        val messages = JSONArray()
        messages.put(JSONObject().put("role", "system").put("content", systemPrompt))
        for (turn in history) {
            messages.put(
                JSONObject()
                    .put("role", if (turn.role == ChatTurn.TUTOR) "assistant" else "user")
                    .put("content", turn.text)
            )
        }
        messages.put(JSONObject().put("role", "user").put("content", childText))
        return JSONObject()
            .put("model", ModelNames.normalize(model))
            .put("messages", messages)
            .put("temperature", 0.6)
            .put("max_tokens", 800)
            .put("response_format", JSONObject().put("type", "json_object"))
            .toString()
    }

    fun summaryBody(model: String, systemPrompt: String, sentences: List<com.jootaanim.kidsvideoenglish.data.ReviewSentence>): String {
        val messages = JSONArray()
        messages.put(JSONObject().put("role", "system").put("content", systemPrompt))
        messages.put(JSONObject().put("role", "user").put("content", AiPrompts.summaryUserMessage(sentences)))
        return JSONObject()
            .put("model", ModelNames.normalize(model))
            .put("messages", messages)
            .put("temperature", 0.3)
            .put("max_tokens", 1500)
            .put("response_format", JSONObject().put("type", "json_object"))
            .toString()
    }

    fun connectionTestBody(model: String): String {
        val messages = JSONArray()
        messages.put(JSONObject().put("role", "user").put("content", TEST_PROMPT))
        return JSONObject()
            .put("model", ModelNames.normalize(model))
            .put("messages", messages)
            .put("max_tokens", 64)
            .toString()
    }
}

object GeminiRequestBuilder {
    private const val BASE = "https://generativelanguage.googleapis.com/v1beta/models/"

    fun endpoint(model: String): String = "$BASE${ModelNames.normalize(model)}:generateContent"

    fun headers(apiKey: String): Map<String, String> = mapOf(
        "x-goog-api-key" to apiKey.trim(),
        "Content-Type" to "application/json",
        "Accept" to "application/json"
    )

    private fun contents(history: List<ChatTurn>, childText: String): JSONArray {
        val contents = JSONArray()
        for (turn in history) {
            val role = if (turn.role == ChatTurn.TUTOR) "model" else "user"
            contents.put(
                JSONObject().put("role", role)
                    .put("parts", JSONArray().put(JSONObject().put("text", turn.text)))
            )
        }
        contents.put(
            JSONObject().put("role", "user")
                .put("parts", JSONArray().put(JSONObject().put("text", childText)))
        )
        return contents
    }

    fun conversationBody(systemPrompt: String, history: List<ChatTurn>, childText: String): String =
        conversationBody(AiProvider.GEMINI.defaultModel(), systemPrompt, history, childText)

    fun conversationBody(model: String, systemPrompt: String, history: List<ChatTurn>, childText: String): String {
        return JSONObject()
            .put(
                "systemInstruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt)))
            )
            .put("contents", contents(history, childText))
            .put(
                "generationConfig",
                generationConfig(model = model, temperature = 0.6, maxOutputTokens = 1024, jsonMode = true, singleTurn = false)
            )
            .toString()
    }

    fun summaryBody(systemPrompt: String, sentences: List<com.jootaanim.kidsvideoenglish.data.ReviewSentence>): String =
        summaryBody(AiProvider.GEMINI.defaultModel(), systemPrompt, sentences)

    fun summaryBody(model: String, systemPrompt: String, sentences: List<com.jootaanim.kidsvideoenglish.data.ReviewSentence>): String {
        return JSONObject()
            .put(
                "systemInstruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt)))
            )
            .put(
                "contents",
                JSONArray().put(
                    JSONObject().put("role", "user")
                        .put(
                            "parts",
                            JSONArray().put(JSONObject().put("text", AiPrompts.summaryUserMessage(sentences)))
                        )
                )
            )
            .put(
                "generationConfig",
                generationConfig(model = model, temperature = 0.3, maxOutputTokens = 2048, jsonMode = true, singleTurn = false)
            )
            .toString()
    }

    fun connectionTestBody(): String = connectionTestBody(AiProvider.GEMINI.defaultModel())

    fun connectionTestBody(model: String): String {
        return JSONObject()
            .put(
                "contents",
                JSONArray().put(
                    JSONObject().put("role", "user")
                        .put("parts", JSONArray().put(JSONObject().put("text", OpenAiRequestBuilder.TEST_PROMPT)))
                )
            )
            // Thinking models spend output tokens on internal thoughts before answering, so leave
            // enough room for the tiny "OK" answer to actually come back.
            .put(
                "generationConfig",
                generationConfig(model = model, temperature = null, maxOutputTokens = 256, jsonMode = false, singleTurn = true)
            )
            .toString()
    }

    /** Builds generationConfig and adds the fast thinking setting only where it is valid. */
    private fun generationConfig(
        model: String,
        temperature: Double?,
        maxOutputTokens: Int,
        jsonMode: Boolean,
        singleTurn: Boolean
    ): JSONObject {
        val config = JSONObject()
        if (temperature != null) config.put("temperature", temperature)
        config.put("maxOutputTokens", maxOutputTokens)
        if (jsonMode) config.put("responseMimeType", "application/json")
        thinkingConfigFor(model, singleTurn)?.let { config.put("thinkingConfig", it) }
        return config
    }

    /**
     * v1.1.1: Gemini 3 Flash models default to MEDIUM thinking, which adds seconds to short kid
     * conversations. Sending `thinkingLevel: "LOW"` makes replies much snappier.
     *
     * Rules:
     * - `flash-lite` models already default to MINIMAL: no override for multi-turn chat. A single
     *   turn connection test may ask for MINIMAL explicitly. (MINIMAL is avoided in multi-turn chat
     *   because it requires thought signatures on follow-up turns.)
     * - Other Gemini 3 Flash models (`gemini-3.8-flash`, `gemini-3.6-flash`, ...): LOW.
     * - Legacy `gemini-2.x` and older models do not take thinkingLevel: no config.
     * - Only `thinkingLevel` is ever sent (never `thinkingBudget` together with it).
     */
    internal fun thinkingConfigFor(model: String, singleTurn: Boolean = false): JSONObject? {
        val normalized = ModelNames.normalize(model).lowercase()
        if (!normalized.startsWith("gemini")) return null
        if (normalized.contains("flash-lite")) {
            return if (singleTurn) JSONObject().put("thinkingLevel", "MINIMAL") else null
        }
        val major = Regex("gemini-(\\d+)").find(normalized)?.groupValues?.get(1)?.toIntOrNull() ?: return null
        if (major < 3) return null
        if (!normalized.contains("flash")) return null
        return JSONObject().put("thinkingLevel", "LOW")
    }
}

/**
 * Checks that we only ever talk to the official HTTPS endpoints.
 * v1.1.2: now an explicit endpoint whitelist — OpenAI chat completions plus audio transcriptions
 * (API high-precision STT), and Gemini generateContent model endpoints.
 */
object AiEndpoints {
    private const val OPENAI_CHAT = "https://api.openai.com/v1/chat/completions"
    const val OPENAI_TRANSCRIPTIONS = "https://api.openai.com/v1/audio/transcriptions"
    private const val GEMINI_BASE = "https://generativelanguage.googleapis.com/v1beta/models/"

    fun isAllowed(url: String, provider: AiProvider): Boolean {
        if (!url.startsWith("https://")) return false
        if (url.any { it.isWhitespace() } || url.contains("..")) return false
        return when (provider) {
            AiProvider.OPENAI -> url == OPENAI_CHAT || url == OPENAI_TRANSCRIPTIONS
            AiProvider.GEMINI -> {
                if (!url.startsWith(GEMINI_BASE) || !url.endsWith(":generateContent")) return false
                val model = url.removePrefix(GEMINI_BASE).removeSuffix(":generateContent")
                model.isNotEmpty() && ModelNames.isValid(model)
            }
            AiProvider.BUILT_IN -> false
        }
    }
}
