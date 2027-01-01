package com.jootaanim.kidsvideoenglish

import com.jootaanim.kidsvideoenglish.speech.RecognitionCandidatePicker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.1.2: multi-candidate speech recognition picker. With a Repeat After Me target it picks the
 * candidate closest to the corrected sentence; otherwise the most confident English candidate.
 */
class RecognitionCandidatePickerTest {

    @Test
    fun repeatAfterMePicksTheCandidateClosestToTheTargetEvenWhenItIsNotFirst() {
        val target = "I went to school yesterday"
        val candidates = listOf(
            "I want to go to school",
            "White and two school",
            "I went to school yesterday",
            "I went to the school"
        )
        val picked = RecognitionCandidatePicker.pick(candidates, listOf(0.9f, 0.6f, 0.4f, 0.5f), target)
        assertEquals("I went to school yesterday", picked)
    }

    @Test
    fun repeatAfterMeCanPickASecondOrLaterRankedCandidate() {
        val target = "She is my best friend"
        val candidates = listOf(
            "she is my best friends",
            "shy is my best friend",
            "sea is my best friend",
            "She is my best friend",
            "she is my pen friend"
        )
        assertEquals(
            "She is my best friend",
            RecognitionCandidatePicker.pick(candidates, listOf(0.8f, 0.7f, 0.6f, 0.3f, 0.65f), target)
        )
        // Second-ranked candidate wins when the first is a worse match.
        val two = listOf("I like cat", "I like cats very much", "I like cake")
        assertEquals(
            "I like cats very much",
            RecognitionCandidatePicker.pick(two, listOf(0.5f, 0.4f, 0.3f), "I like cats")
        )
    }

    @Test
    fun repeatAfterMeTiesBreakByConfidenceThenOrder() {
        val target = "I like apples"
        val candidates = listOf("I like apples", "I like apples")
        assertEquals(
            "I like apples",
            RecognitionCandidatePicker.pick(candidates, listOf(0.4f, 0.9f), target)
        )
    }

    @Test
    fun normalTalkPicksTheMostConfidentEnglishCandidateNotJustTheFirst() {
        val candidates = listOf(
            "I want to play",
            "I want to play with my friends",
            "I want to plane"
        )
        val picked = RecognitionCandidatePicker.pick(candidates, listOf(0.55f, 0.92f, 0.6f), null)
        assertEquals("I want to play with my friends", picked)
    }

    @Test
    fun koreanOrNoiseCandidateIsSkippedWhenAnEnglishCandidateExists() {
        val candidates = listOf(
            "안녕하세요 저는 은성입니다",
            "I am Eunsung",
            "ㅋㅋㅋㅋ"
        )
        val picked = RecognitionCandidatePicker.pick(candidates, listOf(0.95f, 0.35f, 0.8f), null)
        assertEquals("I am Eunsung", picked)
    }

    @Test
    fun mostlyEnglishCandidateBeatsMixedKoreanNoise() {
        val candidates = listOf("오늘은 날씨가 정말 좋아요 nice", "I like sunny days")
        val picked = RecognitionCandidatePicker.pick(candidates, listOf(0.9f, 0.5f), null)
        assertEquals("I like sunny days", picked)
    }

    @Test
    fun fallsBackToBestConfidenceWhenNoCandidateLooksEnglish() {
        val candidates = listOf("안녕", "감사합니다")
        // No English candidate: keep the engine's most confident result rather than returning nothing.
        assertEquals(
            "감사합니다",
            RecognitionCandidatePicker.pick(candidates, listOf(0.3f, 0.7f), null)
        )
    }

    @Test
    fun missingConfidencesKeepEngineOrderAndEmptyInputReturnsEmpty() {
        val candidates = listOf("Hello", "Hello there")
        assertEquals("Hello", RecognitionCandidatePicker.pick(candidates, null, null))
        assertEquals("Hello", RecognitionCandidatePicker.pick(candidates, emptyList(), null))
        assertEquals("", RecognitionCandidatePicker.pick(emptyList(), emptyList(), null))
        assertEquals("", RecognitionCandidatePicker.pick(listOf("  ", ""), listOf(0.9f, 0.8f), null))
    }

    @Test
    fun englishRatioDetectsEnglishKoreanAndPunctuation() {
        assertEquals(1f, RecognitionCandidatePicker.englishRatio("Hello world"), 0.0001f)
        assertEquals(0f, RecognitionCandidatePicker.englishRatio("안녕하세요"), 0.0001f)
        assertEquals(0f, RecognitionCandidatePicker.englishRatio("!!!"), 0.0001f)
        assertTrue(RecognitionCandidatePicker.isEnglish("I like apples."))
        assertFalse(RecognitionCandidatePicker.isEnglish("안녕하세요"))
    }
}
