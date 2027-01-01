package com.jootaanim.kidsvideoenglish

import com.jootaanim.kidsvideoenglish.engine.CorrectionEngine
import com.jootaanim.kidsvideoenglish.engine.SmartContext
import com.jootaanim.kidsvideoenglish.engine.SmartConversationEngine
import com.jootaanim.kidsvideoenglish.engine.TopicId
import com.jootaanim.kidsvideoenglish.engine.TutorId
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartConversationEngineTest {

    private val smart = SmartConversationEngine()
    private val corrector = CorrectionEngine()

    @Test
    fun openingIncludesTutorNameAndQuestion() {
        val emma = smart.opening(TutorId.EMMA, TopicId.SELF_INTRO)
        assertTrue(emma.en.contains("Emma"))
        assertTrue(emma.en.trim().endsWith("?"))
        assertTrue(emma.ko.contains("Emma"))

        val leo = smart.opening(TutorId.LEO, TopicId.SCHOOL)
        assertTrue(leo.en.contains("Leo"))
        assertTrue(leo.en.contains("school"))
    }

    @Test
    fun tutorsHaveDistinctVoices() {
        assertNotEquals(TutorId.EMMA.pitch, TutorId.LEO.pitch)
        assertTrue(TutorId.EMMA.pitch > TutorId.LEO.pitch)
        assertNotEquals(TutorId.EMMA.speechRate, TutorId.LEO.speechRate)
    }

    @Test
    fun correctionIsFoldedIntoReply() {
        val correction = corrector.correct("I go to school yesterday")
        val reply = smart.reply(
            SmartContext(
                tutorId = TutorId.EMMA,
                topicId = TopicId.SCHOOL,
                turnIndex = 0,
                childText = "I go to school yesterday",
                correction = correction
            )
        )
        assertTrue(reply.en.contains("I went to school yesterday."))
        assertTrue(reply.en.contains("Good try!"))
        assertTrue(reply.en.contains("What is your favorite subject at school?"))
        assertTrue(reply.ko.contains("I went to school yesterday."))
    }

    @Test
    fun keywordReplyReactsToChildTopic() {
        val text = "I like soccer"
        val reply = smart.reply(
            SmartContext(
                tutorId = TutorId.LEO,
                topicId = TopicId.HOBBIES,
                turnIndex = 1,
                childText = text,
                correction = corrector.correct(text)
            )
        )
        assertTrue(reply.en.contains("Soccer is so fun!"))
        assertTrue(reply.ko.contains("축구"))
    }

    @Test
    fun turnsRotateThroughPromptsAndFollowUps() {
        val plain = corrector.correct("Yes, I do.")
        val first = smart.reply(SmartContext(TutorId.EMMA, TopicId.FOOD, 0, "Yes, I do.", plain))
        val second = smart.reply(SmartContext(TutorId.EMMA, TopicId.FOOD, 1, "Yes, I do.", plain))
        assertTrue(first.en.contains("breakfast"))
        assertTrue(second.en.contains("cook"))
        assertNotEquals(first.en, second.en)

        val afterPrompts = smart.reply(SmartContext(TutorId.EMMA, TopicId.FOOD, 20, "Yes, I do.", plain))
        assertTrue(afterPrompts.en.isNotBlank())
    }
}
