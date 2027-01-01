package com.jootaanim.kidsvideoenglish

import android.content.Context
import android.os.Looper
import android.view.View
import android.widget.EditText
import android.widget.RadioButton
import android.widget.Spinner
import androidx.test.core.app.ApplicationProvider
import com.jootaanim.kidsvideoenglish.ai.AiProvider
import com.jootaanim.kidsvideoenglish.ai.GeminiModelPresets
import com.jootaanim.kidsvideoenglish.ai.OpenAiModelPresets
import com.jootaanim.kidsvideoenglish.security.SettingsRepository
import com.jootaanim.kidsvideoenglish.ui.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * v1.1.1: the settings model field is a one-line dropdown (recommended presets + "custom input")
 * for both Gemini and OpenAI, and the chosen model is saved and restored.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-rKR-w411dp-h914dp-xxhdpi")
class ModelPickerTest {

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idle()
    }

    @Before
    fun clearPrefs() {
        val context: Context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    private fun launch(): MainActivity =
        Robolectric.buildActivity(MainActivity::class.java).setup().get()

    private fun openSettings(activity: MainActivity) {
        activity.findViewById<View>(R.id.tabSettings).performClick()
        idle()
    }

    private fun chooseProvider(activity: MainActivity, radioId: Int) {
        val radio = activity.findViewById<RadioButton>(radioId)
        radio.performClick()
        idle()
    }

    private fun spinnerLabels(activity: MainActivity): List<String> {
        val spinner = activity.findViewById<Spinner>(R.id.spModelPicker)
        return (0 until spinner.adapter.count).map { spinner.adapter.getItem(it).toString() }
    }

    @Test
    fun presetCataloguesMatchBrief() {
        assertEquals(listOf("gemini-3.5-flash-lite", "gemini-3.8-flash", "gemini-3.6-flash"), GeminiModelPresets.ALL)
        assertEquals(listOf("gpt-4o-mini", "gpt-4.1-mini", "gpt-4o"), OpenAiModelPresets.ALL)
        assertEquals(0, GeminiModelPresets.indexOf("gemini-3.5-flash-lite"))
        assertEquals(1, GeminiModelPresets.indexOf(" models/gemini-3.8-FLASH "))
        assertEquals(-1, GeminiModelPresets.indexOf("gemini-9.9-pro"))
        assertEquals(0, OpenAiModelPresets.indexOf("gpt-4o-mini"))
        assertEquals(2, OpenAiModelPresets.indexOf("gpt-4o"))
        assertEquals(-1, OpenAiModelPresets.indexOf("gpt-5-custom"))
    }

    @Test
    fun geminiDropdownShowsPresetsAndHidesTextFieldUntilCustomIsChosen() {
        val activity = launch()
        openSettings(activity)
        chooseProvider(activity, R.id.rbGemini)

        val bar = activity.findViewById<View>(R.id.modelSpinnerBar)
        val spinner = activity.findViewById<Spinner>(R.id.spModelPicker)
        val etModel = activity.findViewById<EditText>(R.id.etModel)

        assertEquals(View.VISIBLE, bar.visibility)
        assertEquals(
            listOf("gemini-3.5-flash-lite (추천)", "gemini-3.8-flash", "gemini-3.6-flash", "직접 입력"),
            spinnerLabels(activity)
        )
        // Default Gemini model (gemini-3.5-flash-lite, the recommended entry) is preselected and
        // the text field stays hidden.
        assertEquals(0, spinner.selectedItemPosition)
        assertEquals(View.GONE, etModel.visibility)
        assertEquals("gemini-3.5-flash-lite", etModel.text.toString())

        // Choosing a preset fills the model and keeps the bar single-line (no text field).
        spinner.setSelection(1)
        idle()
        assertEquals(View.GONE, etModel.visibility)
        assertEquals("gemini-3.8-flash", etModel.text.toString())

        // "직접 입력" reveals the text field for a custom model name.
        spinner.setSelection(3)
        idle()
        assertEquals(View.VISIBLE, etModel.visibility)
        assertEquals("gemini-3.8-flash", etModel.text.toString())
    }

    @Test
    fun geminiPresetSelectionIsSavedAndRestored() {
        val activity = launch()
        openSettings(activity)
        chooseProvider(activity, R.id.rbGemini)

        val spinner = activity.findViewById<Spinner>(R.id.spModelPicker)
        spinner.setSelection(1)
        idle()
        activity.findViewById<EditText>(R.id.etApiKey).setText("AQ.test-key")
        activity.findViewById<View>(R.id.btnSaveSettings).performClick()
        idle()

        val repo = SettingsRepository(activity)
        assertEquals("gemini-3.8-flash", repo.load(AiProvider.GEMINI).model)
        assertEquals("AQ.test-key", repo.load(AiProvider.GEMINI).apiKey)

        val reloaded = launch()
        openSettings(reloaded)
        val restoredSpinner = reloaded.findViewById<Spinner>(R.id.spModelPicker)
        assertEquals(View.VISIBLE, reloaded.findViewById<View>(R.id.modelSpinnerBar).visibility)
        assertEquals(1, restoredSpinner.selectedItemPosition)
        assertEquals(View.GONE, reloaded.findViewById<EditText>(R.id.etModel).visibility)
        assertEquals("gemini-3.8-flash", reloaded.findViewById<EditText>(R.id.etModel).text.toString())
    }

    @Test
    fun geminiCustomModelIsSavedAndRestoredAsCustomEntry() {
        val activity = launch()
        openSettings(activity)
        chooseProvider(activity, R.id.rbGemini)

        val spinner = activity.findViewById<Spinner>(R.id.spModelPicker)
        val etModel = activity.findViewById<EditText>(R.id.etModel)
        spinner.setSelection(3)
        idle()
        etModel.setText("gemini-9.9-pro")
        activity.findViewById<EditText>(R.id.etApiKey).setText("AQ.test-key")
        activity.findViewById<View>(R.id.btnSaveSettings).performClick()
        idle()

        val repo = SettingsRepository(activity)
        assertEquals("gemini-9.9-pro", repo.load(AiProvider.GEMINI).model)

        val reloaded = launch()
        openSettings(reloaded)
        assertEquals(3, reloaded.findViewById<Spinner>(R.id.spModelPicker).selectedItemPosition)
        assertEquals(View.VISIBLE, reloaded.findViewById<EditText>(R.id.etModel).visibility)
        assertEquals("gemini-9.9-pro", reloaded.findViewById<EditText>(R.id.etModel).text.toString())
    }

    @Test
    fun storedCustomModelRestoresCustomEntryOnOpen() {
        val context: Context = ApplicationProvider.getApplicationContext()
        SettingsRepository(context).save(AiProvider.GEMINI, "gemini-9.9-pro", "AQ.test-key")

        val activity = launch()
        openSettings(activity)
        assertEquals(3, activity.findViewById<Spinner>(R.id.spModelPicker).selectedItemPosition)
        assertEquals(View.VISIBLE, activity.findViewById<EditText>(R.id.etModel).visibility)
        assertEquals("gemini-9.9-pro", activity.findViewById<EditText>(R.id.etModel).text.toString())
    }

    @Test
    fun openAiDropdownShowsPresetsAndSavesAndRestoresSelection() {
        val activity = launch()
        openSettings(activity)
        chooseProvider(activity, R.id.rbOpenai)

        val spinner = activity.findViewById<Spinner>(R.id.spModelPicker)
        val etModel = activity.findViewById<EditText>(R.id.etModel)

        assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.modelSpinnerBar).visibility)
        assertEquals(
            listOf("gpt-4o-mini (추천)", "gpt-4.1-mini", "gpt-4o", "직접 입력"),
            spinnerLabels(activity)
        )
        assertEquals(0, spinner.selectedItemPosition)
        assertEquals(View.GONE, etModel.visibility)
        assertEquals("gpt-4o-mini", etModel.text.toString())

        spinner.setSelection(1)
        idle()
        assertEquals(View.GONE, etModel.visibility)
        assertEquals("gpt-4.1-mini", etModel.text.toString())
        activity.findViewById<EditText>(R.id.etApiKey).setText("sk-test-key")
        activity.findViewById<View>(R.id.btnSaveSettings).performClick()
        idle()

        val repo = SettingsRepository(activity)
        assertEquals("gpt-4.1-mini", repo.load(AiProvider.OPENAI).model)
        assertTrue(repo.load(AiProvider.OPENAI).apiKey.startsWith("sk-"))

        val reloaded = launch()
        openSettings(reloaded)
        assertEquals(1, reloaded.findViewById<Spinner>(R.id.spModelPicker).selectedItemPosition)
        assertEquals(View.GONE, reloaded.findViewById<EditText>(R.id.etModel).visibility)
    }

    @Test
    fun openAiCustomModelShowsFieldAndIsSavedAndRestored() {
        val activity = launch()
        openSettings(activity)
        chooseProvider(activity, R.id.rbOpenai)

        val spinner = activity.findViewById<Spinner>(R.id.spModelPicker)
        val etModel = activity.findViewById<EditText>(R.id.etModel)
        spinner.setSelection(3)
        idle()
        assertEquals(View.VISIBLE, etModel.visibility)
        etModel.setText("gpt-5-custom")
        activity.findViewById<EditText>(R.id.etApiKey).setText("sk-test-key")
        activity.findViewById<View>(R.id.btnSaveSettings).performClick()
        idle()

        assertEquals("gpt-5-custom", SettingsRepository(activity).load(AiProvider.OPENAI).model)

        val reloaded = launch()
        openSettings(reloaded)
        assertEquals(3, reloaded.findViewById<Spinner>(R.id.spModelPicker).selectedItemPosition)
        assertEquals(View.VISIBLE, reloaded.findViewById<EditText>(R.id.etModel).visibility)
        assertEquals("gpt-5-custom", reloaded.findViewById<EditText>(R.id.etModel).text.toString())
    }
}
