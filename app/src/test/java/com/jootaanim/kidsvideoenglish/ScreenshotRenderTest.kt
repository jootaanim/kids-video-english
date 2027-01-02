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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

/**
 * Renders the real Android views with Robolectric native graphics so the v1.2.2 screens can be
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
        if (callScroll != null && activity.findViewById<View>(R.id.screenCall).visibility == View.VISIBLE) {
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

    @Test
    fun renderV122Screens() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        context.getSharedPreferences(SettingsRepository.PREFS_NAME, android.content.Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences(AppPrefs.PREFS_NAME, android.content.Context.MODE_PRIVATE).edit().clear().commit()
        AppPrefs(context).childName = "Ella"
        SettingsRepository(context).saveSelectedTutor(TutorId.COCO)
        SettingsRepository(context).saveSelectedTopic(com.jootaanim.kidsvideoenglish.engine.TopicId.SELF_INTRO)

        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()

        // 1. Home (pastel, friend/topic picker rows, 대화 엔진 heading, no review note).
        render(activity, "v122_01_home")

        // 2. Topic popup: every basic topic (35) in one screen, no sub-topic step.
        activity.findViewById<View>(R.id.cardTopicPicker).performClick()
        ShadowLooper.idleMainLooper(300, TimeUnit.MILLISECONDS)
        assertTrue("topic popup opens", activity.isTopicPickerShowing())
        renderView(activity.topicPickerContentForTest, "v122_02_topic_picker")
        activity.closePickersForTest()
        ShadowLooper.idleMainLooper(200, TimeUnit.MILLISECONDS)

        // 3. Self-introduction first call with the child's name already set:
        //    greeting uses "Ella" and asks another question (age), never "What's your name?".
        activity.findViewById<View>(R.id.btnStart).performClick()
        ShadowLooper.idleMainLooper(500, TimeUnit.MILLISECONDS)
        activity.applyMicStateForTest(MicState.SPEAKING)
        layoutRoot(activity)
        val opening = activity.lastTutorEnglishForTest
        assertTrue("greets by name: $opening", opening.contains("Hi, Ella!"))
        assertFalse("never asks the name again: $opening", opening.contains("your name", ignoreCase = true))
        assertTrue("moves on to another question: $opening", opening.contains("?"))
        render(activity, "v122_03_self_intro_call")

        // 4. Two farewells: the first goodbye is answered, the second ends the conversation
        //    cleanly with the "chat ended / new chat / see review" card and disabled input row.
        sendTurn(activity, "See you next time.")
        assertFalse("first goodbye does not end the chat", activity.isConversationOverForTest)
        sendTurn(activity, "Have a wonderful day.")
        assertTrue("second goodbye ends the chat", activity.isConversationOverForTest)
        activity.applyMicStateForTest(MicState.IDLE)
        layoutRoot(activity)
        render(activity, "v122_04_farewell_ended")

        controller.pause().stop().destroy()
    }

    @Test
    fun renderSettingsTopShareCard() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        context.getSharedPreferences(SettingsRepository.PREFS_NAME, android.content.Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences(AppPrefs.PREFS_NAME, android.content.Context.MODE_PRIVATE).edit().clear().commit()
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        activity.findViewById<View>(R.id.tabSettings).performClick()
        ShadowLooper.idleMainLooper(500, TimeUnit.MILLISECONDS)
        layoutRoot(activity)
        render(activity, "v122_05_settings")
        controller.pause().stop().destroy()
    }

    /** v1.2.3: Settings child-info card with the Age/Level dropdown boxes and the explanation box. */
    @Test
    fun renderSettingsV123Dropdowns() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        context.getSharedPreferences(SettingsRepository.PREFS_NAME, android.content.Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences(AppPrefs.PREFS_NAME, android.content.Context.MODE_PRIVATE).edit().clear().commit()
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        activity.findViewById<View>(R.id.tabSettings).performClick()
        ShadowLooper.idleMainLooper(500, TimeUnit.MILLISECONDS)
        layoutRoot(activity)
        render(activity, "v123_01_settings")

        // Another level chosen from the dropdown: the explanation follows the selection.
        activity.findViewById<android.widget.Spinner>(R.id.spLevelPicker).setSelection(2) // Intermediate
        activity.findViewById<android.widget.Spinner>(R.id.spAgePicker).setSelection(3) // 12~13세
        ShadowLooper.idleMainLooper(400, TimeUnit.MILLISECONDS)
        layoutRoot(activity)
        render(activity, "v123_02_settings_changed")

        // Open the level dropdown list and draw the real popup view under its box.
        val level = activity.findViewById<android.widget.Spinner>(R.id.spLevelPicker)
        level.performClick()
        ShadowLooper.idleMainLooper(300, TimeUnit.MILLISECONDS)
        val wmViews = org.robolectric.shadow.api.Shadow.extract<org.robolectric.shadows.ShadowWindowManagerImpl>(activity.windowManager).views
        val popupRoot = wmViews.lastOrNull { it !== activity.window.decorView && it !== activity.findViewById<View>(R.id.root) }
            ?: error("level dropdown popup did not open")
        run {
            val box = activity.findViewById<View>(R.id.levelDropdownBox)
            val loc = IntArray(2)
            box.getLocationOnScreen(loc)
            val rootLoc = IntArray(2)
            activity.findViewById<View>(R.id.root).getLocationOnScreen(rootLoc)
            val px = loc[0] - rootLoc[0]
            val py = loc[1] - rootLoc[1] + box.height
            val lp = popupRoot.layoutParams as? android.view.WindowManager.LayoutParams
            val popupWidth = (lp?.width?.takeIf { it > 0 } ?: box.width)
            val popupHeight = lp?.height?.takeIf { it > 0 }
            popupRoot.measure(
                View.MeasureSpec.makeMeasureSpec(popupWidth, View.MeasureSpec.EXACTLY),
                if (popupHeight != null) View.MeasureSpec.makeMeasureSpec(popupHeight, View.MeasureSpec.EXACTLY)
                else View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
            )
            val contentHeight = popupRoot.measuredHeight.coerceAtLeast(1)
            popupRoot.layout(0, 0, popupWidth, contentHeight)
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            activity.findViewById<View>(R.id.root).draw(canvas)
            canvas.save()
            canvas.translate(px.toFloat(), py.toFloat())
            popupRoot.draw(canvas)
            canvas.restore()
            save(bitmap, "v123_03_dropdown_open")
        }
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
        render(activity, "v122_06_home_en")
        activity.findViewById<View>(R.id.tabSettings).performClick()
        ShadowLooper.idleMainLooper(500, TimeUnit.MILLISECONDS)
        activity.findViewById<View>(R.id.rbOpenai).performClick()
        ShadowLooper.idleMainLooper(500, TimeUnit.MILLISECONDS)
        layoutRoot(activity)
        render(activity, "v122_07_settings_en")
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
        assertEquals(
            "지금 주제 · 🙋 자기소개",
            activity.findViewById<TextView>(R.id.tvTopicPickerValue).text.toString()
        )
        controller.pause().stop().destroy()
    }
}
