package com.jootaanim.kidsvideoenglish

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.view.View
import android.widget.EditText
import android.widget.ScrollView
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.jootaanim.kidsvideoenglish.data.AppPrefs
import com.jootaanim.kidsvideoenglish.engine.TutorId
import com.jootaanim.kidsvideoenglish.security.SettingsRepository
import com.jootaanim.kidsvideoenglish.ui.MainActivity
import com.jootaanim.kidsvideoenglish.ui.MicState
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import org.robolectric.shadows.ShadowLooper
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

/**
 * Renders the real Android views with Robolectric native graphics so the v1.2.1 design can be
 * inspected as actual PNGs without a device.
 * Output: PNG files in app/build/screenshots (and copied for pickup when project.root is set).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "ko-rKR-w411dp-h914dp-xxhdpi")
class ScreenshotRenderTest {

    private val width = 1080
    private val height = 1920

    private fun layoutRoot(activity: MainActivity) {
        val root = activity.findViewById<View>(R.id.root)
        root.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, width, height)
    }

    private fun save(bitmap: Bitmap, name: String) {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val outDir = File(context.cacheDir, "screenshots").apply { mkdirs() }
        val out = File(outDir, "$name.png")
        FileOutputStream(out).use { fos -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos) }
        assertTrue("Screenshot not written: ${out.absolutePath}", out.length() > 10_000)
        val projectRoot = System.getProperty("project.root")
        if (!projectRoot.isNullOrBlank()) {
            val publicDir = File(projectRoot, "app/build/screenshots").apply { mkdirs() }
            out.copyTo(File(publicDir, "$name.png"), overwrite = true)
            println("SCREENSHOT $name -> ${File(publicDir, "$name.png").absolutePath}")
        }
    }

    /** Draws the whole activity window (scroll position preserved). */
    private fun render(activity: MainActivity, name: String) {
        ShadowLooper.idleMainLooper(1, TimeUnit.SECONDS)
        layoutRoot(activity)
        ShadowLooper.idleMainLooper(500, TimeUnit.MILLISECONDS)
        layoutRoot(activity)
        val callScroll = activity.findViewById<ScrollView?>(R.id.callScroll)
        val cardCorrection = activity.findViewById<View?>(R.id.cardCorrection)
        if (callScroll != null && cardCorrection?.visibility == View.VISIBLE) {
            val content = callScroll.getChildAt(0)
            if (content != null) {
                callScroll.scrollTo(0, (content.bottom - callScroll.height).coerceAtLeast(0))
            }
        }
        val root = activity.findViewById<View>(R.id.root)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(bitmap))
        save(bitmap, name)
    }

    /** Draws a single view (a popup's content) at phone width with its natural height. */
    private fun renderView(view: View, name: String, viewWidth: Int = 960) {
        ShadowLooper.idleMainLooper(300, TimeUnit.MILLISECONDS)
        view.measure(
            View.MeasureSpec.makeMeasureSpec(viewWidth, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        val h = view.measuredHeight.coerceAtLeast(1)
        view.layout(0, 0, viewWidth, h)
        val bitmap = Bitmap.createBitmap(viewWidth, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        view.draw(canvas)
        save(bitmap, name)
    }

    /** Draws the popup window exactly as the device shows it (rounded dialog + scrim omitted). */
    private fun renderDialog(name: String) {
        ShadowLooper.idleMainLooper(300, TimeUnit.MILLISECONDS)
        val decor = ShadowDialog.getLatestDialog()?.window?.decorView
            ?: throw AssertionError("dialog window not available")
        renderView(decor, name)
    }

    private fun thomeScrollToBottom(activity: MainActivity) {
        val homeScroll = activity.findViewById<ScrollView>(R.id.screenHome)
        val content = homeScroll.getChildAt(0) ?: return
        homeScroll.scrollTo(0, (content.bottom - homeScroll.height).coerceAtLeast(0))
    }

    @Test
    fun renderV121Screens() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        context.getSharedPreferences(SettingsRepository.PREFS_NAME, android.content.Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences(AppPrefs.PREFS_NAME, android.content.Context.MODE_PRIVATE).edit().clear().commit()
        AppPrefs(context).childName = "은성"
        SettingsRepository(context).saveSelectedTutor(TutorId.LEO)

        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()

        // 1. Home (pastel, friend/topic picker rows, 대화 엔진 heading, no review note).
        render(activity, "v121_01_home")
        thomeScrollToBottom(activity)
        layoutRoot(activity)
        render(activity, "v121_02_home_engine_section")
        activity.findViewById<ScrollView>(R.id.screenHome).scrollTo(0, 0)
        layoutRoot(activity)

        // 2. Friend popup: all 8 friends in one grid.
        activity.findViewById<View>(R.id.cardFriendPicker).performClick()
        ShadowLooper.idleMainLooper(300, TimeUnit.MILLISECONDS)
        assertTrue("friend popup opens", activity.isFriendPickerShowing())
        renderView(activity.friendPickerContentForTest, "v121_03_friend_popup")
        activity.closePickersForTest()
        ShadowLooper.idleMainLooper(200, TimeUnit.MILLISECONDS)

        // 3. Topic popup: 8 categories + the 4 situations of the chosen category.
        activity.categoryChipForTest("food")?.performClick()
        ShadowLooper.idleMainLooper(300, TimeUnit.MILLISECONDS)
        activity.findViewById<View>(R.id.cardTopicPicker).performClick()
        ShadowLooper.idleMainLooper(300, TimeUnit.MILLISECONDS)
        assertTrue("topic popup opens", activity.isTopicPickerShowing())
        renderView(activity.topicPickerContentForTest, "v121_04_topic_popup")
        activity.closePickersForTest()
        ShadowLooper.idleMainLooper(200, TimeUnit.MILLISECONDS)

        // 4. Call with several turns of history (tutor line, child line, correction card).
        activity.findViewById<View>(R.id.btnStart).performClick()
        ShadowLooper.idleMainLooper(500, TimeUnit.MILLISECONDS)
        activity.applyMicStateForTest(MicState.SPEAKING)
        layoutRoot(activity)
        sendTurn(activity, "My name is Mina.")
        sendTurn(activity, "I go to school yesterday")
        activity.applyMicStateForTest(MicState.SPEAKING)
        layoutRoot(activity)
        render(activity, "v121_05_call_history_correction")

        // 5. End the call -> review detail, then the review tab and Settings.
        activity.findViewById<View>(R.id.btnEndCall).performClick()
        val detail = activity.findViewById<View>(R.id.screenReviewDetail)
        var waited = 0
        while (detail.visibility != View.VISIBLE && waited < 60) {
            ShadowLooper.idleMainLooper(100, TimeUnit.MILLISECONDS)
            Thread.sleep(50)
            waited++
        }
        ShadowLooper.idleMainLooper(500, TimeUnit.MILLISECONDS)
        layoutRoot(activity)
        render(activity, "v121_06_review_detail")

        activity.findViewById<View>(R.id.btnBackReview).performClick()
        ShadowLooper.idleMainLooper(500, TimeUnit.MILLISECONDS)
        layoutRoot(activity)
        render(activity, "v121_07_review_list")

        activity.findViewById<View>(R.id.tabSettings).performClick()
        ShadowLooper.idleMainLooper(500, TimeUnit.MILLISECONDS)
        layoutRoot(activity)
        render(activity, "v121_08_settings")

        controller.pause().stop().destroy()
    }

    private fun sendTurn(activity: MainActivity, text: String) {
        activity.findViewById<EditText>(R.id.etInput).setText(text)
        activity.findViewById<View>(R.id.btnSend).performClick()
        ShadowLooper.idleMainLooper(1500, TimeUnit.MILLISECONDS)
        layoutRoot(activity)
    }

    @Test
    @Config(sdk = [35], qualifiers = "en-rUS-w411dp-h914dp-xxhdpi")
    fun renderEnglishHomeAndSettings() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        render(activity, "v121_09_home_en")
        activity.findViewById<View>(R.id.tabSettings).performClick()
        ShadowLooper.idleMainLooper(500, TimeUnit.MILLISECONDS)
        activity.findViewById<View>(R.id.rbOpenai).performClick()
        ShadowLooper.idleMainLooper(500, TimeUnit.MILLISECONDS)
        layoutRoot(activity)
        render(activity, "v121_10_settings_en")
        controller.pause().stop().destroy()
    }

    /** Sanity check that the home headings really are on the rendered screen. */
    @Test
    fun homeRendersEngineHeadingAndPickerRows() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        layoutRoot(activity)
        val engine = activity.findViewById<TextView>(R.id.tvEngineSection).text.toString()
        assertTrue("engine heading", engine.isNotBlank())
        assertTrue(activity.findViewById<TextView>(R.id.tvFriendPickerCta).text.toString().isNotBlank())
        assertTrue(activity.findViewById<TextView>(R.id.tvTopicPickerCta).text.toString().isNotBlank())
        controller.pause().stop().destroy()
    }
}
