package com.jootaanim.kidsvideoenglish

import android.content.Context
import android.os.Looper
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.google.android.material.button.MaterialButton
import com.google.android.material.switchmaterial.SwitchMaterial
import com.jootaanim.kidsvideoenglish.data.AppPrefs
import com.jootaanim.kidsvideoenglish.security.SettingsRepository
import com.jootaanim.kidsvideoenglish.ui.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
 * v1.1.1: Korean translations are hidden during calls by default (English immersion) and only
 * shown when the parent turns the setting on. Review notes keep their Korean meanings.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-rKR-w411dp-h914dp-xxhdpi")
class KoreanTranslationVisibilityTest {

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

    @Test
    fun defaultIsOffAndPersistsWhenChanged() {
        val context: Context = ApplicationProvider.getApplicationContext()
        assertFalse("Korean translation must be off by default", AppPrefs(context).showKoreanTranslation)
        AppPrefs(context).showKoreanTranslation = true
        assertTrue(AppPrefs(context).showKoreanTranslation)
        AppPrefs(context).showKoreanTranslation = false
        assertFalse(AppPrefs(context).showKoreanTranslation)
    }

    @Test
    fun settingsSwitchIsOffByDefaultAndTogglesThePref() {
        val activity = launch()
        activity.findViewById<View>(R.id.tabSettings).performClick()
        idle()
        val switch = activity.findViewById<SwitchMaterial>(R.id.switchKoreanTranslation)
        assertFalse(switch.isChecked)

        switch.performClick()
        idle()
        assertTrue(switch.isChecked)
        assertTrue(AppPrefs(activity).showKoreanTranslation)

        switch.performClick()
        idle()
        assertFalse(switch.isChecked)
        assertFalse(AppPrefs(activity).showKoreanTranslation)
    }

    @Test
    fun koreanLinesAndTipAreGoneDuringCallByDefault() {
        val activity = launch()
        activity.findViewById<View>(R.id.btnStart).performClick()
        idle()

        // v1.2.1: each tutor line is its own bubble; the newest one carries the ids.
        assertTrue(
            "Tutor speaks English",
            activity.findViewById<TextView>(R.id.tvTutorLine).text.toString().isNotBlank()
        )
        assertEquals(View.GONE, activity.findViewById<TextView>(R.id.tvTutorLineKo).visibility)

        // A corrected sentence hides the Korean tip as well; only English is shown.
        activity.findViewById<EditText>(R.id.etInput).setText("I go to school yesterday")
        activity.findViewById<MaterialButton>(R.id.btnSend).performClick()
        settle()
        assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.cardCorrection).visibility)
        assertEquals(View.GONE, activity.findViewById<TextView>(R.id.tvTip).visibility)
        assertEquals(View.GONE, activity.findViewById<TextView>(R.id.tvTutorLineKo).visibility)
    }

    @Test
    fun enablingTheSettingShowsKoreanLinesAndTipDuringCall() {
        AppPrefs(ApplicationProvider.getApplicationContext()).showKoreanTranslation = true
        val activity = launch()
        activity.findViewById<View>(R.id.btnStart).performClick()
        idle()

        assertEquals(View.VISIBLE, activity.findViewById<TextView>(R.id.tvTutorLineKo).visibility)
        assertTrue(activity.findViewById<TextView>(R.id.tvTutorLineKo).text.toString().isNotBlank())

        activity.findViewById<EditText>(R.id.etInput).setText("I go to school yesterday")
        activity.findViewById<MaterialButton>(R.id.btnSend).performClick()
        settle()
        assertEquals(View.VISIBLE, activity.findViewById<TextView>(R.id.tvTip).visibility)
        assertEquals(View.VISIBLE, activity.findViewById<TextView>(R.id.tvTutorLineKo).visibility)
    }
}
