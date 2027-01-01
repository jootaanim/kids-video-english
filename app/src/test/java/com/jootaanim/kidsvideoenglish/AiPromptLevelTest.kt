package com.jootaanim.kidsvideoenglish

import com.jootaanim.kidsvideoenglish.ai.AiPrompts
import com.jootaanim.kidsvideoenglish.ai.AiProvider
import com.jootaanim.kidsvideoenglish.ai.AiSummaryResult
import com.jootaanim.kidsvideoenglish.ai.AiTurnResult
import com.jootaanim.kidsvideoenglish.ai.CallContext
import com.jootaanim.kidsvideoenglish.ai.ChatTurn
import com.jootaanim.kidsvideoenglish.ai.ConnectionTestResult
import com.jootaanim.kidsvideoenglish.ai.ConversationAi
import com.jootaanim.kidsvideoenglish.ai.ConversationOrchestrator
import com.jootaanim.kidsvideoenglish.data.ReviewSentence
import com.jootaanim.kidsvideoenglish.engine.AgeGroup
import com.jootaanim.kidsvideoenglish.engine.EnglishLevel
import com.jootaanim.kidsvideoenglish.engine.TopicId
import com.jootaanim.kidsvideoenglish.engine.TutorId
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test

/** v1.1.0: age group and English level are written into the AI prompts and passed to the engine. */
class AiPromptLevelTest {

    @Test
    fun tutorPromptStatesAgeGroupAndLevelRule() {
        val starter = AiPrompts.tutorSystemPrompt(
            tutorName = "Emma",
            tutorId = TutorId.EMMA,
            topicTitle = "Animal friends",
            topicGuide = "animals",
            ageGroup = AgeGroup.AGE_6_7,
            level = EnglishLevel.STARTER
        )
        assertTrue(starter.contains("6-7 years old"))
        assertTrue(starter.contains("Starter."))
        assertTrue(starter.contains("3-6 word sentences"))

        val intermediate = AiPrompts.tutorSystemPrompt(
            tutorName = "Leo",
            tutorId = TutorId.LEO,
            topicTitle = "Mini debate",
            topicGuide = "opinions",
            ageGroup = AgeGroup.AGE_12_13,
            level = EnglishLevel.INTERMEDIATE
        )
        assertTrue(intermediate.contains("12-13 years old"))
        assertTrue(intermediate.contains("Intermediate."))
        assertTrue(intermediate.contains("Why?"))
        assertTrue(intermediate.contains("How did you feel?"))
    }

    @Test
    fun summaryPromptIncludesAgeAndLevel() {
        val prompt = AiPrompts.summarySystemPrompt(AgeGroup.AGE_8_9, EnglishLevel.BEGINNER)
        assertTrue(prompt.contains("8-9 years old"))
        assertTrue(prompt.contains("BEGINNER"))
    }

    private class CapturingAi : ConversationAi {
        override val provider: AiProvider = AiProvider.OPENAI
        override val model: String = "gpt-4o-mini"
        var lastSystemPrompt = ""
        var summaryPrompt = ""

        override suspend fun testConnection(): ConnectionTestResult = ConnectionTestResult(true, model)
        override suspend fun nextTurn(systemPrompt: String, history: List<ChatTurn>, childText: String): AiTurnResult? {
            lastSystemPrompt = systemPrompt
            return AiTurnResult(
                reply = "Great! What do you think?",
                koreanMeaning = "좋아! 어떻게 생각해?",
                needsCorrection = false,
                original = childText,
                corrected = childText,
                tipKo = "",
                correctedMeaningKo = "뜻"
            )
        }

        override suspend fun summarize(systemPrompt: String, sentences: List<ReviewSentence>): AiSummaryResult {
            summaryPrompt = systemPrompt
            return AiSummaryResult(overview = "요약", sentences = sentences)
        }
    }

    @Test
    fun orchestratorPassesAgeAndLevelToAiPromptsAndOfflineEngine() = runTest {
        val ai = CapturingAi()
        val ctx = CallContext(
            tutorId = TutorId.EMMA,
            topicId = TopicId.SCHOOL,
            topicTitle = "School life",
            ageGroup = AgeGroup.AGE_8_9,
            level = EnglishLevel.INTERMEDIATE
        )
        val orchestrator = ConversationOrchestrator(ai = ai)
        orchestrator.respond("I like math.", ctx, emptyList(), 0)
        assertTrue(ai.lastSystemPrompt.contains("8-9 years old"))
        assertTrue(ai.lastSystemPrompt.contains("Intermediate."))
        assertTrue(ai.lastSystemPrompt.contains("School life"))

        val sentences = listOf(ReviewSentence("I like math.", "I like math."))
        orchestrator.summarize(sentences, ctx)
        assertTrue(ai.summaryPrompt.contains("8-9 years old"))
        assertTrue(ai.summaryPrompt.contains("INTERMEDIATE"))

        // Free mode (no AI) uses the intermediate script for the same context.
        val free = ConversationOrchestrator(ai = null)
        val outcome = free.respond("Yes, I do.", ctx, emptyList(), 0)
        assertTrue(outcome.tutorReply.contains("What is the most interesting thing you learned at school this week?"))
    }

    @Test
    fun geminiDefaultModelIsCurrentFlashModel() {
        assertTrue(AiProvider.GEMINI.defaultModel() == "gemini-3.5-flash-lite")
        assertTrue(AiPrompts.ageGroupPromptLabel(AgeGroup.AGE_10_11).contains("10-11"))
    }

    @Test
    fun repeatContinuationRuleAsksForNextQuestionWithoutNewCorrection() {
        val rule = AiPrompts.repeatContinuationRule("I went to school yesterday.")
        assertTrue(rule.contains("I went to school yesterday."))
        assertTrue(rule.contains("twice correctly"))
        assertTrue(rule.contains("next question"))
        assertTrue(rule.contains("needsCorrection\" to false"))
    }
}
