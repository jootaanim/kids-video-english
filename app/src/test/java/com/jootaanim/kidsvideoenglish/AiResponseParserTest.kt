package com.jootaanim.kidsvideoenglish

import com.jootaanim.kidsvideoenglish.ai.AiProvider
import com.jootaanim.kidsvideoenglish.ai.AiResponseParser
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AiResponseParserTest {

    private val turnJson = """
        {"reply":"Great try! We say: I went to school yesterday. What did you do there?",
         "koreanMeaning":"잘했어! 어제 학교에 갔어라고 말해. 거기서 뭐 했어?",
         "needsCorrection":true,
         "original":"I go to school yesterday",
         "corrected":"I went to school yesterday.",
         "correctedMeaningKo":"나는 어제 학교에 갔어요.",
         "tipKo":"yesterday가 있으면 동사를 과거형으로 바꿔요."}
    """.trimIndent()

    private fun openAiEnvelope(content: String): String {
        val message = JSONObject().put("role", "assistant").put("content", content)
        val choice = JSONObject().put("message", message)
        return JSONObject().put("choices", JSONArray().put(choice)).toString()
    }

    private fun geminiEnvelope(text: String): String {
        val part = JSONObject().put("text", text)
        val content = JSONObject().put("parts", JSONArray().put(part))
        val candidate = JSONObject().put("content", content)
        return JSONObject().put("candidates", JSONArray().put(candidate)).toString()
    }

    @Test
    fun parsesOpenAiEnvelopeAndValidJsonTurn() {
        val raw = openAiEnvelope(turnJson)
        val text = AiResponseParser.assistantText(AiProvider.OPENAI, raw)
        assertNotNull(text)
        assertEquals(turnJson, text)

        val result = AiResponseParser.parseTurn(text)
        assertNotNull(result)
        assertEquals("I went to school yesterday.", result!!.corrected)
        assertEquals("I go to school yesterday", result.original)
        assertTrue(result.needsCorrection)
        assertEquals("나는 어제 학교에 갔어요.", result.correctedMeaningKo)
        assertEquals("yesterday가 있으면 동사를 과거형으로 바꿔요.", result.tipKo)
        assertTrue(result.reply.startsWith("Great try!"))
        assertTrue(result.koreanMeaning.contains("잘했어"))
    }

    @Test
    fun parsesGeminiEnvelopeAndValidJsonTurn() {
        val raw = geminiEnvelope(turnJson)
        val text = AiResponseParser.assistantText(AiProvider.GEMINI, raw)
        assertEquals(turnJson, text)

        val result = AiResponseParser.parseTurn(text)
        assertNotNull(result)
        assertEquals("I went to school yesterday.", result!!.corrected)
    }

    @Test
    fun parsesFencedJsonWithProseAroundIt() {
        val fenced = "Here is the JSON you asked for:\n```json\n$turnJson\n```\nHope this helps!"
        val result = AiResponseParser.parseTurn(fenced)
        assertNotNull(result)
        assertEquals("I went to school yesterday.", result!!.corrected)
        assertTrue(result.needsCorrection)
    }

    @Test
    fun parsesFenceWithoutLanguageTag() {
        val result = AiResponseParser.parseTurn("```\n$turnJson\n```")
        assertNotNull(result)
        assertEquals("I went to school yesterday.", result!!.corrected)
    }

    @Test
    fun malformedResponsesReturnNullForFallback() {
        assertNull(AiResponseParser.parseTurn(null))
        assertNull(AiResponseParser.parseTurn(""))
        assertNull(AiResponseParser.parseTurn("Sorry, I cannot answer that."))
        assertNull(AiResponseParser.parseTurn("{\"reply\": ")) // broken JSON
        assertNull(AiResponseParser.parseTurn("{\"koreanMeaning\":\"no reply key\"}"))
        assertNull(AiResponseParser.parseTurn("{\"reply\":\"   \"}"))
        assertNull(AiResponseParser.assistantText(AiProvider.OPENAI, "not json"))
        assertNull(AiResponseParser.assistantText(AiProvider.GEMINI, "{\"error\":{\"message\":\"quota\"}}"))
        assertNull(AiResponseParser.parseSummary("garbage"))
    }

    @Test
    fun missingCorrectedFallsBackToOriginal() {
        val text = """{"reply":"Nice!","koreanMeaning":"좋아!","needsCorrection":true,"original":"I like dog","corrected":"","tipKo":"a를 붙여요"}"""
        val result = AiResponseParser.parseTurn(text)
        assertNotNull(result)
        assertEquals("I like dog", result!!.corrected)
        assertFalse(result.needsCorrection)
    }

    @Test
    fun parsesSummaryJson() {
        val text = """
            ```json
            {"overview":"오늘은 2문장을 이야기했어요. 잘했어요!",
             "sentences":[
               {"original":"I go to school yesterday","corrected":"I went to school yesterday.","koreanMeaning":"나는 어제 학교에 갔어요.","tipKo":"과거형을 써요.","needsCorrection":true},
               {"original":"I like apples.","corrected":"I like apples.","koreanMeaning":"나는 사과를 좋아해요.","tipKo":"","needsCorrection":false}
             ]}
            ```
        """.trimIndent()
        val summary = AiResponseParser.parseSummary(text)
        assertNotNull(summary)
        assertEquals(2, summary!!.sentences.size)
        assertTrue(summary.overview.contains("2문장"))
        assertEquals("I went to school yesterday.", summary.sentences[0].corrected)
        assertTrue(summary.sentences[0].changed)
        assertEquals("나는 사과를 좋아해요.", summary.sentences[1].meaningKo)
        assertFalse(summary.sentences[1].changed)
    }

    @Test
    fun connectionAndErrorHelpers() {
        assertTrue(AiResponseParser.connectionSucceeded(AiProvider.OPENAI, openAiEnvelope("OK")))
        assertTrue(AiResponseParser.connectionSucceeded(AiProvider.GEMINI, geminiEnvelope("OK")))
        assertFalse(AiResponseParser.connectionSucceeded(AiProvider.OPENAI, "{\"error\":{\"message\":\"bad key\"}}"))
        assertFalse(AiResponseParser.connectionSucceeded(AiProvider.GEMINI, "broken"))

        assertEquals(
            "Incorrect API key provided",
            AiResponseParser.errorMessage(AiProvider.OPENAI, "{\"error\":{\"message\":\"Incorrect API key provided\"}}")
        )
        assertNull(AiResponseParser.errorMessage(AiProvider.OPENAI, "not json"))
    }

    @Test
    fun geminiThoughtPartsAreSkippedAndOnlyAnswerIsUsed() {
        val thought = JSONObject().put("text", "Let me think about this secret reasoning...").put("thought", true)
        val answer = JSONObject().put("text", turnJson)
        val parts = JSONArray().put(thought).put(answer)
        val candidate = JSONObject()
            .put("content", JSONObject().put("parts", parts))
            .put("finishReason", "STOP")
        val raw = JSONObject().put("candidates", JSONArray().put(candidate)).toString()

        val text = AiResponseParser.assistantText(AiProvider.GEMINI, raw)
        assertEquals(turnJson, text)
        assertFalse(text!!.contains("secret reasoning"))
        assertTrue(AiResponseParser.connectionSucceeded(AiProvider.GEMINI, raw))

        val result = AiResponseParser.parseTurn(text)
        assertNotNull(result)
        assertEquals("I went to school yesterday.", result!!.corrected)
    }

    @Test
    fun geminiOnlyThoughtPartsCountsAsEmptyAndReportsFinishReason() {
        val thought = JSONObject().put("text", "thinking...").put("thought", true)
        val candidate = JSONObject()
            .put("content", JSONObject().put("parts", JSONArray().put(thought)))
            .put("finishReason", "MAX_TOKENS")
        val raw = JSONObject().put("candidates", JSONArray().put(candidate)).toString()

        assertNull(AiResponseParser.assistantText(AiProvider.GEMINI, raw))
        assertFalse(AiResponseParser.connectionSucceeded(AiProvider.GEMINI, raw))
        assertEquals("empty response (MAX_TOKENS)", AiResponseParser.emptyResponseReason(AiProvider.GEMINI, raw))
        assertNull(AiResponseParser.emptyResponseReason(AiProvider.GEMINI, geminiEnvelope("OK")))
    }

    @Test
    fun openAiEmptyChoiceReportsFinishReasonToo() {
        val choice = JSONObject().put("finish_reason", "length")
            .put("message", JSONObject().put("role", "assistant").put("content", ""))
        val raw = JSONObject().put("choices", JSONArray().put(choice)).toString()
        assertNull(AiResponseParser.assistantText(AiProvider.OPENAI, raw))
        assertEquals("empty response (length)", AiResponseParser.emptyResponseReason(AiProvider.OPENAI, raw))
    }
}
