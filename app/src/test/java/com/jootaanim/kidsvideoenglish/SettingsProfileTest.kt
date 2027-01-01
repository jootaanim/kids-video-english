package com.jootaanim.kidsvideoenglish

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.jootaanim.kidsvideoenglish.ai.AiProvider
import com.jootaanim.kidsvideoenglish.engine.AgeGroup
import com.jootaanim.kidsvideoenglish.engine.EnglishLevel
import com.jootaanim.kidsvideoenglish.engine.TopicId
import com.jootaanim.kidsvideoenglish.engine.TutorId
import com.jootaanim.kidsvideoenglish.security.SettingsRepository
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** v1.1.0: age/level/topic choices are saved and restored from SharedPreferences, with safe defaults. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SettingsProfileTest {

    @Test
    fun defaultsMatchBrief() {
        val repo = SettingsRepository(ApplicationProvider.getApplicationContext())
        assertEquals(AgeGroup.AGE_10_11, repo.selectedAgeGroup())
        assertEquals(EnglishLevel.BEGINNER, repo.selectedLevel())
        assertEquals(TopicId.SELF_INTRO, repo.selectedTopic())
        assertEquals(TutorId.EMMA, repo.selectedTutor())
    }

    @Test
    fun ageLevelAndNewTopicAreSaved() {
        val repo = SettingsRepository(ApplicationProvider.getApplicationContext())
        repo.saveSelectedAgeGroup(AgeGroup.AGE_6_7)
        repo.saveSelectedLevel(EnglishLevel.INTERMEDIATE)
        repo.saveSelectedTopic(TopicId.SPACE_SCIENCE)
        repo.saveSelectedTutor(TutorId.LEO)

        val reloaded = SettingsRepository(ApplicationProvider.getApplicationContext())
        assertEquals(AgeGroup.AGE_6_7, reloaded.selectedAgeGroup())
        assertEquals(EnglishLevel.INTERMEDIATE, reloaded.selectedLevel())
        assertEquals(TopicId.SPACE_SCIENCE, reloaded.selectedTopic())
        assertEquals(TutorId.LEO, reloaded.selectedTutor())

        reloaded.saveSelectedAgeGroup(AgeGroup.AGE_12_13)
        reloaded.saveSelectedLevel(EnglishLevel.STARTER)
        assertEquals(AgeGroup.AGE_12_13, repo.selectedAgeGroup())
        assertEquals(EnglishLevel.STARTER, repo.selectedLevel())
    }

    @Test
    fun unknownStoredValuesFallBackToDefaults() {
        val context: Context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString("selected_age_group", "bogus")
            .putString("selected_english_level", "bogus")
            .putString("selected_topic", "removed_topic")
            .putString("selected_tutor", "nobody")
            .apply()
        val repo = SettingsRepository(context)
        assertEquals(AgeGroup.AGE_10_11, repo.selectedAgeGroup())
        assertEquals(EnglishLevel.BEGINNER, repo.selectedLevel())
        assertEquals(TopicId.FREE_TALK, repo.selectedTopic())
        assertEquals(TutorId.EMMA, repo.selectedTutor())
    }

    @Test
    fun deprecatedGeminiFlashIsMigratedToCurrentModel() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val repo = SettingsRepository(context)
        repo.save(AiProvider.GEMINI, "gemini-2.0-flash", "AIza-test-1234")
        assertEquals("gemini-3.5-flash-lite", repo.load().model)
        assertEquals("gemini-3.5-flash-lite", repo.load(AiProvider.GEMINI).model)

        // Even a legacy value already sitting in prefs is upgraded on load.
        context.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString("model_gemini", "gemini-2.0-flash")
            .apply()
        assertEquals("gemini-3.5-flash-lite", repo.load(AiProvider.GEMINI).model)
    }

    @Test
    fun currentGeminiModelIsKeptWhenChosenByUser() {
        val repo = SettingsRepository(ApplicationProvider.getApplicationContext())
        repo.save(AiProvider.GEMINI, "gemini-3.5-flash-lite", "AQ.test-key")
        assertEquals("gemini-3.5-flash-lite", repo.load(AiProvider.GEMINI).model)
        assertEquals("AQ.test-key", repo.load(AiProvider.GEMINI).apiKey)
    }
}
