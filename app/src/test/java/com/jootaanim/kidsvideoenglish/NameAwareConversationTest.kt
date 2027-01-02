package com.jootaanim.kidsvideoenglish

import com.jootaanim.kidsvideoenglish.ai.AiPrompts
import com.jootaanim.kidsvideoenglish.ai.CallContext
import com.jootaanim.kidsvideoenglish.ai.ConversationOrchestrator
import com.jootaanim.kidsvideoenglish.engine.ChildNameQuestions
import com.jootaanim.kidsvideoenglish.engine.CorrectionEngine
import com.jootaanim.kidsvideoenglish.engine.EnglishLevel
import com.jootaanim.kidsvideoenglish.engine.SmartContext
import com.jootaanim.kidsvideoenglish.engine.SmartConversationEngine
import com.jootaanim.kidsvideoenglish.engine.TopicId
import com.jootaanim.kidsvideoenglish.engine.TutorId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.2.2 feedback: "이름을 넣었는데 첫 대화에서 하이 제이크라고 하고 이름이 뭐냐고 또 물어봐".
 * When the child's name is set, the opening, every follow-up question and the AI prompt treat
 * the name as already known — the tutor never asks "What's your name?" again.
 */
class NameAwareConversationTest {

    private val smart = SmartConversationEngine()
    private val corrector = CorrectionEngine()
    private val name = "Jake"

    @Test
    fun childNameQuestionDetectorMatchesOnlyTheChildsOwnName() {
        assertTrue(ChildNameQuestions.asksChildName("What is your name?"))
        assertTrue(ChildNameQuestions.asksChildName("What's your name?"))
        assertTrue(ChildNameQuestions.asksChildName("Hi! Nice to meet you. What is your name?"))
        assertTrue(ChildNameQuestions.asksChildName("Good! Tell me your name again."))
        assertTrue(ChildNameQuestions.asksChildName("이름이 뭐야?"))
        // Other people's (or pets') names must not be filtered.
        assertFalse(ChildNameQuestions.asksChildName("Do you have a pet? What is its name?"))
        assertFalse(ChildNameQuestions.asksChildName("What is your dog's name?"))
        assertFalse(ChildNameQuestions.asksChildName("How old are you?"))
    }

    @Test
    fun selfIntroOpeningWithNameNeverAsksTheNameAgain() {
        for (level in EnglishLevel.entries) {
            for (tutor in TutorId.entries) {
                val opening = smart.opening(tutor, TopicId.SELF_INTRO, level, childName = name)
                assertTrue("greets with the name: ${opening.en}", opening.en.contains("Hi, $name!"))
                assertFalse("never asks the name: ${opening.en}", ChildNameQuestions.asksChildName(opening.en))
                assertTrue("moves on to another question: ${opening.en}", opening.en.trim().endsWith("?"))
                assertTrue("Korean line greets by name", opening.ko.contains(name))
                assertFalse("Korean line never asks the name", opening.ko.contains("이름이 뭐"))
            }
        }
        // Without a name, asking the name is still fine.
        val unnamed = smart.opening(TutorId.EMMA, TopicId.SELF_INTRO)
        assertTrue(unnamed.en.contains("What is your name?"))
    }

    @Test
    fun selfIntroFollowUpsWithNameAskAboutOtherThings() {
        for (level in EnglishLevel.entries) {
            for (turn in 0..12) {
                val ctx = SmartContext(
                    tutorId = TutorId.EMMA,
                    topicId = TopicId.SELF_INTRO,
                    turnIndex = turn,
                    childText = "Yes, I do.",
                    correction = corrector.correct("Yes, I do."),
                    level = level,
                    childName = name
                )
                val reply = smart.reply(ctx)
                assertFalse(
                    "turn $turn/$level must not ask the child's name again: ${reply.en}",
                    ChildNameQuestions.asksChildName(reply.en)
                )
                assertTrue("reply is never blank", reply.en.isNotBlank())
            }
        }
    }

    @Test
    fun everyTopicSkipsNameQuestionsWhenTheNameIsKnown() {
        for (topic in TopicId.entries) {
            for (level in EnglishLevel.entries) {
                val opening = smart.opening(TutorId.LEO, topic, level, childName = name)
                assertFalse("opening $topic/$level: ${opening.en}", ChildNameQuestions.asksChildName(opening.en))
                for (turn in 0..8) {
                    val reply = smart.reply(
                        SmartContext(
                            tutorId = TutorId.LEO,
                            topicId = topic,
                            turnIndex = turn,
                            childText = "I like it.",
                            correction = corrector.correct("I like it."),
                            level = level,
                            childName = name
                        )
                    )
                    assertFalse("$topic/$level turn $turn: ${reply.en}", ChildNameQuestions.asksChildName(reply.en))
                }
            }
        }
    }

    @Test
    fun orchestratorPassesChildNameToOfflineEngineAndAiPrompt() {
        val ctx = CallContext(
            tutorId = TutorId.COCO,
            topicId = TopicId.SELF_INTRO,
            topicTitle = "Introducing myself",
            level = EnglishLevel.BEGINNER,
            childName = name
        )
        val orchestrator = ConversationOrchestrator()
        val opening = orchestrator.opening(ctx)
        assertTrue(opening.en.contains("Hi, $name! I'm Coco."))
        assertFalse("offline opening asks another question, not the name", opening.en.contains("your name", ignoreCase = true))

        val prompt = orchestrator.tutorSystemPrompt(ctx)
        assertTrue(prompt.contains("The child's name is \"$name\"."))
        assertTrue(prompt.contains("You already know their name"))
        assertTrue(prompt.contains("NEVER ask their name"))
        assertTrue(prompt.contains("never ask \"What's your name?\""))

        // Without a name no name rule is added.
        val plain = AiPrompts.tutorSystemPrompt("Emma", TutorId.EMMA, "Animals", "animals")
        assertFalse(plain.contains("You already know their name"))
        assertFalse(plain.contains("The child's name is"))
    }

    @Test
    fun aiPromptAlwaysLimitsGoodbyesToTwoExchanges() {
        val prompt = AiPrompts.tutorSystemPrompt("Emma", TutorId.EMMA, "Food", "food", childName = name)
        assertTrue(prompt.contains("Goodbyes are limited to at most two exchanges"))
        assertTrue(prompt.contains("do not start a goodbye chain"))
        // The greeting prompt still teaches corrections after the v1.2.2 additions.
        assertTrue(prompt.contains("needsCorrection"))
        assertEquals(true, prompt.contains("high five"))
    }
}
