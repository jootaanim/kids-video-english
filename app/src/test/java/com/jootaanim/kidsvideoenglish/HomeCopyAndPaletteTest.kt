package com.jootaanim.kidsvideoenglish

import android.content.Context
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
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
import java.io.File

/**
 * v1.2.1 home wording and palette:
 * - the engine status has a "대화 엔진" heading right above it,
 * - no wording on Home or in Settings reads like "there is a paid version you have to buy",
 * - the latest review note is gone from Home,
 * - the lime / deep orange accents are gone from every resource.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-rKR-w411dp-h914dp-xxhdpi")
class HomeCopyAndPaletteTest {

    @Before
    fun clearPrefs() {
        val context: Context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences(AppPrefs.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private fun launch(): MainActivity =
        Robolectric.buildActivity(MainActivity::class.java).setup().get()

    private fun textsOf(root: View): List<String> {
        val out = mutableListOf<String>()
        fun walk(v: View) {
            if (v is TextView && v.visibility != View.GONE) out += v.text?.toString().orEmpty()
            if (v is ViewGroup) for (i in 0 until v.childCount) walk(v.getChildAt(i))
        }
        walk(root)
        return out.filter { it.isNotBlank() }
    }

    private fun projectRoot(): File {
        val prop = System.getProperty("project.root")
        if (!prop.isNullOrBlank()) {
            val f = File(prop)
            if (f.isDirectory) return f
        }
        return File(System.getProperty("user.dir") ?: ".")
    }

    @Test
    fun engineStatusHasAConversationEngineHeadingAndNoFreeModeWording() {
        val activity = launch()
        val home = activity.findViewById<View>(R.id.screenHome)
        assertEquals("대화 엔진", activity.findViewById<TextView>(R.id.tvEngineSection).text.toString())
        assertEquals(
            "지금은 기본 대화 모드로 대화해요",
            activity.findViewById<TextView>(R.id.tvEngineStatus).text.toString()
        )
        val homeTexts = textsOf(home)
        assertFalse(
            "Home must not say 무료/free: $homeTexts",
            homeTexts.any { it.contains("무료") || it.contains("free", ignoreCase = true) }
        )
        assertFalse(
            "Home must not mention a paid upgrade: $homeTexts",
            homeTexts.any { it.contains("유료") || it.contains("결제") }
        )
    }

    @Test
    fun settingsDoesNotCallTheBuiltInEngineAFreeMode() {
        val activity = launch()
        activity.findViewById<View>(R.id.tabSettings).performClick()
        idle()
        val settingsTexts = textsOf(activity.findViewById(R.id.screenSettings))
        assertTrue("settings lists the basic talk mode: $settingsTexts", settingsTexts.any { it == "기본 대화 모드" })
        assertFalse(
            "Settings must not call the built-in engine a 무료 모드: $settingsTexts",
            settingsTexts.any { it.contains("무료 모드") || it.contains("무료모드") }
        )
    }

    @Test
    fun homeHasNoLatestReviewNoteSection() {
        val activity = launch()
        val homeTexts = textsOf(activity.findViewById(R.id.screenHome))
        assertFalse(
            "The latest review note card must be gone from Home: $homeTexts",
            homeTexts.any { it.contains("최근 복습") || it.contains("복습 노트") }
        )
        // The review tab itself still works and keeps its own title.
        activity.findViewById<View>(R.id.tabReview).performClick()
        idle()
        assertEquals(
            "복습 노트",
            activity.findViewById<TextView>(R.id.tvReviewTitle).text.toString()
        )
    }

    @Test
    fun limeAndDeepOrangeAccentsAreGoneFromThePalette() {
        val res = File(projectRoot(), "app/src/main/res")
        val forbidden = listOf("#C4FA0B", "#FF5A16", "#F7A928", "#F09A1A")
        val files = res.walkTopDown()
            .filter { it.isFile && (it.extension == "xml") }
            .filter { it.path.contains("colors") || it.path.contains("layout") || it.path.contains("drawable") }
            .toList()
        assertTrue("expected to scan resource files", files.size > 20)
        val hits = mutableListOf<String>()
        for (file in files) {
            val text = file.readText()
            for (color in forbidden) {
                if (text.contains(color, ignoreCase = true)) {
                    hits += "${file.name} contains $color"
                }
            }
        }
        assertEquals("Old accent colours are still in use: $hits", 0, hits.size)
    }
}
