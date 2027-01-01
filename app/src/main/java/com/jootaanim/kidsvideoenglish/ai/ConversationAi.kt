package com.jootaanim.kidsvideoenglish.ai

import com.jootaanim.kidsvideoenglish.data.ReviewSentence
import com.jootaanim.kidsvideoenglish.security.Secrets
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Contract of an optional AI engine (OpenAI or Gemini). */
interface ConversationAi {
    val provider: AiProvider
    val model: String

    /** Sends a tiny request and reports whether the key/model/network work. */
    suspend fun testConnection(): ConnectionTestResult

    /** Returns the structured tutor turn, or null when the request/parse failed. */
    suspend fun nextTurn(systemPrompt: String, history: List<ChatTurn>, childText: String): AiTurnResult?

    /** Returns a richer end-of-session review, or null on failure. */
    suspend fun summarize(systemPrompt: String, sentences: List<ReviewSentence>): AiSummaryResult?
}

/**
 * Talks to the official OpenAI or Gemini HTTPS endpoint through an injectable transport.
 * All failures are turned into null/failure results (never exceptions, except coroutine cancellation).
 * API keys are never logged or included in any message shown to the user.
 */
class RemoteConversationAi(
    private val settings: AiSettings,
    private val transport: HttpTransport = UrlConnectionTransport(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val timeoutMs: Int = 20_000
) : ConversationAi {

    override val provider: AiProvider = settings.provider
    override val model: String = settings.resolvedModel

    override suspend fun testConnection(): ConnectionTestResult = withContext(ioDispatcher) {
        if (settings.apiKey.isBlank()) {
            return@withContext ConnectionTestResult(false, "missing_key")
        }
        try {
            val url: String
            val headers: Map<String, String>
            val body: String
            when (provider) {
                AiProvider.OPENAI -> {
                    url = OpenAiRequestBuilder.ENDPOINT
                    headers = OpenAiRequestBuilder.headers(settings.apiKey)
                    body = OpenAiRequestBuilder.connectionTestBody(model)
                }
                AiProvider.GEMINI -> {
                    url = GeminiRequestBuilder.endpoint(model)
                    headers = GeminiRequestBuilder.headers(settings.apiKey)
                    body = GeminiRequestBuilder.connectionTestBody(model)
                }
                AiProvider.BUILT_IN -> return@withContext ConnectionTestResult(false, "free mode")
            }
            if (!AiEndpoints.isAllowed(url, provider)) {
                return@withContext ConnectionTestResult(false, "blocked endpoint")
            }
            val result = transport.post(url, headers, body, timeoutMs)
            if (result.error != null) {
                return@withContext ConnectionTestResult(false, sanitize(result.error))
            }
            if (result.code !in 200..299) {
                val detail = AiResponseParser.errorMessage(provider, result.body)
                val text = if (detail != null) "HTTP ${result.code} · $detail" else "HTTP ${result.code}"
                return@withContext ConnectionTestResult(false, sanitize(text))
            }
            if (AiResponseParser.connectionSucceeded(provider, result.body)) {
                ConnectionTestResult(true, "$model")
            } else {
                val reason = AiResponseParser.emptyResponseReason(provider, result.body) ?: "invalid response"
                ConnectionTestResult(false, sanitize(reason))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ConnectionTestResult(false, sanitize(e.javaClass.simpleName))
        }
    }

    override suspend fun nextTurn(
        systemPrompt: String,
        history: List<ChatTurn>,
        childText: String
    ): AiTurnResult? = withContext(ioDispatcher) {
        try {
            val url: String
            val headers: Map<String, String>
            val body: String
            when (provider) {
                AiProvider.OPENAI -> {
                    url = OpenAiRequestBuilder.ENDPOINT
                    headers = OpenAiRequestBuilder.headers(settings.apiKey)
                    body = OpenAiRequestBuilder.conversationBody(model, systemPrompt, history, childText)
                }
                AiProvider.GEMINI -> {
                    url = GeminiRequestBuilder.endpoint(model)
                    headers = GeminiRequestBuilder.headers(settings.apiKey)
                    body = GeminiRequestBuilder.conversationBody(model, systemPrompt, history, childText)
                }
                AiProvider.BUILT_IN -> return@withContext null
            }
            if (!AiEndpoints.isAllowed(url, provider)) return@withContext null
            val result = transport.post(url, headers, body, timeoutMs)
            if (result.error != null || result.code !in 200..299) return@withContext null
            val text = AiResponseParser.assistantText(provider, result.body)
            AiResponseParser.parseTurn(text)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }

    override suspend fun summarize(
        systemPrompt: String,
        sentences: List<ReviewSentence>
    ): AiSummaryResult? = withContext(ioDispatcher) {
        try {
            val url: String
            val headers: Map<String, String>
            val body: String
            when (provider) {
                AiProvider.OPENAI -> {
                    url = OpenAiRequestBuilder.ENDPOINT
                    headers = OpenAiRequestBuilder.headers(settings.apiKey)
                    body = OpenAiRequestBuilder.summaryBody(model, systemPrompt, sentences)
                }
                AiProvider.GEMINI -> {
                    url = GeminiRequestBuilder.endpoint(model)
                    headers = GeminiRequestBuilder.headers(settings.apiKey)
                    body = GeminiRequestBuilder.summaryBody(model, systemPrompt, sentences)
                }
                AiProvider.BUILT_IN -> return@withContext null
            }
            if (!AiEndpoints.isAllowed(url, provider)) return@withContext null
            val result = transport.post(url, headers, body, timeoutMs)
            if (result.error != null || result.code !in 200..299) return@withContext null
            val text = AiResponseParser.assistantText(provider, result.body)
            AiResponseParser.parseSummary(text)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }

    private fun sanitize(text: String): String = Secrets.redact(text, settings.apiKey).take(120)
}

object AiEngineFactory {
    /** Returns null when the free mode is selected, or the key/model is missing/invalid. */
    fun create(
        settings: AiSettings,
        transport: HttpTransport = UrlConnectionTransport(),
        ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
        timeoutMs: Int = 20_000
    ): ConversationAi? {
        if (settings.provider == AiProvider.BUILT_IN) return null
        if (settings.apiKey.isBlank()) return null
        val model = settings.resolvedModel
        if (!ModelNames.isValid(model)) return null
        return RemoteConversationAi(settings.copy(model = model), transport, ioDispatcher, timeoutMs)
    }
}
