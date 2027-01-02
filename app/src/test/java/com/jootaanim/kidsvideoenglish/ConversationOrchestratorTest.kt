package com.jootaanim.kidsvideoenglish

import com.jootaanim.kidsvideoenglish.ai.AiProvider
import com.jootaanim.kidsvideoenglish.ai.AiSummaryResult
import com.jootaanim.kidsvideoenglish.ai.AiTurnResult
import com.jootaanim.kidsvideoenglish.ai.CallContext
import com.jootaanim.kidsvideoenglish.ai.ChatTurn
import com.jootaanim.kidsvideoenglish.ai.ConnectionTestResult
import com.jootaanim.kidsvideoenglish.ai.ConversationAi
import com.jootaanim.kidsvideoenglish.ai.ConversationOrchestrator
import com.jootaanim.kidsvideoenglish.data.ReviewSentence
import com.jootaanim.kidsvideoenglish.engine.EnglishLevel
import com.jootaanim.kidsvideoenglish.engine.SmartConversationEngine
import com.jootaanim.kidsvideoenglish.engine.TopicId
import com.jootaanim.kidsvideoenglish.engine.TutorId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ConversationOrchestratorTest {

    private val ctx = CallContext(TutorId.EMMA, TopicId.SCHOOL, "School life")

    private class FakeAi(
        providerType: AiProvider = AiProvider.OPENAI,
        var turn: AiTurnResult? = null,
        var summary: AiSummaryResult? = null,
        var throws: Throwable? = null
    ) : ConversationAi {
        override val provider: AiProvider = providerType
        override val model: String = "gpt-4o-mini"
        var turnCalls = 0
        var summaryCalls = 0

        override suspend fun testConnection(): ConnectionTestResult = ConnectionTestResult(true, model)

        override suspend fun nextTurn(systemPrompt: String, history: List<ChatTurn>, childText: String): AiTurnResult? {
            turnCalls++
            throws?.let { throw it }
            assertTrue(systemPrompt.contains("Emma"))
            assertTrue(systemPrompt.contains("School life"))
            return turn
        }

        override suspend fun summarize(systemPrompt: String, sentences: List<ReviewSentence>): AiSummaryResult? {
            summaryCalls++
            throws?.let { throw it }
            return summary
        }
    }

    @Test
    fun freeModeUsesOfflineCorrectionAndReply() = runTest {
        val orchestrator = ConversationOrchestrator(ai = null)
        val outcome = orchestrator.respond("I go to school yesterday", ctx, emptyList(), 0)
        assertEquals("builtin", outcome.engine)
        assertFalse(outcome.fallbackNotice)
        assertTrue(outcome.needsCorrection)
        assertEquals("I went to school yesterday.", outcome.corrected)
        assertTrue(outcome.tutorReply.contains("I went to school yesterday."))
        assertTrue(outcome.tipKo.isNotBlank())
    }

    @Test
    fun aiModeReturnsStructuredTurnFromProvider() = runTest {
        val ai = FakeAi(
            turn = AiTurnResult(
                reply = "Nice! We say 'I have a dog.' What is its name?",
                koreanMeaning = "좋아! 'I have a dog.'라고 해. 이름이 뭐야?",
                needsCorrection = true,
                original = "I have dog",
                corrected = "I have a dog.",
                tipKo = "하나를 말할 때는 a를 붙여요.",
                correctedMeaningKo = "나는 강아지가 있어요."
            )
        )
        val orchestrator = ConversationOrchestrator(ai = ai)
        val outcome = orchestrator.respond("I have dog", ctx, listOf(ChatTurn("child", "hi")), 1)
        assertEquals(1, ai.turnCalls)
        assertEquals("openai", outcome.engine)
        assertFalse(outcome.fallbackNotice)
        assertTrue(outcome.tutorReply.contains("I have a dog."))
        assertTrue(outcome.needsCorrection)
        assertEquals("I have a dog.", outcome.corrected)
        assertEquals("나는 강아지가 있어요.", outcome.meaningKo)
        assertEquals("하나를 말할 때는 a를 붙여요.", outcome.tipKo)
    }

    @Test
    fun aiModeWithoutCorrectionKeepsOriginalAndMeaning() = runTest {
        val ai = FakeAi(
            turn = AiTurnResult(
                reply = "Great! Where do you live?",
                koreanMeaning = "좋아! 어디에 살아?",
                needsCorrection = false,
                original = "I live in Seoul.",
                corrected = "I live in Seoul.",
                tipKo = "",
                correctedMeaningKo = "나는 서울에 살아요."
            )
        )
        val outcome = ConversationOrchestrator(ai = ai).respond("I live in Seoul.", ctx, emptyList(), 0)
        assertFalse(outcome.needsCorrection)
        assertEquals("I live in Seoul.", outcome.corrected)
        assertEquals("나는 서울에 살아요.", outcome.meaningKo)
    }

    @Test
    fun malformedAiTurnFallsBackToOfflineEngineWithNotice() = runTest {
        val ai = FakeAi(turn = null) // parser returns null for malformed output
        val outcome = ConversationOrchestrator(ai = ai).respond("I have dog", ctx, emptyList(), 0)
        assertEquals(1, ai.turnCalls)
        assertEquals("builtin", outcome.engine)
        assertTrue(outcome.fallbackNotice)
        assertEquals("I have a dog.", outcome.corrected)
    }

    @Test
    fun aiSkippingACorrectionIsCaughtByTheOfflineSecondCheck() = runTest {
        // The model answers politely but reports nothing to fix for a sentence with a clear mistake.
        val ai = FakeAi(
            turn = AiTurnResult(
                reply = "Nice! What else do you like?",
                koreanMeaning = "좋아! 또 뭐를 좋아해?",
                needsCorrection = false,
                original = "I have dog",
                corrected = "I have dog",
                tipKo = "",
                correctedMeaningKo = ""
            )
        )
        val outcome = ConversationOrchestrator(ai = ai).respond("I have dog", ctx, emptyList(), 0)
        assertEquals("openai", outcome.engine)
        assertTrue("the offline corrector still catches it", outcome.needsCorrection)
        assertEquals("I have a dog.", outcome.corrected)
        assertTrue(outcome.tipKo.isNotBlank())
        assertTrue(outcome.meaningKo.isNotBlank())
    }

    @Test
    fun aiCorrectedSentenceWithoutTheFlagStillShowsACorrection() = runTest {
        val ai = FakeAi(
            turn = AiTurnResult(
                reply = "Great!",
                koreanMeaning = "좋아!",
                needsCorrection = false,
                original = "She have a cat",
                corrected = "She has a cat.",
                tipKo = "",
                correctedMeaningKo = "그녀는 고양이가 있어요."
            )
        )
        val outcome = ConversationOrchestrator(ai = ai).respond("She have a cat", ctx, emptyList(), 0)
        assertTrue(outcome.needsCorrection)
        assertEquals("She has a cat.", outcome.corrected)
        assertEquals("그녀는 고양이가 있어요.", outcome.meaningKo)
    }

    @Test
    fun aiCorrectionWithATipIsKeptAsIs() = runTest {
        val ai = FakeAi(
            turn = AiTurnResult(
                reply = "Good try!",
                koreanMeaning = "좋아!",
                needsCorrection = true,
                original = "I want play",
                corrected = "I want to play.",
                tipKo = "want 뒤에는 to를 넣어요.",
                correctedMeaningKo = "나는 놀고 싶어요."
            )
        )
        val outcome = ConversationOrchestrator(ai = ai).respond("I want play", ctx, emptyList(), 0)
        assertTrue(outcome.needsCorrection)
        assertEquals("I want to play.", outcome.corrected)
        assertEquals("want 뒤에는 to를 넣어요.", outcome.tipKo)
    }

    @Test
    fun aiExceptionFallsBackToOfflineEngineWithNotice() = runTest {
        val ai = FakeAi(throws = IllegalStateException("network down"))
        val outcome = ConversationOrchestrator(ai = ai).respond("I have dog", ctx, emptyList(), 0)
        assertEquals("builtin", outcome.engine)
        assertTrue(outcome.fallbackNotice)
        assertTrue(outcome.needsCorrection)
    }

    @Test
    fun cancellationFromAiIsRethrownNotSwallowed() = runTest {
        val ai = FakeAi(throws = CancellationException("user left the call"))
        val thrown = runCatching {
            ConversationOrchestrator(ai = ai).respond("hello", ctx, emptyList(), 0)
        }.exceptionOrNull()
        assertTrue("Expected CancellationException, got $thrown", thrown is CancellationException)
    }

    @Test
    fun offlineSummaryFillsMeaningsFromPhrasebook() = runTest {
        val sentences = listOf(
            ReviewSentence(original = "I go to school yesterday", corrected = "I went to school yesterday.", changed = true, tipKo = "과거형"),
            ReviewSentence(original = "I like apples.", corrected = "I like apples.")
        )
        val outcome = ConversationOrchestrator(ai = null).summarize(sentences, ctx)
        assertFalse(outcome.usedAi)
        assertNull(outcome.overview)
        assertEquals(2, outcome.sentences.size)
        assertEquals("나는 어제 학교에 갔어요.", outcome.sentences[0].meaningKo)
        assertEquals("나는 사과를 좋아해요.", outcome.sentences[1].meaningKo)
        assertEquals("과거형", outcome.sentences[0].tipKo)
    }

    @Test
    fun aiSummaryIsMergedPerSentence() = runTest {
        val sentences = listOf(
            ReviewSentence(original = "I have dog", corrected = "I have dog", changed = false),
            ReviewSentence(original = "I like apples.", corrected = "I like apples.", changed = false, meaningKo = "기존 뜻")
        )
        val ai = FakeAi(
            summary = AiSummaryResult(
                overview = "오늘 강아지 이야기를 잘했어요!",
                sentences = listOf(
                    ReviewSentence(original = "I have dog", corrected = "I have a dog.", meaningKo = "나는 강아지가 있어요.", tipKo = "a를 붙여요.", changed = true),
                    ReviewSentence(original = "I like apples.", corrected = "I like apples.", meaningKo = "사과를 좋아해요.", tipKo = "", changed = false)
                )
            )
        )
        val outcome = ConversationOrchestrator(ai = ai).summarize(sentences, ctx)
        assertTrue(outcome.usedAi)
        assertEquals("openai", outcome.engine)
        assertEquals("오늘 강아지 이야기를 잘했어요!", outcome.overview)
        assertEquals("I have a dog.", outcome.sentences[0].corrected)
        assertTrue(outcome.sentences[0].changed)
        assertEquals("나는 강아지가 있어요.", outcome.sentences[0].meaningKo)
        assertEquals("a를 붙여요.", outcome.sentences[0].tipKo)
        assertEquals("사과를 좋아해요.", outcome.sentences[1].meaningKo)
    }

    @Test
    fun aiSummaryFailureFallsBackToOfflineSummary() = runTest {
        val sentences = listOf(
            ReviewSentence(original = "I have dog", corrected = "I have a dog.", changed = true)
        )
        val ai = FakeAi(throws = RuntimeException("timeout"))
        val outcome = ConversationOrchestrator(ai = ai).summarize(sentences, ctx)
        assertFalse(outcome.usedAi)
        assertNull(outcome.overview)
        assertNotNull(outcome.sentences)
        assertEquals(1, outcome.sentences.size)
    }

    @Test
    fun freeModeContinueAfterRepeat_returnsPendingNextQuestionFromScript() = runTest {
        val engine = SmartConversationEngine()
        val expected = engine.nextPrompt(engine.scriptFor(TopicId.SCHOOL, EnglishLevel.DEFAULT), 0)
        val next = ConversationOrchestrator(ai = null)
            .continueAfterRepeat(ctx, emptyList(), "I went to school yesterday.", 1)
        assertEquals(expected.en, next.en)
        assertEquals(expected.ko, next.ko)
        assertTrue("Next turn should be a question: ${next.en}", next.en.contains("?"))
    }

    @Test
    fun aiModeContinueAfterRepeat_asksAiOnceAndReturnsNextQuestion() = runTest {
        val ai = FakeAi(
            turn = AiTurnResult(
                reply = "Great! Now, what is your favorite subject?",
                koreanMeaning = "좋아! 이제 가장 좋아하는 과목은 뭐야?",
                needsCorrection = false,
                original = "I went to school yesterday.",
                corrected = "I went to school yesterday.",
                tipKo = ""
            )
        )
        val next = ConversationOrchestrator(ai = ai).continueAfterRepeat(
            ctx,
            listOf(ChatTurn("child", "I went to school yesterday.")),
            "I went to school yesterday.",
            1
        )
        assertEquals("One AI request per continuation", 1, ai.turnCalls)
        assertEquals("Great! Now, what is your favorite subject?", next.en)
        assertEquals("좋아! 이제 가장 좋아하는 과목은 뭐야?", next.ko)
    }

    @Test
    fun continueAfterRepeat_aiFailureOrMalformedReply_fallsBackToOfflineQuestionOnce() = runTest {
        val expected = ConversationOrchestrator(ai = null).nextOfflineQuestion(ctx, 1)

        val failing = FakeAi(throws = RuntimeException("timeout"))
        val next = ConversationOrchestrator(ai = failing)
            .continueAfterRepeat(ctx, emptyList(), "I went to school yesterday.", 1)
        assertEquals(1, failing.turnCalls)
        assertEquals(expected.en, next.en)

        val empty = FakeAi(turn = null)
        val next2 = ConversationOrchestrator(ai = empty)
            .continueAfterRepeat(ctx, emptyList(), "I went to school yesterday.", 1)
        assertEquals(1, empty.turnCalls)
        assertEquals(expected.en, next2.en)
    }

    @Test
    fun cancellationFromAiDuringContinueAfterRepeatIsRethrown() = runTest {
        val ai = FakeAi(throws = CancellationException("call ended"))
        val thrown = runCatching {
            ConversationOrchestrator(ai = ai)
                .continueAfterRepeat(ctx, emptyList(), "I went to school yesterday.", 1)
        }.exceptionOrNull()
        assertTrue("Expected CancellationException, got $thrown", thrown is CancellationException)
    }
}
