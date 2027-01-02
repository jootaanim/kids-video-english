package com.jootaanim.kidsvideoenglish

import android.content.Context
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.test.core.app.ApplicationProvider
import com.jootaanim.kidsvideoenglish.engine.SmartConversationEngine
import com.jootaanim.kidsvideoenglish.engine.TutorId
import com.jootaanim.kidsvideoenglish.security.SettingsRepository
import com.jootaanim.kidsvideoenglish.speech.TutorVoiceGender
import com.jootaanim.kidsvideoenglish.speech.VoiceMatch
import com.jootaanim.kidsvideoenglish.speech.VoiceOption
import com.jootaanim.kidsvideoenglish.speech.VoiceSelector
import com.jootaanim.kidsvideoenglish.ui.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * v1.1.1: eight 3D friends (2 teachers + 2 kids + 4 animals) are selectable on the home row, saved,
 * restored, and each maps to the right male/female TTS voice and character pitch.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-rKR-w411dp-h914dp-xxhdpi")
class TutorRosterTest {

    @Before
    fun clearPrefs() {
        val context: Context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private fun launch(): MainActivity =
        Robolectric.buildActivity(MainActivity::class.java).setup().get()

    @Test
    fun rosterHasAllEightFriendsWithBriefGenderAndPitch() {
        assertEquals(
            listOf("emma", "leo", "mia", "max", "coco", "bori", "ruby", "momo"),
            TutorId.entries.map { it.key }
        )
        assertEquals(
            listOf("Emma", "Leo", "Mia", "Max", "Coco", "Bori", "Ruby", "Momo"),
            TutorId.entries.map { it.displayName }
        )
        // v1.1.2: Female: Emma, Mia and all four animals (Coco, Bori, Ruby, Momo). Male: Leo, Max.
        val expectedMale = mapOf(
            TutorId.EMMA to false, TutorId.LEO to true, TutorId.MIA to false, TutorId.MAX to true,
            TutorId.COCO to false, TutorId.BORI to false, TutorId.RUBY to false, TutorId.MOMO to false
        )
        for ((tutor, male) in expectedMale) {
            assertEquals("$tutor gender", male, tutor.isMaleVoice)
        }
        assertEquals(1.05f, TutorId.EMMA.pitch, 0.0001f)
        assertEquals(0.96f, TutorId.LEO.pitch, 0.0001f)
        assertEquals(1.12f, TutorId.MIA.pitch, 0.0001f)
        assertEquals(1.10f, TutorId.MAX.pitch, 0.0001f)
        assertEquals(1.38f, TutorId.COCO.pitch, 0.0001f)
        assertEquals(1.24f, TutorId.BORI.pitch, 0.0001f)
        assertEquals(1.46f, TutorId.RUBY.pitch, 0.0001f)
        assertEquals(1.34f, TutorId.MOMO.pitch, 0.0001f)
        assertEquals(1.04f, TutorId.COCO.speechRate, 0.0001f)
        assertEquals(0.98f, TutorId.BORI.speechRate, 0.0001f)
        assertEquals(1.05f, TutorId.RUBY.speechRate, 0.0001f)
        assertEquals(1.02f, TutorId.MOMO.speechRate, 0.0001f)
        for (tutor in TutorId.entries) {
            assertEquals(tutor, TutorId.fromKey(tutor.key))
            assertEquals(tutor.displayName, SmartConversationEngine().tutorName(tutor))
        }
        assertEquals(TutorId.EMMA, TutorId.fromKey("unknown"))
    }

    @Test
    fun animalFriendsShareTheCuteKidFemaleVoiceAndAreDistinctFromThePeople() {
        val animals = listOf(TutorId.COCO, TutorId.BORI, TutorId.RUBY, TutorId.MOMO)
        val people = listOf(TutorId.EMMA, TutorId.LEO, TutorId.MIA, TutorId.MAX)
        for (animal in animals) {
            assertTrue("$animal should be an animal friend", animal.isAnimalFriend)
            assertFalse("$animal animal voice must be the female (kid) voice", animal.isMaleVoice)
            assertTrue("$animal pitch ${animal.pitch} should be in the cute kid range", animal.pitch in 1.24f..1.46f)
            // Higher than every adult/child person voice (brightest person is Mia at 1.12).
            for (person in people) {
                assertTrue("$animal pitch ${animal.pitch} should be above ${person.name} ${person.pitch}", animal.pitch > person.pitch)
            }
        }
        for (person in people) {
            assertFalse("$person is not an animal friend", person.isAnimalFriend)
        }
        // All four animal friends are distinguishable by pitch.
        assertEquals(4, animals.map { it.pitch }.distinct().size)
        // Ruby is the highest and bounciest; Bori is the softest/lowest of the animals.
        assertEquals(TutorId.RUBY, animals.maxByOrNull { it.pitch })
        assertEquals(TutorId.BORI, animals.minByOrNull { it.pitch })
        assertEquals(animals.maxOf { it.speechRate }, TutorId.RUBY.speechRate, 0.0001f)
        assertEquals(animals.minOf { it.speechRate }, TutorId.BORI.speechRate, 0.0001f)
    }

    @Test
    fun eachTutorIsSavedAndRestored() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val repo = SettingsRepository(context)
        for (tutor in TutorId.entries) {
            repo.saveSelectedTutor(tutor)
            assertEquals(tutor, SettingsRepository(context).selectedTutor())
        }
    }

    @Test
    fun eachTutorMapsToTheRightVoiceAndCharacterPitch() {
        val voices = listOf(
            VoiceOption("en-us-x-sfg-local", "en", "US"),
            VoiceOption("en-us-x-tpd-local", "en", "US")
        )
        for (tutor in TutorId.entries) {
            val gender = if (tutor.isMaleVoice) TutorVoiceGender.MALE else TutorVoiceGender.FEMALE
            val selection = VoiceSelector.select(voices, gender, tutor.pitch, tutor.speechRate)
            assertEquals(VoiceMatch.GENDER_KEYWORD, selection.match)
            assertEquals("$tutor pitch should be its own character pitch", tutor.pitch, selection.pitch, 0.0001f)
            assertEquals(tutor.speechRate, selection.rate, 0.0001f)
            if (tutor.isMaleVoice) {
                assertEquals("$tutor must use the male voice", "en-us-x-tpd-local", selection.voiceName)
                assertTrue(selection.isMaleVoice)
            } else {
                assertEquals("$tutor must use the female voice", "en-us-x-sfg-local", selection.voiceName)
                assertFalse(selection.isMaleVoice)
            }
        }
        // Fallback still protects a male-sounding voice even with a bright character pitch (Max).
        val single = listOf(VoiceOption("en-us-x-sfg-local", "en", "US"))
        val maxFallback = VoiceSelector.select(single, TutorVoiceGender.MALE, TutorId.MAX.pitch, TutorId.MAX.speechRate)
        assertEquals(VoiceMatch.SINGLE_VOICE_FALLBACK, maxFallback.match)
        assertEquals(0.68f, maxFallback.pitch, 0.0001f)
    }

    @Test
    fun homeShowsEightCardsAndSelectingEachUpdatesCallAvatarAndPrefs() {
        val activity = launch()
        // v1.2.1: the 8 friends live in the one-screen popup (2 columns × 4 rows).
        val grid = activity.tutorGridForTest()
        assertNotNull("friend grid", grid)
        assertEquals("4 grid rows of 2 friends", 4, grid!!.childCount)
        for (tutor in TutorId.entries) {
            assertNotNull("Missing card for $tutor", activity.tutorCardForTest(tutor))
        }

        val callAvatar = activity.findViewById<ImageView>(R.id.ivTutor)
        for (tutor in TutorId.entries) {
            val card = activity.tutorCardForTest(tutor)!!
            card.performClick()
            idle()
            assertEquals(tutor, SettingsRepository(activity).selectedTutor())
            assertEquals(tutor.displayName, callAvatar.contentDescription.toString())
            assertNotNull("Card for $tutor should show an image", firstImageView(card)?.drawable)
            // Only the selected card has the thicker primary border.
            for (other in TutorId.entries) {
                val otherCard = activity.tutorCardForTest(other) as com.google.android.material.card.MaterialCardView
                val expectedStroke = if (other == tutor) 2 else 1
                val expectedPx = (expectedStroke * activity.resources.displayMetrics.density).toInt()
                assertEquals(
                    "stroke for $other when $tutor selected",
                    expectedPx,
                    otherCard.strokeWidth
                )
            }
        }
    }

    @Test
    fun selectedTutorIsRestoredOnNextLaunchAndShownOnCall() {
        SettingsRepository(ApplicationProvider.getApplicationContext()).saveSelectedTutor(TutorId.RUBY)
        val activity = launch()
        idle()
        assertEquals(TutorId.RUBY.displayName, activity.findViewById<ImageView>(R.id.ivTutor).contentDescription.toString())

        // Starting a call uses the restored character's name and avatar.
        activity.findViewById<View>(R.id.btnStart).performClick()
        idle()
        assertEquals(TutorId.RUBY.displayName, activity.findViewById<ImageView>(R.id.ivTutor).contentDescription.toString())
    }

    private fun firstImageView(view: View): ImageView? {
        if (view is ImageView) return view
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                firstImageView(view.getChildAt(i))?.let { return it }
            }
        }
        return null
    }
}
