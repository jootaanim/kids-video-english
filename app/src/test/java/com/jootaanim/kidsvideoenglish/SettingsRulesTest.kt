package com.jootaanim.kidsvideoenglish

import android.content.Context
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.google.android.material.card.MaterialCardView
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
 * 2027-01-02 최신 가이드 반영 확인:
 * - 규칙 14(강화): 설정 탭 제일 상단 첫 카드에 '앱 공유하기' · '개발자의 다른 앱 보기'
 * - 규칙 15: 우측 상단 i / 문의 버튼 0건
 * - 규칙 16: 제목만 봐도 아는 설정 항목의 불필요한 회색 설명 문구 제거
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-rKR-w411dp-h914dp-xxhdpi")
class SettingsRulesTest {

    @Before
    fun clearPrefs() {
        val context: Context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences(AppPrefs.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private fun preOrder(root: View): List<View> {
        val out = ArrayList<View>()
        fun walk(v: View) {
            out.add(v)
            if (v is ViewGroup) for (i in 0 until v.childCount) walk(v.getChildAt(i))
        }
        walk(root)
        return out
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
    fun rule14_shareAndOtherAppsSitInTheFirstCardAtTheTopOfSettings() {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        activity.findViewById<View>(R.id.tabSettings).performClick()
        idle()
        val order = preOrder(activity.findViewById(R.id.screenSettings))

        val cards = order.filterIsInstance<MaterialCardView>()
        assertTrue("settings has cards", cards.isNotEmpty())
        assertEquals("first card is the share card", R.id.cardShare, cards.first().id)

        val shareIdx = order.indexOfFirst { it.id == R.id.rowShareApp }
        val devIdx = order.indexOfFirst { it.id == R.id.rowDeveloperApps }
        val nameIdx = order.indexOfFirst { it.id == R.id.etChildName }
        assertTrue("share row exists", shareIdx >= 0)
        assertTrue("developer apps row exists", devIdx >= 0)
        assertTrue("share row is at the very top (above the child info card)", shareIdx < nameIdx)
        assertTrue("developer apps row is right below share", devIdx < nameIdx)
        activity.finish()
    }

    @Test
    fun rule15_headersHaveNoInfoOrContactButtons() {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        val homeTexts = preOrder(activity.findViewById(R.id.screenHome)).filterIsInstance<TextView>()
            .filter { it.visibility == View.VISIBLE }.map { it.text.toString() }
        assertFalse("no ⓘ in home", homeTexts.any { it.contains("ⓘ") })
        assertFalse("no 문의하기 in the home header", homeTexts.take(6).any { it.contains("문의") })

        activity.findViewById<View>(R.id.tabSettings).performClick()
        idle()
        val settingsOrder = preOrder(activity.findViewById(R.id.screenSettings))
        val settingsTexts = settingsOrder.filterIsInstance<TextView>().filter { it.visibility == View.VISIBLE }.map { it.text.toString() }
        assertFalse("no ⓘ in settings", settingsTexts.any { it.contains("ⓘ") })
        // The top settings header row only holds the title (no trailing buttons).
        val headerRow = activity.findViewById<View>(R.id.tvSettingsTitle).parent as ViewGroup
        assertEquals(1, headerRow.childCount)
        activity.finish()
    }

    @Test
    fun rule16_selfExplanatorySettingsRowsHaveNoGrayDescription() {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        activity.findViewById<View>(R.id.tabSettings).performClick()
        idle()
        val texts = preOrder(activity.findViewById(R.id.screenSettings)).filterIsInstance<TextView>()
            .filter { it.visibility == View.VISIBLE }.map { it.text.toString() }
        assertTrue(texts.contains("앱 공유하기"))
        assertTrue(texts.contains("개발자의 다른 앱 보기"))
        assertFalse("no description under 앱 공유하기", texts.any { it.contains("친구에게 키즈영어친구") })
        assertFalse("no description under 개발자의 다른 앱 보기", texts.any { it.contains("개발자가 만든 다른 앱을 둘러보세요") })

        // The layout file itself no longer carries those two description views.
        val xml = File(projectRoot(), "app/src/main/res/layout/screen_settings.xml").readText()
        assertFalse(xml.contains("tvShareAppDesc"))
        assertFalse(xml.contains("tvDeveloperAppsDesc"))
        activity.finish()
    }
}
