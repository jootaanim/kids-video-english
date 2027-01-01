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
import com.jootaanim.kidsvideoenglish.engine.SmartConversationEngine
import com.jootaanim.kidsvideoenglish.engine.TopicId
import com.jootaanim.kidsvideoenglish.engine.TopicSituations
import com.jootaanim.kidsvideoenglish.engine.TopicTranslator
import com.jootaanim.kidsvideoenglish.engine.TutorId
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.2.0: Korean custom topics are translated into natural kid-friendly English ("눈썰매" →
 * "sledding") and raw Hangul never appears inside the tutor's English line or TTS text.
 */
class TopicTranslatorTest {

    private fun hasHangul(text: String) = text.any { it in '\uAC00'..'\uD7A3' }

    @Test
    fun dictionaryCovers120PlusKidTopics() {
        assertTrue(
            "Expected 120+ Korean→English entries, got ${TopicTranslator.dictionarySize}",
            TopicTranslator.dictionarySize >= 120
        )
    }

    @Test
    fun coreKoreanTopicsTranslateToEnglish() {
        val expected = mapOf(
            "눈썰매" to "sledding",
            "썰매" to "sledding",
            "눈썰매 타기" to "sledding",
            "스키장" to "a ski resort",
            "피자" to "pizza",
            "떡볶이" to "tteokbokki",
            "치킨" to "fried chicken",
            "라면" to "ramen",
            "축구" to "soccer",
            "야구" to "baseball",
            "농구" to "basketball",
            "수영" to "swimming",
            "태권도" to "taekwondo",
            "공룡" to "dinosaurs",
            "강아지" to "puppies",
            "고양이" to "cats",
            "토끼" to "rabbits",
            "학교" to "school",
            "친구" to "friends",
            "여행" to "travel",
            "제주도" to "Jeju Island",
            "놀이공원" to "the amusement park",
            "캠핑" to "camping",
            "바다" to "the beach",
            "우주" to "space",
            "로봇" to "robots",
            "게임" to "video games",
            "그림" to "drawing",
            "음악" to "music",
            "책" to "books",
            "생일" to "birthday",
            "크리스마스" to "Christmas",
            "포켓몬" to "Pokémon",
            "마인크래프트" to "Minecraft"
        )
        for ((ko, en) in expected) {
            val translation = TopicTranslator.translate(ko)
            assertEquals("$ko should translate to $en", en, translation.english)
            assertTrue("$ko should be an offline dictionary match", translation.matched)
            assertTrue(translation.hangulInput)
            assertFalse("translation must not contain Hangul: ${translation.english}", hasHangul(translation.english))
        }
    }

    @Test
    fun koreanPhrasesWithParticlesOrExtraWordsStillTranslate() {
        assertEquals("sledding", TopicTranslator.toEnglish("눈썰매를 타고 싶어"))
        assertEquals("sledding", TopicTranslator.toEnglish("  눈 썰매  "))
        assertEquals("pizza & tteokbokki", TopicTranslator.toEnglish("피자·떡볶이"))
        assertEquals("jump rope & taekwondo", TopicTranslator.toEnglish("줄넘기·태권도"))
        assertEquals("a trip to Jeju Island", TopicTranslator.toEnglish("제주도 여행"))
        assertEquals("magic school", TopicTranslator.toEnglish("마법 학교"))
    }

    @Test
    fun englishInputPassesThroughUntouched() {
        val t1 = TopicTranslator.translate("Pokémon")
        assertEquals("Pokémon", t1.english)
        assertTrue(t1.matched)
        assertFalse(t1.hangulInput)

        val t2 = TopicTranslator.translate("  dinosaurs  ")
        assertEquals("dinosaurs", t2.english)
        assertEquals("Dinosaurs", t2.display)

        val t3 = TopicTranslator.translate("Let's talk about space")
        assertEquals("Let's talk about space", t3.english)
        assertNull("English input needs no preview badge", TopicTranslator.badgeText("Pokémon"))
    }

    @Test
    fun unknownKoreanFallsBackToFriendlyEnglishNeverHangul() {
        val raw = "블루베리스무디" // not in the offline dictionary
        val t = TopicTranslator.translate(raw)
        assertFalse("unknown Korean is not a dictionary match", t.matched)
        assertEquals(TopicTranslator.FALLBACK_ENGLISH, t.english)
        assertEquals("something fun", t.english)
        assertFalse("fallback must never contain Hangul", hasHangul(t.english))

        // Direct engine call with an unknown Korean topic never reads Hangul in the English line.
        val opening = SmartConversationEngine().opening(
            TutorId.LEO, TopicId.FREE_TALK, customTopic = raw
        )
        assertTrue("fallback is used in the opening: ${opening.en}", opening.en.contains("something fun"))
        assertFalse("English opening leaked Hangul: ${opening.en}", opening.en.contains(raw))
    }

    @Test
    fun previewBadgeShowsConvertedEnglishForKoreanInput() {
        assertEquals("→ sledding", TopicTranslator.badgeText("눈썰매"))
        assertEquals("→ dinosaurs", TopicTranslator.badgeText("공룡"))
        assertEquals("→ something fun", TopicTranslator.badgeText("블루베리스무디"))
        assertNull(TopicTranslator.badgeText(""))
        assertNull(TopicTranslator.badgeText("dinosaurs"))
    }

    @Test
    fun eyeSledOpeningIsEnglishOnly() {
        val opening = SmartConversationEngine().opening(
            TutorId.LEO, TopicId.FREE_TALK, customTopic = "눈썰매", childName = "은성"
        )
        assertTrue(opening.en.contains("Hi, 은성! I'm Leo."))
        assertTrue(opening.en.contains("Today let's talk about sledding!"))
        assertFalse("Raw Hangul topic must never be spoken: ${opening.en}", opening.en.contains("눈썰매"))
        // The Korean line (hidden by default) still explains the topic in Korean.
        assertTrue(opening.ko.contains("눈썰매"))
    }

    @Test
    fun ensureEnglishOnlyReplacesOrRemovesHangulAndKeepsChildName() {
        assertEquals(
            "Let's talk about sledding!",
            TopicTranslator.ensureEnglishOnly("Let's talk about 눈썰매!")
        )
        assertEquals(
            "Hi, 은성! Let's talk about sledding!",
            TopicTranslator.ensureEnglishOnly("Hi, 은성! Let's talk about 눈썰매!", listOf("은성"))
        )
        val stripped = TopicTranslator.ensureEnglishOnly("What is your favorite 블루베리 snack?", listOf("은성"))
        assertFalse("random Hangul is dropped: $stripped", hasHangul(stripped))
        assertTrue(stripped.startsWith("What is your favorite"))
        assertEquals("", TopicTranslator.ensureEnglishOnly("블루베리스무디"))
    }

    @Test
    fun everySituationTranslatesConsistentlyWithItsTopicPhrase() {
        assertEquals(8, TopicSituations.categories.size)
        assertTrue("Each category has 4 detail situations", TopicSituations.allSituations.size == 32)
        for (situation in TopicSituations.allSituations) {
            val t = TopicTranslator.translate(situation.labelKo)
            assertEquals(
                "Situation ${situation.id} label \"${situation.labelKo}\" should translate to its English phrase",
                situation.english,
                t.english
            )
            assertTrue("Situation ${situation.id} must have an offline match", t.matched)
            assertFalse(hasHangul(situation.english))
            val opening = SmartConversationEngine().opening(
                TutorId.LEO, TopicId.FREE_TALK, customTopic = situation.english, customTopicKo = situation.labelKo
            )
            assertFalse("Opening must be English only for ${situation.id}: ${opening.en}", hasHangul(opening.en))
        }
    }

    // ---------------------------------------------------------------------
    // AI mode: Korean topics are translated in the prompt and AI replies are sanitised
    // ---------------------------------------------------------------------

    private class CapturingAi(var reply: String = "Great! What do you like about it?") : ConversationAi {
        override val provider: AiProvider = AiProvider.GEMINI
        override val model: String = "gemini-3.5-flash-lite"
        var lastSystemPrompt = ""
        var lastChildText = ""

        override suspend fun testConnection(): ConnectionTestResult = ConnectionTestResult(true, model)
        override suspend fun nextTurn(systemPrompt: String, history: List<ChatTurn>, childText: String): AiTurnResult {
            lastSystemPrompt = systemPrompt
            lastChildText = childText
            return AiTurnResult(
                reply = reply,
                koreanMeaning = "좋아! 어떤 걸 좋아해?",
                needsCorrection = false,
                original = childText,
                corrected = childText,
                tipKo = "",
                correctedMeaningKo = "뜻"
            )
        }

        override suspend fun summarize(systemPrompt: String, sentences: List<ReviewSentence>): AiSummaryResult =
            AiSummaryResult(overview = "요약", sentences = sentences)
    }

    @Test
    fun aiPromptTellsModelToTranslateKoreanTopicAndSpeakEnglishOnly() = runTest {
        val ai = CapturingAi()
        val ctx = CallContext(
            tutorId = TutorId.LEO,
            topicId = TopicId.FREE_TALK,
            topicTitle = "Sledding",
            customTopic = "sledding",
            customTopicRaw = "눈썰매",
            customTopicKo = "눈썰매",
            childName = "은성"
        )
        val orchestrator = ConversationOrchestrator(ai = ai)
        val opening = orchestrator.opening(ctx)
        assertTrue(opening.en.contains("Today let's talk about sledding!"))
        assertFalse(opening.en.contains("눈썰매"))

        val prompt = orchestrator.tutorSystemPrompt(ctx)
        assertTrue(prompt.contains("Today's topic is \"sledding\""))
        assertTrue("Korean raw topic is handed to the AI for translation", prompt.contains("눈썰매"))
        assertTrue(prompt.contains("translate it into simple, natural kid-friendly English"))
        assertTrue(prompt.contains("Speak and write ONLY English"))
        assertTrue(prompt.contains("never \"Let's talk about 눈썰매\""))

        orchestrator.respond("I like snow.", ctx, emptyList(), 0)
        assertTrue(ai.lastSystemPrompt.contains("Speak and write ONLY English"))
    }

    @Test
    fun aiReplyContainingHangulTopicIsSanitisedBeforeDisplay() = runTest {
        val ai = CapturingAi(reply = "Let's talk about 눈썰매! Do you like it?")
        val ctx = CallContext(
            tutorId = TutorId.LEO,
            topicId = TopicId.FREE_TALK,
            topicTitle = "Sledding",
            customTopic = "sledding",
            customTopicRaw = "눈썰매",
            childName = "은성"
        )
        val outcome = ConversationOrchestrator(ai = ai).respond("I like snow.", ctx, emptyList(), 0)
        assertEquals("Let's talk about sledding! Do you like it?", outcome.tutorReply)
        assertFalse(outcome.tutorReply.contains("눈썰매"))
    }

    @Test
    fun aiReplyThatIsAllHangulFallsBackToOfflineEnglishTurn() = runTest {
        val ai = CapturingAi(reply = "블루베리스무디")
        val ctx = CallContext(
            tutorId = TutorId.LEO,
            topicId = TopicId.FREE_TALK,
            topicTitle = "Sledding",
            customTopic = "sledding",
            customTopicRaw = "눈썰매",
            childName = "은성"
        )
        val outcome = ConversationOrchestrator(ai = ai).respond("I like snow.", ctx, emptyList(), 0)
        assertFalse("Sanitised reply must be English only: ${outcome.tutorReply}", hasHangul(outcome.tutorReply))
        assertTrue(outcome.tutorReply.isNotBlank())
        assertEquals("builtin", outcome.engine)
        assertTrue(outcome.fallbackNotice)
    }

    @Test
    fun koreanCustomContextProducesEnglishOpeningThroughOrchestrator() {
        val ctx = CallContext(
            tutorId = TutorId.MIA,
            topicId = TopicId.FREE_TALK,
            topicTitle = "Sledding",
            customTopic = "눈썰매",
            childName = "은성"
        )
        val opening = ConversationOrchestrator().opening(ctx)
        assertNotNull(opening.en)
        assertTrue(opening.en.contains("Today let's talk about sledding!"))
        assertFalse(opening.en.contains("눈썰매"))
    }
}
