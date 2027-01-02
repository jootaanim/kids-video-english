package com.jootaanim.kidsvideoenglish

import android.content.Context
import android.os.Looper
import android.view.View
import android.widget.Spinner
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.jootaanim.kidsvideoenglish.data.AppPrefs
import com.jootaanim.kidsvideoenglish.engine.AgeGroup
import com.jootaanim.kidsvideoenglish.engine.EnglishLevel
import com.jootaanim.kidsvideoenglish.security.SettingsRepository
import com.jootaanim.kidsvideoenglish.ui.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * v1.2.3: the Age / Level dropdown boxes must never cut their value — even on a small 360dp phone
 * and for the longest labels of every locale (Intermediate, Vietnamese age labels, French/German
 * labels …).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "ko-rKR-w360dp-h800dp-xxhdpi")
class ProfileDropdownLayoutFitTest {

    @Before
    fun clearPrefs() {
        val context: Context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences(AppPrefs.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    private fun assertNoCutLabels() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        activity.findViewById<View>(R.id.tabSettings).performClick()
        shadowOf(Looper.getMainLooper()).idle()
        // Lay out at the real 360dp phone width (1080px at xxhdpi).
        val root = activity.findViewById<View>(R.id.root)
        root.measure(
            View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(2400, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, 1080, 2400)
        shadowOf(Looper.getMainLooper()).idle()

        val age = activity.findViewById<Spinner>(R.id.spAgePicker)
        val level = activity.findViewById<Spinner>(R.id.spLevelPicker)
        val levelBox = activity.findViewById<View>(R.id.levelDropdownBox)
        val ageBox = activity.findViewById<View>(R.id.ageDropdownBox)

        // The level box is the wider one and still leaves room for the arrow (>= 24dp).
        val density = activity.resources.displayMetrics.density
        assertTrue("level box wider than age box", levelBox.width > ageBox.width)
        assertTrue("level box has room for Intermediate", levelBox.width >= (96 * density))

        fun checkSpinner(spinner: Spinner, name: String) {
            val selected = spinner.getChildAt(0) as? TextView
            assertNotNull("$name selected view exists", selected)
            val text = selected!!.text.toString()
            assertEquals(spinner.selectedItem.toString(), text)
            val layout = selected.layout
            assertNotNull("$name has a text layout", layout)
            assertEquals("$name value is one line: $text", 1, layout.lineCount)
            assertEquals("$name value is not ellipsized: $text", 0, layout.getEllipsisCount(0))
        }

        // Walk every choice so the longest level (Intermediate) is covered as well.
        for (pos in 0 until level.adapter.count) {
            level.setSelection(pos)
            shadowOf(Looper.getMainLooper()).idle()
            root.measure(
                View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(2400, View.MeasureSpec.EXACTLY)
            )
            root.layout(0, 0, 1080, 2400)
            shadowOf(Looper.getMainLooper()).idle()
            assertNotNull(level.selectedItem)
            checkSpinner(level, "level($pos)")
            assertEquals(EnglishLevel.entries[pos], SettingsRepository(activity).selectedLevel())
        }
        for (pos in 0 until age.adapter.count) {
            age.setSelection(pos)
            shadowOf(Looper.getMainLooper()).idle()
            root.measure(
                View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(2400, View.MeasureSpec.EXACTLY)
            )
            root.layout(0, 0, 1080, 2400)
            shadowOf(Looper.getMainLooper()).idle()
            checkSpinner(age, "age($pos)")
            assertEquals(AgeGroup.entries[pos], SettingsRepository(activity).selectedAgeGroup())
        }
        controller.pause().stop().destroy()
    }

    @Test
    fun koreanOnSmallPhone() = assertNoCutLabels()

    @Test
    @Config(sdk = [35], qualifiers = "en-rUS-w360dp-h800dp-xxhdpi")
    fun englishOnSmallPhone() = assertNoCutLabels()

    @Test
    @Config(sdk = [35], qualifiers = "de-rDE-w360dp-h800dp-xxhdpi")
    fun germanOnSmallPhone() = assertNoCutLabels()

    @Test
    @Config(sdk = [35], qualifiers = "fr-rFR-w360dp-h800dp-xxhdpi")
    fun frenchOnSmallPhone() = assertNoCutLabels()

    @Test
    @Config(sdk = [35], qualifiers = "vi-rVN-w360dp-h800dp-xxhdpi")
    fun vietnameseOnSmallPhone() = assertNoCutLabels()
}
