package com.jootaanim.kidsvideoenglish

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.jootaanim.kidsvideoenglish.ai.AiEngineFactory
import com.jootaanim.kidsvideoenglish.ai.AiProvider
import com.jootaanim.kidsvideoenglish.ai.AiSettings
import com.jootaanim.kidsvideoenglish.ai.ConversationAi
import com.jootaanim.kidsvideoenglish.ai.HttpResult
import com.jootaanim.kidsvideoenglish.ai.RemoteConversationAi
import com.jootaanim.kidsvideoenglish.security.Secrets
import com.jootaanim.kidsvideoenglish.security.SettingsRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SettingsSecurityTest {

    private val secret = "sk-test-very-secret-9876"

    @Test
    fun apiKeyIsStoredSeparatelyFromPlainPrefsAndCanBeCleared() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SettingsRepository(context)
        repo.save(AiProvider.OPENAI, "gpt-4o-mini", secret)

        val loaded = repo.load()
        assertEquals(AiProvider.OPENAI, loaded.provider)
        assertEquals(secret, loaded.apiKey)
        assertEquals("gpt-4o-mini", loaded.model)
        assertEquals(secret, repo.savedKey(AiProvider.OPENAI))

        // The key must not appear in the plain settings store that holds provider/model.
        val plain = context.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE)
        for ((k, v) in plain.all) {
            assertFalse("Plain pref $k leaked the API key", v.toString().contains(secret))
        }

        // Blank input keeps the saved key.
        repo.save(AiProvider.OPENAI, "gpt-4o-mini", "   ")
        assertEquals(secret, repo.savedKey(AiProvider.OPENAI))

        // Clear removes it.
        repo.clearKey(AiProvider.OPENAI)
        assertEquals("", repo.savedKey(AiProvider.OPENAI))
        repo.save(AiProvider.BUILT_IN, "", null)
        assertEquals(AiProvider.BUILT_IN, repo.load().provider)
        assertEquals("", repo.load().apiKey)
    }

    @Test
    fun providersKeepTheirOwnModelsAndKeys() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SettingsRepository(context)
        repo.save(AiProvider.OPENAI, "gpt-4o-mini", "sk-openai-1234")
        repo.save(AiProvider.GEMINI, "gemini-2.5-flash", "AIza-gemini-5678")

        val gemini = repo.load(AiProvider.GEMINI)
        assertEquals("gemini-2.5-flash", gemini.model)
        assertEquals("AIza-gemini-5678", gemini.apiKey)
        val openai = repo.load(AiProvider.OPENAI)
        assertEquals("gpt-4o-mini", openai.model)
        assertEquals("sk-openai-1234", openai.apiKey)
    }

    @Test
    fun maskAndRedactNeverExposeWholeKey() {
        assertEquals("••••••••9876", Secrets.mask(secret))
        assertEquals("", Secrets.mask(""))
        assertFalse(Secrets.mask(secret).contains("very-secret"))
        assertEquals("Failed with ••••", Secrets.redact("Failed with $secret", secret))
    }

    @Test
    fun factoryOnlyBuildsAiEngineForValidKeyAndModel() {
        assertNull(AiEngineFactory.create(AiSettings(AiProvider.BUILT_IN, "", "")))
        assertNull(AiEngineFactory.create(AiSettings(AiProvider.OPENAI, "", "gpt-4o-mini")))
        assertNull(AiEngineFactory.create(AiSettings(AiProvider.OPENAI, "sk-1234", "bad model!")))
        val openai = AiEngineFactory.create(AiSettings(AiProvider.OPENAI, "sk-1234", ""))
        assertNotNull(openai)
        assertEquals("gpt-4o-mini", openai!!.model)
        val gemini = AiEngineFactory.create(AiSettings(AiProvider.GEMINI, "AIza-1234", "gemini-3.8-flash"))
        assertNotNull(gemini)
        assertEquals("gemini-3.8-flash", gemini!!.model)
    }

    @Test
    fun failedConnectionNeverEchoesApiKey() = runTest {
        val engine: ConversationAi = RemoteConversationAi(
            settings = AiSettings(AiProvider.OPENAI, secret, "gpt-4o-mini"),
            transport = { _, _, _, _ -> HttpResult(401, "{\"error\":{\"message\":\"Incorrect API key provided: $secret\"}}", null) }
        )
        val result = engine.testConnection()
        assertFalse(result.ok)
        assertFalse("Key leaked in failure detail: ${result.detail}", result.detail.contains(secret))
        assertTrue(result.detail.contains("HTTP 401"))
    }

    @Test
    fun transportErrorNeverEchoesApiKey() = runTest {
        val engine: ConversationAi = RemoteConversationAi(
            settings = AiSettings(AiProvider.GEMINI, secret, "gemini-3.8-flash"),
            transport = { _, _, _, _ -> HttpResult(0, "", "error while using $secret") }
        )
        val result = engine.testConnection()
        assertFalse(result.ok)
        assertFalse(result.detail.contains(secret))
    }

    @Test
    fun successfulConnectionReportsModelOnly() = runTest {
        var capturedUrl = ""
        var capturedHeaders: Map<String, String> = emptyMap()
        var capturedBody = ""
        val engine: ConversationAi = RemoteConversationAi(
            settings = AiSettings(AiProvider.OPENAI, secret, "gpt-4o-mini"),
            transport = { url, headers, body, _ ->
                capturedUrl = url
                capturedHeaders = headers
                capturedBody = body
                HttpResult(200, "{\"choices\":[{\"message\":{\"content\":\"OK\"}}]}", null)
            }
        )
        val result = engine.testConnection()
        assertTrue(result.ok)
        assertEquals("gpt-4o-mini", result.detail)
        assertEquals("https://api.openai.com/v1/chat/completions", capturedUrl)
        assertEquals("Bearer $secret", capturedHeaders["Authorization"])
        assertFalse(capturedBody.contains(secret))
    }

    @Test
    fun geminiEmptyHttp200ResponseShowsFinishReasonInsteadOfInvalidResponse() = runTest {
        val engine: ConversationAi = RemoteConversationAi(
            settings = AiSettings(AiProvider.GEMINI, secret, "gemini-3.8-flash"),
            transport = { _, _, _, _ ->
                HttpResult(
                    200,
                    "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"thinking\",\"thought\":true}]},\"finishReason\":\"MAX_TOKENS\"}]}",
                    null
                )
            }
        )
        val result = engine.testConnection()
        assertFalse(result.ok)
        assertEquals("empty response (MAX_TOKENS)", result.detail)
        assertFalse(result.detail.contains(secret))
    }
}
