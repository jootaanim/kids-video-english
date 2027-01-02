package com.jootaanim.kidsvideoenglish

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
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
import org.robolectric.shadows.ShadowDialog
import java.util.Locale

/**
 * v1.1.3 — 헤더 단순화(문의 버튼 제거) + 설정의 '앱 공유하기' · '개발자의 다른 앱 보기' ·
 * '문의하기 · 앱 정보'(운영자·이메일·링크·버전).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-rKR-w411dp-h914dp-xxhdpi")
class SettingsShareAboutTest {

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    @Before
    fun clearPrefs() {
        val context: Context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences(AppPrefs.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    private fun launch(): MainActivity =
        Robolectric.buildActivity(MainActivity::class.java).setup().get()

    private fun openSettings(activity: MainActivity) {
        activity.findViewById<View>(R.id.tabSettings).performClick()
        idle()
    }

    private fun texts(root: View): List<String> {
        val out = ArrayList<String>()
        fun walk(v: View) {
            if (v is TextView && !v.text.isNullOrEmpty()) out.add(v.text.toString())
            if (v is ViewGroup) for (i in 0 until v.childCount) walk(v.getChildAt(i))
        }
        walk(root)
        return out
    }

    private fun anyClickable(root: View): Boolean {
        if (root.isClickable) return true
        if (root is ViewGroup) {
            for (i in 0 until root.childCount) {
                if (anyClickable(root.getChildAt(i))) return true
            }
        }
        return false
    }

    private fun headerContainsContact(header: View): Boolean {
        val all = texts(header)
        val contact = "문의하기 · 앱 정보"
        return all.any { it.contains(contact) || it.contains("ⓘ") } || anyClickable(header)
    }

    @Test
    fun headersHaveOnlyTitles_onHomeReviewAndSettings() {
        val activity = launch()

        // Home header row: navy title on the left + small kid name pill on the right (v1.2.0),
        // still no contact icon/button.
        val homeRow = activity.findViewById<View>(R.id.tvAppTitle).parent as ViewGroup
        assertEquals(2, homeRow.childCount)
        assertEquals("키즈영어친구", (homeRow.getChildAt(0) as TextView).text.toString())
        assertEquals(R.id.tvKidPill, homeRow.getChildAt(1).id)
        assertFalse("home header must not have a contact button", headerContainsContact(homeRow))
        assertFalse("kid pill must stay non-clickable", homeRow.getChildAt(1).isClickable)

        // Review list header row
        activity.findViewById<View>(R.id.tabReview).performClick()
        idle()
        val reviewRow = activity.findViewById<View>(R.id.tvReviewTitle).parent as ViewGroup
        assertEquals(1, reviewRow.childCount)
        assertFalse("review header must not have a contact button", headerContainsContact(reviewRow))

        // Settings header row
        openSettings(activity)
        val settingsRow = activity.findViewById<View>(R.id.tvSettingsTitle).parent as ViewGroup
        assertEquals(1, settingsRow.childCount)
        assertFalse("settings header must not have a contact button", headerContainsContact(settingsRow))
        activity.finish()
    }

    @Test
    fun settings_showsShareDeveloperAppsAndContactAboutSections() {
        val activity = launch()
        openSettings(activity)
        assertNotNull("share card", activity.findViewById<View>(R.id.cardShare))
        assertNotNull(activity.findViewById<View>(R.id.rowShareApp))
        assertNotNull(activity.findViewById<View>(R.id.rowDeveloperApps))
        assertNotNull("about card", activity.findViewById<View>(R.id.cardAbout))
        assertNotNull(activity.findViewById<View>(R.id.rowContact))
        assertNotNull(activity.findViewById<View>(R.id.rowPrivacy))
        assertNotNull(activity.findViewById<View>(R.id.rowVersion))

        val all = texts(activity.window.decorView)
        assertTrue(all.contains("앱 공유하기"))
        assertTrue(all.contains("개발자의 다른 앱 보기"))
        // v1.2.2 (rule 16): self-explanatory rows carry no gray description under the title.
        assertFalse("rule 16: no description under 앱 공유하기", all.contains("친구에게 키즈영어친구를 알려 주세요"))
        assertFalse("rule 16: no description under 개발자의 다른 앱 보기", all.contains("개발자가 만든 다른 앱을 둘러보세요"))
        assertTrue(all.contains("문의하기 · 앱 정보"))
        assertTrue(all.contains("개인정보처리방침"))
        assertTrue(all.contains("버전"))

        assertEquals("psdus", activity.findViewById<TextView>(R.id.tvContactValue).text.toString())
        val version = activity.findViewById<TextView>(R.id.tvVersion).text.toString()
        assertTrue("version starts with v: $version", version.matches(Regex("v\\d+\\.\\d+\\.\\d+")))
        assertEquals("v1.2.3", version)
        activity.finish()
    }

    @Test
    fun shareAppRow_opensSystemShareSheet_withNameIntroAndPlayLink() {
        val activity = launch()
        openSettings(activity)
        activity.findViewById<View>(R.id.rowShareApp).performClick()
        idle()
        val chooser = shadowOf(activity).nextStartedActivity
        assertNotNull("공유 시트가 열린다", chooser)
        assertEquals(Intent.ACTION_CHOOSER, chooser.action)
        @Suppress("DEPRECATION")
        val send = chooser.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
        assertNotNull("ACTION_SEND 인텐트", send)
        assertEquals(Intent.ACTION_SEND, send!!.action)
        assertEquals("text/plain", send.type)
        assertEquals("키즈영어친구", send.getStringExtra(Intent.EXTRA_SUBJECT))
        val text = send.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
        assertTrue("앱 이름 포함: $text", text.contains("키즈영어친구"))
        assertTrue("짧은 소개 포함: $text", text.contains("영어"))
        assertTrue("Play 스토어 링크 포함: $text", text.contains("https://play.google.com/store/apps/details?id=com.jootaanim.kidsvideoenglish"))
        assertTrue("줄바꿈 포함", text.contains("\n"))
        activity.finish()
    }

    @Test
    fun developerAppsAndPrivacyRows_openWithActionView() {
        val activity = launch()
        openSettings(activity)

        activity.findViewById<View>(R.id.rowDeveloperApps).performClick()
        idle()
        val devIntent = shadowOf(activity).nextStartedActivity
        assertNotNull(devIntent)
        assertEquals(Intent.ACTION_VIEW, devIntent.action)
        assertEquals("https://jootaanim.github.io/", devIntent.data.toString())

        activity.findViewById<View>(R.id.rowPrivacy).performClick()
        idle()
        val privacyIntent = shadowOf(activity).nextStartedActivity
        assertNotNull(privacyIntent)
        assertEquals(Intent.ACTION_VIEW, privacyIntent.action)
        assertEquals(
            "https://jootaanim.github.io/kids-video-english/privacy-policy.html",
            privacyIntent.data.toString()
        )
        activity.finish()
    }

    @Test
    fun contactRow_opensDialogWithOperatorEmailLinksAndActions() {
        val activity = launch()
        openSettings(activity)
        activity.findViewById<View>(R.id.rowContact).performClick()
        idle()
        val dialog = ShadowDialog.getLatestDialog()
        assertNotNull("문의 다이얼로그가 열린다", dialog)
        assertTrue(dialog.isShowing)

        val operator = dialog.findViewById<TextView>(R.id.tvDialogOperator).text.toString()
        assertTrue(operator.contains("운영자") && operator.contains("psdus"))
        val email = dialog.findViewById<TextView>(R.id.tvDialogEmail).text.toString()
        assertTrue(email.contains("psdus0331@gmail.com"))
        assertEquals("문의 페이지", dialog.findViewById<TextView>(R.id.tvContactPageTitle).text.toString())
        assertEquals("개인정보처리방침", dialog.findViewById<TextView>(R.id.tvContactPrivacyTitle).text.toString())

        // 메일 보내기 → mailto
        dialog.findViewById<View>(R.id.btnDialogMail).performClick()
        idle()
        val mail = shadowOf(activity).nextStartedActivity
        assertNotNull(mail)
        assertEquals(Intent.ACTION_SENDTO, mail.action)
        assertEquals("mailto:psdus0331@gmail.com", mail.data.toString())

        // 이메일 복사 → 클립보드
        dialog.findViewById<View>(R.id.btnDialogCopy).performClick()
        idle()
        val cm = activity.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        assertEquals("psdus0331@gmail.com", cm.primaryClip?.getItemAt(0)?.text?.toString())

        // 문의 페이지 · 개인정보처리방침 링크
        dialog.findViewById<View>(R.id.rowContactPage).performClick()
        idle()
        val contactPage = shadowOf(activity).nextStartedActivity
        assertNotNull(contactPage)
        assertEquals(Intent.ACTION_VIEW, contactPage.action)
        assertEquals("https://jootaanim.github.io/kids-video-english/contact.html", contactPage.data.toString())

        dialog.findViewById<View>(R.id.rowContactPrivacy).performClick()
        idle()
        val privacy = shadowOf(activity).nextStartedActivity
        assertNotNull(privacy)
        assertEquals(Intent.ACTION_VIEW, privacy.action)
        assertEquals(
            "https://jootaanim.github.io/kids-video-english/privacy-policy.html",
            privacy.data.toString()
        )
        assertNull(shadowOf(activity).nextStartedActivity)
        dialog.dismiss()
        activity.finish()
    }

    @Test
    fun shareText_isTranslatedInEveryLocale() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val locales = listOf("en", "ko", "ja", "zh-TW", "es", "pt-BR", "de", "fr", "in", "vi")
        for (tag in locales) {
            val config = Configuration(ctx.resources.configuration)
            config.setLocale(Locale.forLanguageTag(tag))
            val c = ctx.createConfigurationContext(config)
            val text = c.getString(
                R.string.share_app_text,
                c.getString(R.string.app_name),
                "https://play.google.com/store/apps/details?id=com.jootaanim.kidsvideoenglish"
            )
            assertTrue("$tag 앱 이름", text.contains(c.getString(R.string.app_name)))
            assertTrue("$tag Play 링크", text.contains("https://play.google.com/store/apps/details?id=com.jootaanim.kidsvideoenglish"))
            assertTrue("$tag 줄바꿈", text.contains("\n"))
            assertFalse("$tag 빈 문구", c.getString(R.string.settings_share_app).isBlank())
            assertFalse("$tag 빈 문구", c.getString(R.string.settings_more_apps).isBlank())
            assertFalse("$tag 빈 문구", c.getString(R.string.settings_contact).isBlank())
            assertFalse("$tag 빈 문구", c.getString(R.string.settings_privacy).isBlank())
        }
    }
}
