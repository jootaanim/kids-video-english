package com.jootaanim.kidsvideoenglish

import com.jootaanim.kidsvideoenglish.ai.AiEndpoints
import com.jootaanim.kidsvideoenglish.ai.AiProvider
import com.jootaanim.kidsvideoenglish.ai.AiSettings
import com.jootaanim.kidsvideoenglish.ai.ChatTurn
import com.jootaanim.kidsvideoenglish.ai.GeminiRequestBuilder
import com.jootaanim.kidsvideoenglish.ai.ModelNames
import com.jootaanim.kidsvideoenglish.ai.OpenAiRequestBuilder
import com.jootaanim.kidsvideoenglish.data.ReviewSentence
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AiRequestBuilderTest {

    private val history = listOf(
        ChatTurn(ChatTurn.CHILD, "My name is Mina."),
        ChatTurn(ChatTurn.TUTOR, "Nice to meet you, Mina!")
    )

    @Test
    fun openAiConversationBodyHasModelMessagesAndJsonMode() {
        val body = OpenAiRequestBuilder.conversationBody("gpt-4o-mini", "SYSTEM PROMPT", history, "I go to school yesterday")
        val json = JSONObject(body)
        assertEquals("gpt-4o-mini", json.getString("model"))
        assertEquals("json_object", json.getJSONObject("response_format").getString("type"))

        val messages = json.getJSONArray("messages")
        assertEquals(4, messages.length())
        assertEquals("system", messages.getJSONObject(0).getString("role"))
        assertEquals("SYSTEM PROMPT", messages.getJSONObject(0).getString("content"))
        assertEquals("user", messages.getJSONObject(1).getString("role"))
        assertEquals("assistant", messages.getJSONObject(2).getString("role"))
        assertEquals("Nice to meet you, Mina!", messages.getJSONObject(2).getString("content"))
        assertEquals("user", messages.getJSONObject(3).getString("role"))
        assertEquals("I go to school yesterday", messages.getJSONObject(3).getString("content"))
    }

    @Test
    fun openAiKeyIsOnlyInHeaderNeverInBody() {
        val secret = "sk-test-secret-key-000"
        val headers = OpenAiRequestBuilder.headers(secret)
        assertEquals("Bearer $secret", headers["Authorization"])
        assertEquals("application/json", headers["Content-Type"])
        assertTrue(OpenAiRequestBuilder.ENDPOINT.startsWith("https://api.openai.com/"))

        val body = OpenAiRequestBuilder.conversationBody("gpt-4o-mini", "sys", history, "hi")
        assertFalse(body.contains(secret))
    }

    @Test
    fun openAiSummaryAndConnectionBodies() {
        val sentences = listOf(ReviewSentence(original = "I have dog", corrected = "I have a dog."))
        val summary = JSONObject(OpenAiRequestBuilder.summaryBody("gpt-4o-mini", "SUMMARY SYSTEM", sentences))
        val userContent = summary.getJSONArray("messages").getJSONObject(1).getString("content")
        val arr = org.json.JSONArray(userContent)
        assertEquals("I have dog", arr.getJSONObject(0).getString("original"))
        assertEquals("json_object", summary.getJSONObject("response_format").getString("type"))

        val test = JSONObject(OpenAiRequestBuilder.connectionTestBody("gpt-4o-mini"))
        assertEquals("gpt-4o-mini", test.getString("model"))
        assertEquals(64, test.getInt("max_tokens"))
        assertEquals(1, test.getJSONArray("messages").length())
    }

    @Test
    fun geminiConversationBodyHasSystemInstructionAndContents() {
        val url = GeminiRequestBuilder.endpoint("gemini-3.8-flash")
        assertEquals(
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.8-flash:generateContent",
            url
        )
        assertEquals(url, GeminiRequestBuilder.endpoint("models/gemini-3.8-flash"))

        val body = GeminiRequestBuilder.conversationBody("SYSTEM PROMPT", history, "I like pizza")
        val json = JSONObject(body)
        assertEquals(
            "SYSTEM PROMPT",
            json.getJSONObject("systemInstruction").getJSONArray("parts").getJSONObject(0).getString("text")
        )
        val contents = json.getJSONArray("contents")
        assertEquals(3, contents.length())
        assertEquals("user", contents.getJSONObject(0).getString("role"))
        assertEquals("model", contents.getJSONObject(1).getString("role"))
        assertEquals("user", contents.getJSONObject(2).getString("role"))
        assertEquals(
            "I like pizza",
            contents.getJSONObject(2).getJSONArray("parts").getJSONObject(0).getString("text")
        )
        assertEquals("application/json", json.getJSONObject("generationConfig").getString("responseMimeType"))
    }

    @Test
    fun geminiKeyIsOnlyInHeaderAndTestBodyIsMinimal() {
        val secret = "AIza-test-secret-000"
        val headers = GeminiRequestBuilder.headers(secret)
        assertEquals(secret, headers["x-goog-api-key"])
        assertFalse(headers.containsKey("Authorization"))

        val body = GeminiRequestBuilder.conversationBody("sys", history, "hi")
        assertFalse(body.contains(secret))

        val test = JSONObject(GeminiRequestBuilder.connectionTestBody())
        assertEquals(1, test.getJSONArray("contents").length())
        assertEquals(256, test.getJSONObject("generationConfig").getInt("maxOutputTokens"))

        val summary = JSONObject(GeminiRequestBuilder.summaryBody("SUMMARY", listOf(ReviewSentence("a", "a."))))
        assertEquals(1, summary.getJSONArray("contents").length())
    }

    @Test
    fun geminiFlashModelsRequestLowThinkingAndNeverSendThinkingBudget() {
        for (model in listOf("gemini-3.8-flash", "gemini-3.6-flash")) {
            val conv = JSONObject(GeminiRequestBuilder.conversationBody(model, "sys", history, "hi"))
            val thinking = conv.getJSONObject("generationConfig").getJSONObject("thinkingConfig")
            assertEquals("LOW", thinking.getString("thinkingLevel"))
            assertFalse(thinking.has("thinkingBudget"))
            assertEquals(1, thinking.length())

            val summary = JSONObject(
                GeminiRequestBuilder.summaryBody(model, "SUMMARY", listOf(ReviewSentence("a", "a.")))
            )
            assertEquals(
                "LOW",
                summary.getJSONObject("generationConfig").getJSONObject("thinkingConfig").getString("thinkingLevel")
            )

            val test = JSONObject(GeminiRequestBuilder.connectionTestBody(model))
            assertEquals(
                "LOW",
                test.getJSONObject("generationConfig").getJSONObject("thinkingConfig").getString("thinkingLevel")
            )
            assertFalse(
                test.getJSONObject("generationConfig").toString().contains("thinkingBudget")
            )
        }
    }

    @Test
    fun geminiFlashLiteKeepsFastDefaultAndUsesMinimalOnlyForSingleTurnTest() {
        val conv = JSONObject(GeminiRequestBuilder.conversationBody("gemini-3.5-flash-lite", "sys", history, "hi"))
        assertFalse(
            "flash-lite already defaults to MINIMAL; multi-turn chat must not override it",
            conv.getJSONObject("generationConfig").has("thinkingConfig")
        )
        val summary = JSONObject(
            GeminiRequestBuilder.summaryBody("gemini-3.5-flash-lite", "SUMMARY", listOf(ReviewSentence("a", "a.")))
        )
        assertFalse(summary.getJSONObject("generationConfig").has("thinkingConfig"))

        val test = JSONObject(GeminiRequestBuilder.connectionTestBody("gemini-3.5-flash-lite"))
        val thinking = test.getJSONObject("generationConfig").getJSONObject("thinkingConfig")
        assertEquals("MINIMAL", thinking.getString("thinkingLevel"))
        assertFalse(thinking.has("thinkingBudget"))
    }

    @Test
    fun legacyGeminiModelsDoNotGetThinkingConfig() {
        for (model in listOf("gemini-2.5-flash", "gemini-2.0-flash")) {
            val conv = JSONObject(GeminiRequestBuilder.conversationBody(model, "sys", history, "hi"))
            assertFalse(conv.getJSONObject("generationConfig").has("thinkingConfig"))
            val test = JSONObject(GeminiRequestBuilder.connectionTestBody(model))
            assertFalse(test.getJSONObject("generationConfig").has("thinkingConfig"))
        }
    }

    @Test
    fun onlyOfficialHttpsEndpointsAreAllowed() {
        assertTrue(AiEndpoints.isAllowed(OpenAiRequestBuilder.ENDPOINT, AiProvider.OPENAI))
        assertTrue(AiEndpoints.isAllowed(GeminiRequestBuilder.endpoint("gemini-3.8-flash"), AiProvider.GEMINI))
        assertFalse(AiEndpoints.isAllowed("http://api.openai.com/v1/chat/completions", AiProvider.OPENAI))
        assertFalse(AiEndpoints.isAllowed("https://api.openai.com.evil.example/v1", AiProvider.OPENAI))
        assertFalse(AiEndpoints.isAllowed("https://evil.example/v1/chat/completions", AiProvider.OPENAI))
        assertFalse(AiEndpoints.isAllowed(OpenAiRequestBuilder.ENDPOINT, AiProvider.GEMINI))
        assertFalse(AiEndpoints.isAllowed("https://generativelanguage.googleapis.com/x", AiProvider.OPENAI))
        assertFalse(AiEndpoints.isAllowed("http://generativelanguage.googleapis.com/x", AiProvider.GEMINI))
        assertFalse(AiEndpoints.isAllowed(OpenAiRequestBuilder.ENDPOINT, AiProvider.BUILT_IN))
    }

    @Test
    fun modelNamesAreNormalizedAndValidated() {
        assertEquals("gemini-3.8-flash", ModelNames.normalize(" models/gemini-3.8-flash "))
        assertEquals("gpt-4o-mini", AiSettings(AiProvider.OPENAI, "key", "").resolvedModel)
        assertEquals("gemini-3.5-flash-lite", AiSettings(AiProvider.GEMINI, "key", "   ").resolvedModel)
        assertTrue(ModelNames.isValid("gpt-4o-mini"))
        assertTrue(ModelNames.isValid("gemini-2.5-flash"))
        assertFalse(ModelNames.isValid(""))
        assertFalse(ModelNames.isValid("bad model!"))
        assertFalse(ModelNames.isValid("https://evil.example/model"))
        assertFalse(ModelNames.isValid("a"))
    }

    @Test
    fun tokenBudgetsLeaveRoomForThinkingModels() {
        val geminiConn = JSONObject(GeminiRequestBuilder.connectionTestBody())
        val geminiConv = JSONObject(GeminiRequestBuilder.conversationBody("sys", history, "hi"))
        val geminiSummary = JSONObject(GeminiRequestBuilder.summaryBody("sys", listOf(ReviewSentence("a", "a."))))
        assertTrue(geminiConn.getJSONObject("generationConfig").getInt("maxOutputTokens") >= 128)
        assertTrue(geminiConv.getJSONObject("generationConfig").getInt("maxOutputTokens") >= 1024)
        assertTrue(geminiSummary.getJSONObject("generationConfig").getInt("maxOutputTokens") >= 2048)

        val openAiConn = JSONObject(OpenAiRequestBuilder.connectionTestBody("gpt-4o-mini"))
        val openAiConv = JSONObject(OpenAiRequestBuilder.conversationBody("gpt-4o-mini", "sys", history, "hi"))
        val openAiSummary = JSONObject(OpenAiRequestBuilder.summaryBody("gpt-4o-mini", "sys", listOf(ReviewSentence("a", "a."))))
        assertTrue(openAiConn.getInt("max_tokens") >= 64)
        assertTrue(openAiConv.getInt("max_tokens") >= 800)
        assertTrue(openAiSummary.getInt("max_tokens") >= 1500)
    }

    @Test
    fun legacyGeminiModelIsUpgradedToCurrentDefault() {
        assertEquals("gemini-3.5-flash-lite", ModelNames.migrateLegacy(AiProvider.GEMINI, "gemini-2.0-flash"))
        assertEquals("gemini-3.5-flash-lite", AiSettings(AiProvider.GEMINI, "key", "gemini-2.0-flash").resolvedModel)
        assertEquals("gemini-3.5-flash-lite", ModelNames.migrateLegacy(AiProvider.GEMINI, "gemini-3.5-flash-lite"))
        assertEquals("gpt-4o-mini", ModelNames.migrateLegacy(AiProvider.OPENAI, "gpt-4o-mini"))
    }
}
