package com.jootaanim.kidsvideoenglish.ai

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.Base64

/**
 * v1.1.2: API high-precision speech recognition (STT).
 *
 * OpenAI: POST https://api.openai.com/v1/audio/transcriptions (multipart/form-data, whisper-1).
 * Gemini: POST https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent with
 *         an inlineData audio/mp4 part.
 *
 * API keys go only in headers (never in request bodies, results, or logs). All failures return
 * null so the caller can safely fall back to the device recognizer or ask the child to try again.
 */
object OpenAiTranscriptionRequest {
    const val ENDPOINT: String = AiEndpoints.OPENAI_TRANSCRIPTIONS
    const val MODEL = "whisper-1"
    const val LANGUAGE = "en"
    const val FILE_NAME = "audio.m4a"
    const val MIME_TYPE = "audio/mp4"
    const val BOUNDARY = "----KidsEnglishSttBoundary8f3a"

    fun headers(apiKey: String): Map<String, String> = mapOf(
        "Authorization" to "Bearer ${apiKey.trim()}",
        "Content-Type" to "multipart/form-data; boundary=$BOUNDARY",
        "Accept" to "application/json"
    )

    /** Builds the multipart/form-data body containing model, language and the audio file. */
    fun multipartBody(
        audio: ByteArray,
        model: String = MODEL,
        language: String = LANGUAGE,
        fileName: String = FILE_NAME,
        mimeType: String = MIME_TYPE
    ): ByteArray {
        val out = ByteArrayOutputStream()
        fun writeText(text: String) = out.write(text.toByteArray(Charsets.UTF_8))
        writeText("--$BOUNDARY\r\n")
        writeText("Content-Disposition: form-data; name=\"model\"\r\n\r\n")
        writeText("$model\r\n")
        writeText("--$BOUNDARY\r\n")
        writeText("Content-Disposition: form-data; name=\"language\"\r\n\r\n")
        writeText("$language\r\n")
        writeText("--$BOUNDARY\r\n")
        writeText("Content-Disposition: form-data; name=\"file\"; filename=\"$fileName\"\r\n")
        writeText("Content-Type: $mimeType\r\n\r\n")
        out.write(audio)
        writeText("\r\n--$BOUNDARY--\r\n")
        return out.toByteArray()
    }

    /** Parses OpenAI's `{"text": "..."}` transcription response. Returns null when malformed/empty. */
    fun parse(responseBody: String?): String? {
        if (responseBody.isNullOrBlank()) return null
        return try {
            val root = JSONObject(responseBody)
            root.optString("text", "").trim().ifBlank { null }
        } catch (e: Exception) {
            null
        }
    }
}

object GeminiTranscriptionRequest {
    const val PROMPT =
        "Transcribe only the spoken English words exactly as heard. Return plain English text only with no commentary."

    fun body(audio: ByteArray, mimeType: String = OpenAiTranscriptionRequest.MIME_TYPE): String {
        val base64 = Base64.getEncoder().encodeToString(audio)
        val parts = JSONArray()
            .put(JSONObject().put("text", PROMPT))
            .put(
                JSONObject().put(
                    "inlineData",
                    JSONObject()
                        .put("mimeType", mimeType)
                        .put("data", base64)
                )
            )
        val contents = JSONArray().put(
            JSONObject()
                .put("role", "user")
                .put("parts", parts)
        )
        return JSONObject()
            .put("contents", contents)
            .put(
                "generationConfig",
                JSONObject()
                    .put("temperature", 0)
                    .put("maxOutputTokens", 256)
            )
            .toString()
    }

    /** Extracts the transcript text from Gemini's generateContent response. */
    fun parse(responseBody: String?): String? =
        AiResponseParser.assistantText(AiProvider.GEMINI, responseBody)
            ?.trim()
            ?.trim('"')
            ?.trim()
            ?.ifBlank { null }
}

/** Talks to the selected provider's official transcription API through the injectable transport. */
class ApiTranscriber(
    private val settings: AiSettings,
    private val transport: HttpTransport = UrlConnectionTransport(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val timeoutMs: Int = 30_000
) {
    val isConfigured: Boolean
        get() = settings.provider != AiProvider.BUILT_IN &&
            settings.apiKey.isNotBlank() &&
            ModelNames.isValid(settings.resolvedModel)

    /** Returns the transcribed English text, or null on any network/API/parse failure. */
    suspend fun transcribe(
        audio: ByteArray,
        mimeType: String = OpenAiTranscriptionRequest.MIME_TYPE,
        fileName: String = OpenAiTranscriptionRequest.FILE_NAME
    ): String? = withContext(ioDispatcher) {
        if (audio.isEmpty() || !isConfigured) return@withContext null
        try {
            when (settings.provider) {
                AiProvider.OPENAI -> {
                    val url = OpenAiTranscriptionRequest.ENDPOINT
                    if (!AiEndpoints.isAllowed(url, AiProvider.OPENAI)) return@withContext null
                    val result = transport.postBytes(
                        url,
                        OpenAiTranscriptionRequest.headers(settings.apiKey),
                        OpenAiTranscriptionRequest.multipartBody(audio, mimeType = mimeType, fileName = fileName),
                        timeoutMs
                    )
                    if (result.error != null || result.code !in 200..299) null
                    else OpenAiTranscriptionRequest.parse(result.body)
                }
                AiProvider.GEMINI -> {
                    val url = GeminiRequestBuilder.endpoint(settings.resolvedModel)
                    if (!AiEndpoints.isAllowed(url, AiProvider.GEMINI)) return@withContext null
                    val result = transport.post(
                        url,
                        GeminiRequestBuilder.headers(settings.apiKey),
                        GeminiTranscriptionRequest.body(audio, mimeType),
                        timeoutMs
                    )
                    if (result.error != null || result.code !in 200..299) null
                    else GeminiTranscriptionRequest.parse(result.body)
                }
                AiProvider.BUILT_IN -> null
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }

    companion object {
        /** Returns a transcriber only when an AI provider and key are configured. */
        fun create(settings: AiSettings): ApiTranscriber? {
            val transcriber = ApiTranscriber(settings)
            return if (transcriber.isConfigured) transcriber else null
        }
    }
}
