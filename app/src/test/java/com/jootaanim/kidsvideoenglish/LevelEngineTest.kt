package com.jootaanim.kidsvideoenglish

import com.jootaanim.kidsvideoenglish.engine.CorrectionEngine
import com.jootaanim.kidsvideoenglish.engine.EnglishLevel
import com.jootaanim.kidsvideoenglish.engine.SmartContext
import com.jootaanim.kidsvideoenglish.engine.SmartConversationEngine
import com.jootaanim.kidsvideoenglish.engine.TopicId
import com.jootaanim.kidsvideoenglish.engine.TopicScripts
import com.jootaanim.kidsvideoenglish.engine.TutorId
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** v1.1.0: the offline engine follows the child's English level. */
class LevelEngineTest {

    private val smart = SmartConversationEngine()
    private val corrector = CorrectionEngine()

    @Test
    fun starterAndIntermediateScriptsUseDifferentToneAndLength() {
        var starterShorterCount = 0
        for (topic in TopicId.entries) {
            val starter = TopicScripts.script(topic, EnglishLevel.STARTER)
            val beginner = TopicScripts.script(topic, EnglishLevel.BEGINNER)
            val intermediate = TopicScripts.script(topic, EnglishLevel.INTERMEDIATE)
            assertNotEquals("$topic starter vs beginner opening", starter.opening.en, beginner.opening.en)
            val starterAvg = starter.prompts.sumOf { it.en.length } / starter.prompts.size
            val interAvg = intermediate.prompts.sumOf { it.en.length } / intermediate.prompts.size
            if (starterAvg < interAvg) starterShorterCount++

            val intermediateText = (intermediate.prompts + intermediate.followUps).joinToString(" ") { it.en.lowercase() }
            assertTrue("$topic intermediate should ask why", intermediateText.contains("why"))
        }
        assertTrue("Starter prompts should be shorter for most topics ($starterShorterCount/24)", starterShorterCount >= 20)

        var feelCount = 0
        for (topic in TopicId.entries) {
            val intermediate = TopicScripts.script(topic, EnglishLevel.INTERMEDIATE)
            val text = (intermediate.prompts + intermediate.followUps).joinToString(" ") { it.en.lowercase() }
            if (text.contains("how do you feel") || text.contains("how did you feel") || text.contains("how would you feel")) {
                feelCount++
            }
        }
        assertTrue("Intermediate scripts should ask about feelings ($feelCount/24)", feelCount >= 20)
    }

    @Test
    fun openingAndPromptsFollowSelectedLevel() {
        val starterOpening = smart.opening(TutorId.EMMA, TopicId.SCHOOL, EnglishLevel.STARTER)
        val beginnerOpening = smart.opening(TutorId.EMMA, TopicId.SCHOOL, EnglishLevel.BEGINNER)
        val intermediateOpening = smart.opening(TutorId.EMMA, TopicId.SCHOOL, EnglishLevel.INTERMEDIATE)
        assertNotEquals(starterOpening.en, beginnerOpening.en)
        assertNotEquals(beginnerOpening.en, intermediateOpening.en)
        assertTrue(starterOpening.ko.contains("Emma"))

        val plain = corrector.correct("Yes, I do.")
        val starterReply = smart.reply(
            SmartContext(TutorId.EMMA, TopicId.SCHOOL, 0, "Yes, I do.", plain, level = EnglishLevel.STARTER)
        )
        val beginnerReply = smart.reply(
            SmartContext(TutorId.EMMA, TopicId.SCHOOL, 0, "Yes, I do.", plain, level = EnglishLevel.BEGINNER)
        )
        val intermediateReply = smart.reply(
            SmartContext(TutorId.EMMA, TopicId.SCHOOL, 0, "Yes, I do.", plain, level = EnglishLevel.INTERMEDIATE)
        )
        assertTrue(starterReply.en.contains("What do you do at school?"))
        assertTrue(beginnerReply.en.contains("What is your favorite subject at school?"))
        assertTrue(intermediateReply.en.contains("What is the most interesting thing you learned at school this week?"))
        assertNotEquals(starterReply.en, intermediateReply.en)
    }

    @Test
    fun correctionWordingChangesWithLevel() {
        val text = "I go to school yesterday"
        val correction = corrector.correct(text)
        val starter = smart.reply(
            SmartContext(TutorId.EMMA, TopicId.SCHOOL, 0, text, correction, level = EnglishLevel.STARTER)
        )
        val beginner = smart.reply(
            SmartContext(TutorId.EMMA, TopicId.SCHOOL, 0, text, correction, level = EnglishLevel.BEGINNER)
        )
        val intermediate = smart.reply(
            SmartContext(TutorId.EMMA, TopicId.SCHOOL, 0, text, correction, level = EnglishLevel.INTERMEDIATE)
        )
        assertTrue("Starter uses a tiny fix prompt: ${starter.en}", starter.en.contains("Say \"I went to school yesterday.\""))
        assertTrue(beginner.en.contains("Good try! We can say \"I went to school yesterday.\" instead."))
        assertTrue(intermediate.en.contains("A more natural way is \"I went to school yesterday.\""))
        assertTrue(starter.en.contains("I went to school yesterday."))
        assertTrue(starter.ko.contains("I went to school yesterday."))
    }

    @Test
    fun keywordReactionKeepsPraiseWhenNothingNeedsFixing() {
        val plain = corrector.correct("I like soccer.")
        val reply = smart.reply(
            SmartContext(TutorId.LEO, TopicId.HOBBIES, 1, "I like soccer.", plain, level = EnglishLevel.STARTER)
        )
        assertTrue(reply.en.contains("Soccer is so fun!"))
        assertTrue(reply.en.startsWith("Good job!") || reply.en.startsWith("Great!") || reply.en.startsWith("Nice!"))
    }
}
