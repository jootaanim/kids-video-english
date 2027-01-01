package com.jootaanim.kidsvideoenglish

import android.content.Context
import android.content.Intent
import android.os.Looper
import android.view.View
import android.widget.Button
import androidx.test.core.app.ApplicationProvider
import com.google.android.material.switchmaterial.SwitchMaterial
import com.jootaanim.kidsvideoenglish.ai.AiEndpoints
import com.jootaanim.kidsvideoenglish.ai.AiProvider
import com.jootaanim.kidsvideoenglish.ai.AiSettings
import com.jootaanim.kidsvideoenglish.ai.ApiTranscriber
import com.jootaanim.kidsvideoenglish.ai.GeminiRequestBuilder
import com.jootaanim.kidsvideoenglish.ai.GeminiTranscriptionRequest
import com.jootaanim.kidsvideoenglish.ai.HttpResult
import com.jootaanim.kidsvideoenglish.ai.HttpTransport
import com.jootaanim.kidsvideoenglish.ai.OpenAiTranscriptionRequest
import com.jootaanim.kidsvideoenglish.data.AppPrefs
import com.jootaanim.kidsvideoenglish.security.SettingsRepository
import com.jootaanim.kidsvideoenglish.speech.AudioClipRecorder
import com.jootaanim.kidsvideoenglish.ui.MainActivity
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog
import java.util.Base64

/**
 * v1.1.2: API high-precision speech recognition — OpenAI Whisper multipart transcription and
 * Gemini inlineData transcription, with endpoint whitelisting, safe parsing and the Settings switch.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-rKR-w411dp-h914dp-xxhdpi")
class ApiSttTest {

    private val secret = "sk-test-stt-secret-4321"

    @Before
    fun clearPrefs() {
        val context: Context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences(AppPrefs.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("secure_ai_keys", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("secure_ai_keys_fallback", Context.MODE_PRIVATE).edit().clear().commit()
    }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    @Test
    fun useApiSttDefaultsToOffAndPersists() {
        val context: Context = ApplicationProvider.getApplicationContext()
        assertFalse("API STT must be off by default", AppPrefs(context).useApiStt)
        AppPrefs(context).useApiStt = true
        assertTrue(AppPrefs(context).useApiStt)
        AppPrefs(context).useApiStt = false
        assertFalse(AppPrefs(context).useApiStt)
    }

    @Test
    fun endpointsAllowOpenAiTranscriptionsAndBlockUnofficialUrls() {
        assertTrue(AiEndpoints.isAllowed(OpenAiTranscriptionRequest.ENDPOINT, AiProvider.OPENAI))
        assertEquals("https://api.openai.com/v1/audio/transcriptions", AiEndpoints.OPENAI_TRANSCRIPTIONS)
        assertTrue(AiEndpoints.isAllowed("https://api.openai.com/v1/chat/completions", AiProvider.OPENAI))
        // Unofficial paths / hosts / schemes must stay blocked.
        assertFalse(AiEndpoints.isAllowed("https://api.openai.com/v1/models", AiProvider.OPENAI))
        assertFalse(AiEndpoints.isAllowed("https://api.openai.com/v1/audio/speech", AiProvider.OPENAI))
        assertFalse(AiEndpoints.isAllowed("http://api.openai.com/v1/audio/transcriptions", AiProvider.OPENAI))
        assertFalse(AiEndpoints.isAllowed("https://api.openai.com.evil.example/v1/audio/transcriptions", AiProvider.OPENAI))
        assertFalse(AiEndpoints.isAllowed("https://evil.example/v1/audio/transcriptions", AiProvider.OPENAI))
        assertFalse(AiEndpoints.isAllowed(OpenAiTranscriptionRequest.ENDPOINT, AiProvider.GEMINI))
        assertFalse(AiEndpoints.isAllowed(OpenAiTranscriptionRequest.ENDPOINT, AiProvider.BUILT_IN))
        assertTrue(AiEndpoints.isAllowed(GeminiRequestBuilder.endpoint("gemini-3.5-flash-lite"), AiProvider.GEMINI))
        assertFalse(AiEndpoints.isAllowed("https://generativelanguage.googleapis.com/v1beta/models/x:other", AiProvider.GEMINI))
    }

    @Test
    fun openAiTranscriptionMultipartBodyAndHeadersAreCorrect() {
        val audio = byteArrayOf(0x01, 0x02, 0x7F, 0x00, 0x41, 0x42)
        val headers = OpenAiTranscriptionRequest.headers(secret)
        assertEquals("Bearer $secret", headers["Authorization"])
        assertTrue(headers["Content-Type"]!!.startsWith("multipart/form-data; boundary="))
        assertTrue(headers["Content-Type"]!!.contains(OpenAiTranscriptionRequest.BOUNDARY))

        val body = OpenAiTranscriptionRequest.multipartBody(audio, model = "whisper-1", language = "en")
        val text = String(body, Charsets.ISO_8859_1)
        assertTrue(text.contains("name=\"model\"\r\n\r\nwhisper-1\r\n"))
        assertTrue(text.contains("name=\"language\"\r\n\r\nen\r\n"))
        assertTrue(text.contains("name=\"file\"; filename=\"audio.m4a\"\r\n"))
        assertTrue(text.contains("Content-Type: audio/mp4\r\n\r\n"))
        assertTrue(text.endsWith("\r\n--${OpenAiTranscriptionRequest.BOUNDARY}--\r\n"))
        // The raw audio bytes are embedded unmodified between the file part header and the closing boundary.
        val headerBytes = ("Content-Type: audio/mp4\r\n\r\n").toByteArray(Charsets.ISO_8859_1)
        val start = indexOf(body, headerBytes) + headerBytes.size
        assertArrayEquals(audio, body.copyOfRange(start, start + audio.size))
        // The API key never goes into the body.
        assertFalse(text.contains(secret))
    }

    @Test
    fun openAiTranscriptionResponseParsing() {
        assertEquals("I like apples.", OpenAiTranscriptionRequest.parse("{\"text\":\"  I like apples.  \"}"))
        assertNull(OpenAiTranscriptionRequest.parse("{\"text\":\"   \"}"))
        assertNull(OpenAiTranscriptionRequest.parse("{\"error\":{\"message\":\"bad key\"}}"))
        assertNull(OpenAiTranscriptionRequest.parse("not json"))
        assertNull(OpenAiTranscriptionRequest.parse(null))
    }

    @Test
    fun geminiTranscriptionBodyHasPromptAndInlineAudio() {
        val audio = "hello-audio-bytes".toByteArray()
        val body = GeminiTranscriptionRequest.body(audio, "audio/mp4")
        val json = JSONObject(body)
        val parts = json.getJSONArray("contents").getJSONObject(0).getJSONArray("parts")
        assertEquals(2, parts.length())
        assertEquals(GeminiTranscriptionRequest.PROMPT, parts.getJSONObject(0).getString("text"))
        val inline = parts.getJSONObject(1).getJSONObject("inlineData")
        assertEquals("audio/mp4", inline.getString("mimeType"))
        assertEquals(Base64.getEncoder().encodeToString(audio), inline.getString("data"))
    }

    @Test
    fun geminiTranscriptionResponseParsing() {
        val response = JSONObject()
            .put(
                "candidates",
                org.json.JSONArray().put(
                    JSONObject().put(
                        "content",
                        JSONObject().put(
                            "parts",
                            org.json.JSONArray()
                                .put(JSONObject().put("text", "thought").put("thought", true))
                                .put(JSONObject().put("text", "  I went to school yesterday.  "))
                        )
                    )
                )
            ).toString()
        assertEquals("I went to school yesterday.", GeminiTranscriptionRequest.parse(response))
        assertNull(GeminiTranscriptionRequest.parse("{\"error\":{\"message\":\"nope\"}}"))
        assertNull(GeminiTranscriptionRequest.parse(""))
    }

    @Test
    fun apiTranscriberUsesOpenAiMultipartAndReturnsText() = runTest {
        var sentUrl = ""
        var sentHeaders: Map<String, String> = emptyMap()
        var sentBytes: ByteArray? = null
        val audio = byteArrayOf(10, 20, 30, 40)
        val transport = object : HttpTransport {
            override fun post(url: String, headers: Map<String, String>, body: String, timeoutMs: Int): HttpResult =
                HttpResult(500, "", "wrong method")
            override fun postBytes(url: String, headers: Map<String, String>, body: ByteArray, timeoutMs: Int): HttpResult {
                sentUrl = url
                sentHeaders = headers
                sentBytes = body
                return HttpResult(200, "{\"text\":\"I like cats.\"}", null)
            }
        }
        val transcriber = ApiTranscriber(
            settings = AiSettings(AiProvider.OPENAI, secret, "gpt-4o-mini"),
            transport = transport
        )
        assertTrue(transcriber.isConfigured)
        val text = transcriber.transcribe(audio)
        assertEquals("I like cats.", text)
        assertEquals(OpenAiTranscriptionRequest.ENDPOINT, sentUrl)
        assertEquals("Bearer $secret", sentHeaders["Authorization"])
        assertNotNull(sentBytes)
        assertTrue(String(sentBytes!!, Charsets.ISO_8859_1).contains("whisper-1"))
        assertTrue(sentBytes!!.size > audio.size)
    }

    @Test
    fun apiTranscriberUsesGeminiInlineDataAndReturnsText() = runTest {
        var sentUrl = ""
        var sentBody = ""
        val transport = object : HttpTransport {
            override fun post(url: String, headers: Map<String, String>, body: String, timeoutMs: Int): HttpResult {
                sentUrl = url
                sentBody = body
                val response = JSONObject()
                    .put(
                        "candidates",
                        org.json.JSONArray().put(
                            JSONObject().put(
                                "content",
                                JSONObject().put(
                                    "parts",
                                    org.json.JSONArray().put(JSONObject().put("text", "My name is Eunsung."))
                                )
                            )
                        )
                    ).toString()
                return HttpResult(200, response, null)
            }
        }
        val transcriber = ApiTranscriber(
            settings = AiSettings(AiProvider.GEMINI, "AIza-test-key", "gemini-3.5-flash-lite"),
            transport = transport
        )
        val text = transcriber.transcribe(byteArrayOf(1, 2, 3))
        assertEquals("My name is Eunsung.", text)
        assertTrue(sentUrl.contains("gemini-3.5-flash-lite:generateContent"))
        assertTrue(sentBody.contains("inlineData"))
        assertFalse("API key must never be in the request body", sentBody.contains("AIza-test-key"))
    }

    @Test
    fun apiTranscriberReturnsNullOnFailureAndWhenNotConfigured() = runTest {
        val failing = object : HttpTransport {
            override fun post(url: String, headers: Map<String, String>, body: String, timeoutMs: Int): HttpResult =
                HttpResult(401, "{\"error\":{\"message\":\"invalid key $secret\"}}", null)
            override fun postBytes(url: String, headers: Map<String, String>, body: ByteArray, timeoutMs: Int): HttpResult =
                HttpResult(500, "{}", null)
        }
        assertNull(ApiTranscriber(AiSettings(AiProvider.OPENAI, secret, "gpt-4o-mini"), failing).transcribe(byteArrayOf(1, 2)))
        assertNull(ApiTranscriber(AiSettings(AiProvider.GEMINI, "AIza-test", "gemini-3.5-flash-lite"), failing).transcribe(byteArrayOf(1, 2)))
        // Not configured: free mode or missing key.
        assertNull(ApiTranscriber.create(AiSettings(AiProvider.BUILT_IN, "", "")))
        assertNull(ApiTranscriber.create(AiSettings(AiProvider.OPENAI, "", "gpt-4o-mini")))
    }

    @Test
    fun settingsSwitchIsDisabledWithoutKeyAndEnabledAfterSavingOne() {
        val context: Context = ApplicationProvider.getApplicationContext()
        var activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        activity.findViewById<View>(R.id.tabSettings).performClick()
        idle()
        var switch = activity.findViewById<SwitchMaterial>(R.id.switchApiStt)
        assertFalse("No key: API STT switch is disabled", switch.isEnabled)
        assertFalse(switch.isChecked)

        // Save an OpenAI key and reopen Settings: the switch becomes usable and persists the choice.
        SettingsRepository(context).save(AiProvider.OPENAI, "gpt-4o-mini", secret)
        activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        activity.findViewById<View>(R.id.tabSettings).performClick()
        idle()
        switch = activity.findViewById<SwitchMaterial>(R.id.switchApiStt)
        assertTrue("With a saved key the API STT switch is enabled", switch.isEnabled)
        assertFalse(switch.isChecked)
        switch.performClick()
        idle()
        assertTrue(switch.isChecked)
        assertTrue(AppPrefs(activity).useApiStt)
        assertEquals(View.GONE, activity.findViewById<View>(R.id.tvApiSttHint).visibility)
    }

    @Test
    fun apiKeyGuideButtonsShowGuideDialogAndOpenOfficialKeyPage() {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        activity.findViewById<View>(R.id.tabSettings).performClick()
        idle()
        activity.findViewById<View>(R.id.rbOpenai).performClick()
        idle()
        assertEquals("Gemini 무료 키 발급", activity.findViewById<Button>(R.id.btnGeminiKeyGuide).text.toString())
        assertEquals("OpenAI 키 발급", activity.findViewById<Button>(R.id.btnOpenAiKeyGuide).text.toString())

        activity.findViewById<View>(R.id.btnGeminiKeyGuide).performClick()
        idle()
        val geminiDialog = ShadowDialog.getLatestDialog()
        assertNotNull("Gemini guide dialog should open", geminiDialog)
        assertTrue(geminiDialog.isShowing)
        val geminiPositive = geminiDialog.findViewById<Button>(android.R.id.button1)
        assertEquals("발급 페이지 열기", geminiPositive.text.toString())
        assertEquals("닫기", geminiDialog.findViewById<Button>(android.R.id.button2).text.toString())
        geminiPositive.performClick()
        idle()
        val geminiIntent = shadowOf(activity).nextStartedActivity
        assertNotNull("Gemini key page should open", geminiIntent)
        assertEquals(Intent.ACTION_VIEW, geminiIntent.action)
        assertEquals("https://aistudio.google.com/apikey", geminiIntent.data.toString())

        activity.findViewById<View>(R.id.btnOpenAiKeyGuide).performClick()
        idle()
        val openAiDialog = ShadowDialog.getLatestDialog()
        assertNotNull("OpenAI guide dialog should open", openAiDialog)
        assertTrue(openAiDialog.isShowing)
        val openAiPositive = openAiDialog.findViewById<Button>(android.R.id.button1)
        assertEquals("발급 페이지 열기", openAiPositive.text.toString())
        openAiPositive.performClick()
        idle()
        val openAiIntent = shadowOf(activity).nextStartedActivity
        assertNotNull("OpenAI key page should open", openAiIntent)
        assertEquals(Intent.ACTION_VIEW, openAiIntent.action)
        assertEquals("https://platform.openai.com/api-keys", openAiIntent.data.toString())
    }

    @Test
    fun amplitudeToRmsDbMapsSilenceAndLoudValuesIntoBarsRange() {
        assertEquals(-2f, AudioClipRecorder.amplitudeToRmsDb(0), 0.0001f)
        assertEquals(-2f, AudioClipRecorder.amplitudeToRmsDb(-5), 0.0001f)
        assertEquals(10f, AudioClipRecorder.amplitudeToRmsDb(32767), 0.0001f)
        val mid = AudioClipRecorder.amplitudeToRmsDb(8192)
        assertTrue(mid > -2f && mid < 10f)
    }

    private fun indexOf(haystack: ByteArray, needle: ByteArray): Int {
        outer@ for (i in 0..haystack.size - needle.size) {
            for (j in needle.indices) {
                if (haystack[i + j] != needle[j]) continue@outer
            }
            return i
        }
        return -1
    }
}
