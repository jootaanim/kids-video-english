package com.jootaanim.kidsvideoenglish

import com.jootaanim.kidsvideoenglish.engine.TutorId
import com.jootaanim.kidsvideoenglish.speech.TutorVoiceGender
import com.jootaanim.kidsvideoenglish.speech.VoiceMatch
import com.jootaanim.kidsvideoenglish.speech.VoiceOption
import com.jootaanim.kidsvideoenglish.speech.VoiceSelector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.1.1: Leo (male tutor) must get an actual male English TTS voice instead of the engine's
 * default female voice, with a guaranteed distinct voice/pitch fallback when no gender hint exists.
 */
class VoiceSelectorTest {

    private fun voice(
        name: String,
        language: String = "en",
        country: String = "US",
        features: Set<String> = emptySet(),
        network: Boolean = false
    ) = VoiceOption(name, language, country, features, network)

    private fun selectLeo(voices: List<VoiceOption>) = VoiceSelector.select(voices, TutorVoiceGender.MALE)
    private fun selectEmma(voices: List<VoiceOption>) = VoiceSelector.select(voices, TutorVoiceGender.FEMALE)

    @Test
    fun googleMaleCodesAreChosenForLeo() {
        val maleCodes = listOf(
            "en-us-x-tpd-local", "en-us-x-iom-local", "en-us-x-iog-local",
            "en-gb-x-gbd-local", "en-gb-x-rjs-local", "en-au-x-aub-local", "en-au-x-aud-local"
        )
        for (code in maleCodes) {
            val country = if (code.startsWith("en-gb")) "GB" else if (code.startsWith("en-au")) "AU" else "US"
            val voices = listOf(
                voice("en-us-x-sfg-local", country = "US"),
                voice(code, country = country)
            )
            val picked = selectLeo(voices)
            assertEquals("Leo should pick $code", code, picked.voiceName)
            assertEquals(VoiceMatch.GENDER_KEYWORD, picked.match)
            assertTrue(picked.isMaleVoice)
            assertEquals(0.96f, picked.pitch, 0.0001f)
            assertEquals(0.90f, picked.rate, 0.0001f)
            assertNotEquals("Leo must not pick the female sfg voice", "en-us-x-sfg-local", picked.voiceName)
        }
    }

    @Test
    fun googleFemaleCodesAreChosenForEmma() {
        val femaleCodes = listOf(
            "en-us-x-sfg-local", "en-us-x-tpf-local", "en-us-x-tpc-local",
            "en-us-x-iob-local", "en-us-x-iol-local",
            "en-gb-x-gba-local", "en-gb-x-gbc-local", "en-gb-x-fis-local"
        )
        for (code in femaleCodes) {
            val country = if (code.startsWith("en-gb")) "GB" else "US"
            val voices = listOf(
                voice("en-us-x-tpd-local", country = "US"),
                voice(code, country = country)
            )
            val picked = selectEmma(voices)
            assertEquals("Emma should pick $code", code, picked.voiceName)
            assertEquals(1.05f, picked.pitch, 0.0001f)
            assertEquals(0.98f, picked.rate, 0.0001f)
            assertFalse(picked.isMaleVoice)
        }
    }

    @Test
    fun genderFeaturesWinOverNames() {
        val voices = listOf(
            voice("voice-a", features = setOf("gender=female")),
            voice("voice-b", features = setOf("gender=male"))
        )
        assertEquals("voice-b", selectLeo(voices).voiceName)
        assertTrue(selectLeo(voices).isMaleVoice)
        assertEquals("voice-a", selectEmma(voices).voiceName)
    }

    @Test
    fun maleAndFemaleWordsInNamesAreDetected() {
        val voices = listOf(
            voice("en-us-female-1"),
            voice("en-us-man-2")
        )
        assertEquals("en-us-man-2", selectLeo(voices).voiceName)
        assertEquals("en-us-female-1", selectEmma(voices).voiceName)
        // "female" must not be treated as male.
        val onlyFemaleWord = listOf(voice("en-us-female-1"), voice("en-us-female-2"))
        assertFalse(selectLeo(onlyFemaleWord).isMaleVoice)
        assertEquals(VoiceMatch.DISTINCT_FALLBACK, selectLeo(onlyFemaleWord).match)
    }

    @Test
    fun samsungCodesAreDetected() {
        val voices = listOf(
            voice("en-US-SMTf00"),
            voice("en-US-SMTm00")
        )
        assertEquals("en-US-SMTm00", selectLeo(voices).voiceName)
        assertEquals("en-US-SMTf00", selectEmma(voices).voiceName)
    }

    @Test
    fun singleEnglishVoiceFallsBackToLowPitchAndSlowerRate() {
        val only = listOf(voice("en-us-x-sfg-local"))
        val leo = selectLeo(only)
        assertEquals("en-us-x-sfg-local", leo.voiceName)
        assertEquals(VoiceMatch.SINGLE_VOICE_FALLBACK, leo.match)
        assertEquals(0.68f, leo.pitch, 0.0001f)
        assertEquals(0.90f, leo.rate, 0.0001f)
        assertFalse(leo.isMaleVoice)

        val emma = selectEmma(only)
        assertEquals("en-us-x-sfg-local", emma.voiceName)
        assertEquals(1.05f, emma.pitch, 0.0001f)
    }

    @Test
    fun whenNoKeywordMatchesLeoGetsADifferentVoiceFromEmmaWithLowerPitch() {
        val voices = listOf(
            voice("voice-one"),
            voice("voice-two")
        )
        val emma = selectEmma(voices)
        val leo = selectLeo(voices)
        assertEquals("voice-one", emma.voiceName)
        assertEquals("voice-two", leo.voiceName)
        assertEquals(VoiceMatch.DISTINCT_FALLBACK, leo.match)
        assertEquals(0.70f, leo.pitch, 0.0001f)
        assertEquals(0.90f, leo.rate, 0.0001f)
        assertNotEquals(emma.voiceName, leo.voiceName)
        assertTrue(emma.pitch > leo.pitch)
    }

    @Test
    fun ambiguousVoicesStillGiveLeoSomethingDifferentFromEmma() {
        val voices = listOf(
            voice("en-us-x-sfg-local"),
            voice("en-us-x-tpf-local")
        )
        val emma = selectEmma(voices)
        val leo = selectLeo(voices)
        assertEquals("en-us-x-sfg-local", emma.voiceName)
        assertEquals("en-us-x-tpf-local", leo.voiceName)
        assertNotEquals(emma.voiceName, leo.voiceName)
        assertEquals(0.70f, leo.pitch, 0.0001f)
    }

    @Test
    fun usEnglishIsPreferredThenGbThenOtherEnglish() {
        val voices = listOf(
            voice("en-au-x-aub-local", country = "AU"),
            voice("en-gb-x-rjs-local", country = "GB"),
            voice("en-us-x-tpd-local", country = "US"),
            voice("ko-kr-x-aaa-local", language = "ko", country = "KR")
        )
        assertEquals("en-us-x-tpd-local", selectLeo(voices).voiceName)

        val withoutUs = listOf(
            voice("en-au-x-aub-local", country = "AU"),
            voice("en-gb-x-rjs-local", country = "GB")
        )
        assertEquals("en-gb-x-rjs-local", selectLeo(withoutUs).voiceName)

        val onlyAu = listOf(
            voice("ko-kr-x-aaa-local", language = "ko", country = "KR"),
            voice("en-au-x-aub-local", country = "AU")
        )
        assertEquals("en-au-x-aub-local", selectLeo(onlyAu).voiceName)
    }

    @Test
    fun offlineVoicesArePreferredAndNetworkVoiceIsOnlyUsedWhenNoOfflineEnglishVoiceExists() {
        val networkMaleWithLocalFemale = listOf(
            voice("en-us-x-tpd-network", network = true),
            voice("en-us-x-sfg-local", network = false)
        )
        // No offline male voice, so Leo stays on the offline pool and relies on the low-pitch fallback
        // rather than switching to a network voice.
        val leo = selectLeo(networkMaleWithLocalFemale)
        assertEquals("en-us-x-sfg-local", leo.voiceName)
        assertEquals(VoiceMatch.SINGLE_VOICE_FALLBACK, leo.match)
        assertEquals(0.68f, leo.pitch, 0.0001f)

        val withOfflineMale = listOf(
            voice("en-us-x-iom-network", network = true),
            voice("en-us-x-tpd-local", network = false)
        )
        assertEquals("en-us-x-tpd-local", selectLeo(withOfflineMale).voiceName)
    }

    @Test
    fun networkVoiceIsUsedWhenItIsTheOnlyEnglishVoice() {
        val voices = listOf(
            voice("en-us-x-iom-network", network = true),
            voice("ko-kr-x-aaa-local", language = "ko", country = "KR")
        )
        val leo = selectLeo(voices)
        assertEquals("en-us-x-iom-network", leo.voiceName)
        assertTrue(leo.isMaleVoice)
    }

    @Test
    fun noEnglishVoicesFallsBackToEngineDefault() {
        val voices = listOf(voice("ko-kr-x-aaa", language = "ko", country = "KR"))
        val leo = selectLeo(voices)
        assertEquals(null, leo.voiceName)
        assertEquals(VoiceMatch.NO_VOICES, leo.match)
        assertEquals(0.68f, leo.pitch, 0.0001f)

        val emma = selectEmma(voices)
        assertEquals(null, emma.voiceName)
        assertEquals(VoiceMatch.NO_VOICES, emma.match)
        assertEquals(1.05f, emma.pitch, 0.0001f)

        val empty = selectLeo(emptyList())
        assertEquals(VoiceMatch.NO_VOICES, empty.match)
        assertNotNull(empty)
    }

    @Test
    fun animalFriendsSelectTheBrightFemaleVoiceWithTheirCuteKidPitchAndRate() {
        val voices = listOf(
            voice("en-us-x-sfg-local"),
            voice("en-us-x-tpd-local")
        )
        val animals = listOf(TutorId.COCO, TutorId.BORI, TutorId.RUBY, TutorId.MOMO)
        for (animal in animals) {
            assertFalse("$animal must now use the female voice", animal.isMaleVoice)
            val picked = VoiceSelector.select(voices, TutorVoiceGender.FEMALE, animal.pitch, animal.speechRate)
            assertEquals("$animal should get the female voice", "en-us-x-sfg-local", picked.voiceName)
            assertEquals(VoiceMatch.GENDER_KEYWORD, picked.match)
            assertFalse(picked.isMaleVoice)
            assertEquals("$animal preferred pitch", animal.pitch, picked.pitch, 0.0001f)
            assertEquals("$animal preferred rate", animal.speechRate, picked.rate, 0.0001f)
            assertTrue("$animal pitch should be a cute kid pitch", picked.pitch >= 1.24f)
            assertFalse("$animal pitch should stay natural, not chipmunk", picked.pitch > 1.50f)
        }
        // Even with no English voice at all, the animal's preferred pitch/rate are honoured.
        val none = VoiceSelector.select(emptyList(), TutorVoiceGender.FEMALE, TutorId.RUBY.pitch, TutorId.RUBY.speechRate)
        assertEquals(VoiceMatch.NO_VOICES, none.match)
        assertEquals(TutorId.RUBY.pitch, none.pitch, 0.0001f)
        assertEquals(TutorId.RUBY.speechRate, none.rate, 0.0001f)
    }

    @Test
    fun duplicateVoiceNamesAreNotSelectedTwice() {
        val voices = listOf(
            voice("voice-one"),
            voice("voice-one"),
            voice("voice-two")
        )
        val emma = selectEmma(voices)
        val leo = selectLeo(voices)
        assertEquals("voice-one", emma.voiceName)
        assertEquals("voice-two", leo.voiceName)
    }
}
