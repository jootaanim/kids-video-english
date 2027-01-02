package com.jootaanim.kidsvideoenglish

import android.content.Context
import android.os.Looper
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.switchmaterial.SwitchMaterial
import com.jootaanim.kidsvideoenglish.data.AppPrefs
import com.jootaanim.kidsvideoenglish.engine.TutorId
import com.jootaanim.kidsvideoenglish.security.SettingsRepository
import com.jootaanim.kidsvideoenglish.ui.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.concurrent.TimeUnit

/**
 * v1.1.2:
 * - Talking speed setting (0.8x..1.2x, stored 0.70f..1.30f) persists and multiplies every TTS rate.
 * - "Show English text during calls" is ON by default; when OFF ordinary tutor lines are hidden
 *   behind the listen hint, while correction cards and correction guidance always show English.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-rKR-w411dp-h914dp-xxhdpi")
class SpeechSpeedAndEnglishTextTest {

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private fun settle() = shadowOf(Looper.getMainLooper()).idleFor(1500, TimeUnit.MILLISECONDS)

    @Before
    fun clearPrefs() {
        val context: Context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences(AppPrefs.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    private fun launch(): MainActivity =
        Robolectric.buildActivity(MainActivity::class.java).setup().get()

    private fun startCall(activity: MainActivity) {
        activity.findViewById<View>(R.id.btnStart).performClick()
        idle()
    }

    // ---------------------------------------------------------------------
    // Talking speed
    // ---------------------------------------------------------------------

    @Test
    fun speechSpeedDefaultsToNormalPersistsAndClamps() {
        val context: Context = ApplicationProvider.getApplicationContext()
        assertEquals("default talking speed must be 1.0x", 1.0f, AppPrefs(context).speechSpeedMultiplier, 0.0001f)

        AppPrefs(context).speechSpeedMultiplier = 1.2f
        assertEquals(1.2f, AppPrefs(context).speechSpeedMultiplier, 0.0001f)
        AppPrefs(context).speechSpeedMultiplier = 0.8f
        assertEquals(0.8f, AppPrefs(context).speechSpeedMultiplier, 0.0001f)

        // Values outside 0.70f..1.30f are clamped on save...
        AppPrefs(context).speechSpeedMultiplier = 5f
        assertEquals(1.30f, AppPrefs(context).speechSpeedMultiplier, 0.0001f)
        AppPrefs(context).speechSpeedMultiplier = 0.1f
        assertEquals(0.70f, AppPrefs(context).speechSpeedMultiplier, 0.0001f)

        // ...and also when an out-of-range value is read back from storage.
        context.getSharedPreferences(AppPrefs.PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putFloat(AppPrefs.KEY_SPEECH_SPEED, 9f).commit()
        assertEquals(1.30f, AppPrefs(context).speechSpeedMultiplier, 0.0001f)
    }

    @Test
    fun effectiveRateMultipliesTutorRateBySpeedAndClampsToSafeRange() {
        // Character rate × talking speed.
        assertEquals(1.05f, AppPrefs.effectiveSpeechRate(TutorId.RUBY.speechRate, 1.0f), 0.0001f)
        assertEquals(TutorId.RUBY.speechRate * 0.8f, AppPrefs.effectiveSpeechRate(TutorId.RUBY.speechRate, 0.8f), 0.0001f)
        assertEquals(TutorId.RUBY.speechRate * 1.2f, AppPrefs.effectiveSpeechRate(TutorId.RUBY.speechRate, 1.2f), 0.0001f)
        assertEquals(TutorId.COCO.speechRate * 1.2f, AppPrefs.effectiveSpeechRate(TutorId.COCO.speechRate, 1.2f), 0.0001f)
        assertEquals(TutorId.BORI.speechRate * 0.8f, AppPrefs.effectiveSpeechRate(TutorId.BORI.speechRate, 0.8f), 0.0001f)

        // Out-of-range speeds are clamped before multiplying, and the result stays in 0.5f..1.8f.
        assertEquals(1.8f, AppPrefs.effectiveSpeechRate(2.0f, 1.2f), 0.0001f)
        assertEquals(0.5f, AppPrefs.effectiveSpeechRate(0.3f, 0.8f), 0.0001f)
        // A multiplier above the stored range is clamped to 1.30f before multiplying.
        assertEquals(TutorId.RUBY.speechRate * 1.3f, AppPrefs.effectiveSpeechRate(TutorId.RUBY.speechRate, 3f), 0.0001f)
    }

    @Test
    fun mainActivityEffectiveRateAppliesTalkingSpeedAndSlowReplay() {
        val activity = launch()
        AppPrefs(activity).speechSpeedMultiplier = 1.2f
        assertEquals(
            TutorId.RUBY.speechRate * 1.2f,
            activity.effectiveRateFor(TutorId.RUBY),
            0.0001f
        )
        // "Play again" slow replay (0.90x) still gets the chosen speed multiplied in.
        assertEquals(
            TutorId.RUBY.speechRate * 0.90f * 1.2f,
            activity.effectiveRateFor(TutorId.RUBY, 0.90f),
            0.0001f
        )
        assertEquals(
            TutorId.EMMA.speechRate * 0.90f * 1.2f,
            activity.effectiveRateFor(TutorId.EMMA, 0.90f),
            0.0001f
        )
        AppPrefs(activity).speechSpeedMultiplier = 1.0f
        assertEquals(TutorId.COCO.speechRate, activity.effectiveRateFor(TutorId.COCO), 0.0001f)
    }

    @Test
    fun settingsSpeedChipsSelectFiveStepsAndPersist() {
        val activity = launch()
        activity.findViewById<View>(R.id.tabSettings).performClick()
        idle()
        val group = activity.findViewById<ChipGroup>(R.id.chipGroupSpeechSpeed)
        assertEquals("five speed chips", 5, group.childCount)
        val chips = (0 until group.childCount).map { group.getChildAt(it) as Chip }
        assertEquals(listOf("0.8x", "0.9x", "1.0x", "1.1x", "1.2x"), chips.map { it.text.toString() })
        assertEquals("1.0x", chips.first { it.isChecked }.text.toString())

        chips.first { it.text == "1.2x" }.performClick()
        idle()
        assertEquals(1.2f, AppPrefs(activity).speechSpeedMultiplier, 0.0001f)
        assertTrue(chips.first { it.text == "1.2x" }.isChecked)
        assertFalse(chips.first { it.text == "1.0x" }.isChecked)
        assertTrue(activity.findViewById<TextView>(R.id.tvSpeechSpeedValue).text.toString().contains("1.2x"))

        chips.first { it.text == "0.8x" }.performClick()
        idle()
        assertEquals(0.8f, AppPrefs(activity).speechSpeedMultiplier, 0.0001f)
        assertTrue(activity.findViewById<TextView>(R.id.tvSpeechSpeedValue).text.toString().contains("0.8x"))
        assertTrue(activity.findViewById<TextView>(R.id.tvSpeechSpeedValue).text.toString().contains("천천히"))
    }

    @Test
    fun previewButtonIsPresentAndClickable() {
        val activity = launch()
        activity.findViewById<View>(R.id.tabSettings).performClick()
        idle()
        val preview = activity.findViewById<MaterialButton>(R.id.btnSpeechSpeedPreview)
        assertEquals(View.VISIBLE, preview.visibility)
        assertEquals("미리 듣기", preview.text.toString())
        // Tapping preview must not crash even when no TTS engine is installed in Robolectric.
        preview.performClick()
        idle()
    }

    // ---------------------------------------------------------------------
    // Show English text during calls
    // ---------------------------------------------------------------------

    @Test
    fun showEnglishTextDefaultsToOnPersistsAndSwitchTogglesIt() {
        val context: Context = ApplicationProvider.getApplicationContext()
        assertTrue("English text must be shown by default", AppPrefs(context).showEnglishText)
        AppPrefs(context).showEnglishText = false
        assertFalse(AppPrefs(context).showEnglishText)

        val activity = launch()
        activity.findViewById<View>(R.id.tabSettings).performClick()
        idle()
        val switch = activity.findViewById<SwitchMaterial>(R.id.switchEnglishText)
        assertFalse(switch.isChecked)

        switch.performClick()
        idle()
        assertTrue(switch.isChecked)
        assertTrue(AppPrefs(activity).showEnglishText)

        switch.performClick()
        idle()
        assertFalse(switch.isChecked)
        assertFalse(AppPrefs(activity).showEnglishText)
    }

    @Test
    fun englishTextIsOnByDefaultDuringCall() {
        val activity = launch()
        startCall(activity)
        val tutorLine = activity.findViewById<TextView>(R.id.tvTutorLine)
        val hint = activity.getString(R.string.call_listen_only_hint)
        assertEquals(View.VISIBLE, tutorLine.visibility)
        assertTrue("Tutor opening line should be English", tutorLine.text.toString().isNotBlank())
        assertNotEquals(hint, tutorLine.text.toString())
    }

    @Test
    fun offHidesGeneralTutorTextButAlwaysShowsCorrectionEnglish() {
        AppPrefs(ApplicationProvider.getApplicationContext()).showEnglishText = false
        val activity = launch()
        startCall(activity)
        // v1.2.1: the newest tutor bubble is looked up fresh after each turn.
        val hint = activity.getString(R.string.call_listen_only_hint)

        // Ordinary opening line is hidden behind the listen hint.
        assertEquals(hint, activity.findViewById<TextView>(R.id.tvTutorLine).text.toString())
        assertTrue("Hidden line should still be stored for replay", activity.lastTutorEnglishForTest.isNotBlank())

        // Correction turn: the correction card and the tutor guidance must show English.
        activity.findViewById<EditText>(R.id.etInput).setText("I go to school yesterday")
        activity.findViewById<MaterialButton>(R.id.btnSend).performClick()
        settle()

        assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.cardCorrection).visibility)
        val corrected = activity.findViewById<TextView>(R.id.tvCorrected)
        val original = activity.findViewById<TextView>(R.id.tvOriginal)
        assertEquals(View.VISIBLE, corrected.visibility)
        assertTrue("Corrected English must be visible: ${corrected.text}", corrected.text.toString().contains("went"))
        assertTrue("Original English must be visible", original.text.toString().contains("go"))

        // The tutor bubble carries the Repeat After Me correction guide in English, not the hint.
        val bubble = activity.findViewById<TextView>(R.id.tvTutorLine).text.toString()
        assertNotEquals(hint, bubble)
        assertTrue("Correction guidance must stay English: $bubble", bubble.contains("Almost") || bubble.contains("went"))
        assertTrue("Correction line must be forced on", activity.lastTutorLineForceEnglishForTest)
    }

    @Test
    fun offHidesTutorTextAgainAfterCorrectionPracticeEnds() {
        AppPrefs(ApplicationProvider.getApplicationContext()).showEnglishText = false
        val activity = launch()
        startCall(activity)
        val hint = activity.getString(R.string.call_listen_only_hint)

        activity.findViewById<EditText>(R.id.etInput).setText("I go to school yesterday")
        activity.findViewById<MaterialButton>(R.id.btnSend).performClick()
        settle()
        assertTrue(activity.lastTutorLineForceEnglishForTest)

        // Skip the repeat practice and send a plain sentence: ordinary tutor text is hidden again.
        activity.findViewById<View>(R.id.btnSkipRepeat).performClick()
        idle()
        activity.findViewById<EditText>(R.id.etInput).setText("I like apples")
        activity.findViewById<MaterialButton>(R.id.btnSend).performClick()
        settle()
        assertEquals(hint, activity.findViewById<TextView>(R.id.tvTutorLine).text.toString())
        assertFalse(activity.lastTutorLineForceEnglishForTest)
    }
}
