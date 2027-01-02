package com.jootaanim.kidsvideoenglish

import com.jootaanim.kidsvideoenglish.engine.CorrectionEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CorrectionEngineTest {

    private val engine = CorrectionEngine()

    @Test
    fun fixesPastTenseWithYesterday() {
        val r = engine.correct("I go to school yesterday")
        assertTrue(r.changed)
        assertEquals("I went to school yesterday.", r.corrected)
        assertEquals("yesterday_past", r.ruleId)
        assertTrue(r.tipKo.isNotBlank())
    }

    @Test
    fun fixesAgeExpression() {
        val r = engine.correct("I have 10 years old")
        assertTrue(r.changed)
        assertEquals("I am 10 years old.", r.corrected)
        assertEquals("years_old_have", r.ruleId)
        assertEquals("나는 10살입니다.", r.meaningKo)
    }

    @Test
    fun fixesThirdPersonDoesNotAndHave() {
        val dont = engine.correct("He don't like soccer")
        assertTrue(dont.changed)
        assertEquals("He doesn't like soccer.", dont.corrected)

        val has = engine.correct("She have two sister")
        assertTrue(has.changed)
        assertEquals("She has two sisters.", has.corrected)
    }

    @Test
    fun fixesThirdPersonVerbS() {
        val r = engine.correct("He play soccer every day")
        assertTrue(r.changed)
        assertEquals("He plays soccer every day.", r.corrected)
    }

    @Test
    fun keepsAuxiliaryAfterDoesNot() {
        val r = engine.correct("He doesn't play soccer.")
        assertFalse(r.changed)
        assertEquals("He doesn't play soccer.", r.corrected)
    }

    @Test
    fun fixesVeryBeforeVerb() {
        val r = engine.correct("I very like pizza")
        assertTrue(r.changed)
        assertEquals("I really like pizza.", r.corrected)
        assertEquals("very_verb", r.ruleId)
    }

    @Test
    fun fixesWantToInfinitive() {
        val r = engine.correct("I want go home")
        assertTrue(r.changed)
        assertEquals("I want to go home.", r.corrected)
    }

    @Test
    fun addsMissingArticle() {
        val r = engine.correct("I have dog")
        assertTrue(r.changed)
        assertEquals("I have a dog.", r.corrected)
        assertEquals("missing_article", r.ruleId)
    }

    @Test
    fun fixesBePlusBaseVerbAndIngWithoutBe() {
        assertEquals("I go to school.", engine.correct("I am go to school").corrected)
        assertEquals("I am playing soccer.", engine.correct("I playing soccer").corrected)
    }

    @Test
    fun fixesPrepositionsAndPlurals() {
        assertEquals("I go there.", engine.correct("I go to there").corrected)
        assertEquals("I went to school on foot.", engine.correct("I went to school by foot").corrected)
        assertEquals("There are many books.", engine.correct("There is many books").corrected)
    }

    @Test
    fun fixesAdjectiveConfusion() {
        assertEquals("I am bored.", engine.correct("I am boring").corrected)
        assertEquals("I am interested in soccer.", engine.correct("I am interesting in soccer").corrected)
    }

    @Test
    fun fixesContractionSpellingAndPossessive() {
        assertEquals("I don't like it.", engine.correct("I dont like it").corrected)
        assertEquals("Its name is Coco.", engine.correct("It's name is Coco").corrected)
    }

    @Test
    fun correctSentencesAreNotFlagged() {
        val cases = listOf(
            "I am 10 years old.",
            "I like apples.",
            "How old are you?",
            "I'm 10 years old.",
            "My name is Joon."
        )
        for (sentence in cases) {
            val r = engine.correct(sentence)
            assertFalse("Should not flag: $sentence", r.changed)
        }
        assertEquals("I like apples.", engine.correct("I like apples.").corrected)
    }

    @Test
    fun capitalizationOnlyIsPolishedWithoutCorrectionFlag() {
        val r = engine.correct("my name is mina")
        assertFalse(r.changed)
        assertEquals("My name is mina.", r.corrected)
    }

    @Test
    fun emptyInputIsSafe() {
        val r = engine.correct("   ")
        assertFalse(r.changed)
        assertEquals("", r.corrected)
    }

    /**
     * v1.2.1: the representative kid mistakes from the user report must all be corrected with a
     * kind tip, so the correction card always has something to show.
     */
    @Test
    fun fixesRepresentativeKidMistakes() {
        val cases = listOf(
            "I go school yesterday" to "I went to school yesterday.",
            "I go to school yesterday" to "I went to school yesterday.",
            "I am like apple" to "I like apples.",
            "She have a cat" to "She has a cat.",
            "I want play" to "I want to play.",
            "Me happy" to "I am happy.",
            "Me like apples" to "I like apples.",
            "I no like vegetables" to "I don't like vegetables.",
            "I not go to school" to "I don't go to school.",
            "I have 10 years old" to "I am 10 years old.",
            "I playing soccer" to "I am playing soccer.",
            "He play soccer" to "He plays soccer.",
            "I have dog" to "I have a dog."
        )
        for ((said, expected) in cases) {
            val r = engine.correct(said)
            assertTrue("should be corrected: $said -> ${r.corrected}", r.changed)
            assertEquals("correction for \"$said\"", expected, r.corrected)
            assertTrue("tip for \"$said\"", r.tipKo.isNotBlank())
            assertTrue("rule id for \"$said\"", r.ruleId != "ok")
        }
    }

    @Test
    fun naturalKidAnswersAreNotCorrected() {
        val cases = listOf(
            "I like apples.",
            "Yes, I do.",
            "She has a cat.",
            "I want to play.",
            "I am happy.",
            "I went to school yesterday.",
            "My name is Mina."
        )
        for (sentence in cases) {
            val r = engine.correct(sentence)
            assertFalse("Should not flag: $sentence", r.changed)
        }
    }
}
