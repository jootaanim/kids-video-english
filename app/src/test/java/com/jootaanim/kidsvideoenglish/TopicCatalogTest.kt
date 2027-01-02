package com.jootaanim.kidsvideoenglish

import com.jootaanim.kidsvideoenglish.engine.AgeGroup
import com.jootaanim.kidsvideoenglish.engine.EnglishLevel
import com.jootaanim.kidsvideoenglish.engine.TopicCatalog
import com.jootaanim.kidsvideoenglish.engine.TopicId
import com.jootaanim.kidsvideoenglish.engine.TopicScripts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** v1.1.0: topics, age/level tags, recommendation filtering and multi-turn scripts. v1.2.2: 35 basic topics. */
class TopicCatalogTest {

    @Test
    fun catalogHas35TopicsMatchingEnum() {
        val catalog = TopicCatalog.all
        assertEquals(35, catalog.size)
        assertEquals(35, TopicId.entries.size)
        assertEquals(TopicId.entries.toSet(), catalog.map { it.id }.toSet())
        for (meta in catalog) {
            assertTrue("${meta.id} age window", meta.minAge in 6..13 && meta.maxAge in meta.minAge..13)
            assertTrue("${meta.id} level window", meta.minLevel.rank <= meta.maxLevel.rank)
        }
    }

    @Test
    fun everyTopicHasMultiTurnScriptForEveryLevel() {
        for (topic in TopicId.entries) {
            for (level in EnglishLevel.entries) {
                val script = TopicScripts.script(topic, level)
                assertTrue("$topic $level opening EN", script.opening.en.isNotBlank())
                assertTrue("$topic $level opening KO", script.opening.ko.isNotBlank())
                assertTrue("$topic $level needs 3+ prompts but had ${script.prompts.size}", script.prompts.size >= 3)
                assertTrue("$topic $level needs 2+ follow-ups", script.followUps.size >= 2)
                for (line in script.prompts + script.followUps) {
                    assertTrue("$topic $level blank EN line", line.en.isNotBlank())
                    assertTrue("$topic $level blank KO line", line.ko.isNotBlank())
                }
                assertTrue("$topic $level guide", script.aiGuide.isNotBlank())
                assertTrue("$topic $level opening ends with question", script.opening.en.trim().endsWith("?"))
            }
        }
    }

    @Test
    fun recommendationFiltersByAgeAndLevel() {
        for (age in AgeGroup.entries) {
            for (level in EnglishLevel.entries) {
                val recommended = TopicCatalog.recommended(age, level)
                assertTrue("No topics recommended for $age/$level", recommended.isNotEmpty())
                for (meta in recommended) {
                    assertTrue("$age/$level should match ${meta.id}", TopicCatalog.isRecommended(meta.id, age, level))
                }
                val ordered = TopicCatalog.orderedFor(age, level)
                assertEquals(35, ordered.size)
                assertEquals(recommended.map { it.id }, ordered.take(recommended.size).map { it.id })
                assertEquals(35, recommended.size + TopicCatalog.others(age, level).size)
            }
        }
    }

    @Test
    fun youngerStarterGetsEasyTopicsAndOlderIntermediateGetsAdvancedTopics() {
        val young = TopicCatalog.recommended(AgeGroup.AGE_6_7, EnglishLevel.STARTER).map { it.id }
        assertTrue(TopicId.COLORS_NUMBERS in young)
        assertTrue(TopicId.ANIMALS in young)
        assertTrue(TopicId.TOYS_PLAY in young)
        assertFalse(TopicId.MINI_DEBATE in young)
        assertFalse(TopicId.SPACE_SCIENCE in young)

        val older = TopicCatalog.recommended(AgeGroup.AGE_12_13, EnglishLevel.INTERMEDIATE).map { it.id }
        assertTrue(TopicId.MINI_DEBATE in older)
        assertTrue(TopicId.SPACE_SCIENCE in older)
        assertTrue(TopicId.ENVIRONMENT in older)
        assertTrue(TopicId.BOOKS_MOVIES in older)
        assertFalse(TopicId.COLORS_NUMBERS in older)

        val default = TopicCatalog.recommended(AgeGroup.DEFAULT, EnglishLevel.DEFAULT).map { it.id }
        assertTrue(TopicId.SCHOOL in default)
        assertTrue(TopicId.FOOD in default)
        assertTrue(TopicId.HOBBIES in default)
        assertFalse(TopicId.MINI_DEBATE in default)
        assertTrue("default profile should get plenty of choices", default.size >= 10)
    }

    @Test
    fun ageAndLevelParseWithDefaults() {
        assertEquals(AgeGroup.AGE_10_11, AgeGroup.fromKey(null))
        assertEquals(AgeGroup.AGE_10_11, AgeGroup.fromKey("unknown"))
        assertEquals(AgeGroup.AGE_6_7, AgeGroup.fromKey("age_6_7"))
        assertEquals(AgeGroup.AGE_12_13, AgeGroup.fromKey("age_12_13"))
        assertEquals(EnglishLevel.BEGINNER, EnglishLevel.fromKey(null))
        assertEquals(EnglishLevel.BEGINNER, EnglishLevel.fromKey("nope"))
        assertEquals(EnglishLevel.STARTER, EnglishLevel.fromKey("starter"))
        assertEquals(EnglishLevel.INTERMEDIATE, EnglishLevel.fromKey("intermediate"))
    }
}
