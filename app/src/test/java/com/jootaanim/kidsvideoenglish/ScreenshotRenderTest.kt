package com.jootaanim.kidsvideoenglish

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.EditText
import com.jootaanim.kidsvideoenglish.ui.MainActivity
import com.jootaanim.kidsvideoenglish.ui.MicState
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
 * Renders the real Android views with Robolectric native graphics so the layout can be inspected
 * as actual PNGs (and store screenshots can be produced without a device).
 * Output: PNG files in app/build/screenshots
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en-rUS-w411dp-h914dp-xxhdpi")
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

    private fun render(activity: MainActivity, name: String) {
        ShadowLooper.idleMainLooper(1, TimeUnit.SECONDS)
        layoutRoot(activity)
        ShadowLooper.idleMainLooper(500, TimeUnit.MILLISECONDS)
        layoutRoot(activity)
        // On a device the call screen scrolls the correction/repeat card into view; Robolectric's
        // manual re-layout resets ScrollView scroll, so apply the same bottom scroll before drawing.
        val callScroll = activity.findViewById<android.widget.ScrollView?>(R.id.callScroll)
        val cardCorrection = activity.findViewById<View?>(R.id.cardCorrection)
        if (callScroll != null && cardCorrection?.visibility == View.VISIBLE) {
            val content = callScroll.getChildAt(0)
            if (content != null) {
                callScroll.scrollTo(0, (content.bottom - callScroll.height).coerceAtLeast(0))
            }
        }
        val root = activity.findViewById<View>(R.id.root)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        root.draw(canvas)
        val outDir = File(activity.cacheDir, "screenshots").apply { mkdirs() }
        val out = File(outDir, "$name.png")
        FileOutputStream(out).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        assertTrue("Screenshot not written: ${out.absolutePath}", out.length() > 10_000)
        println("SCREENSHOT $name -> ${out.absolutePath}")
        // Also copy to the project build dir for easy pickup.
        val projectRoot = System.getProperty("project.root")
        if (!projectRoot.isNullOrBlank()) {
            val publicDir = File(projectRoot, "app/build/screenshots").apply { mkdirs() }
            out.copyTo(File(publicDir, "$name.png"), overwrite = true)
        }
    }

    @Test
    fun renderHomeCallAndSettings() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        render(activity, "01_home")

        activity.findViewById<View>(R.id.btnStart).performClick()
        ShadowLooper.idleMainLooper(500, TimeUnit.MILLISECONDS)
        layoutRoot(activity)
        activity.applyMicStateForTest(MicState.SPEAKING)
        // Type a sentence with a common mistake and send it to show the correction card.
        val input = activity.findViewById<EditText>(R.id.etInput)
        input.setText("I go to school yesterday")
        activity.findViewById<View>(R.id.btnSend).performClick()
        ShadowLooper.idleMainLooper(1, TimeUnit.SECONDS)
        activity.applyMicStateForTest(MicState.SPEAKING)
        layoutRoot(activity)
        render(activity, "03_call_correction")

        // Listening state: red mic button, pulse, voice meter and the live caption card.
        activity.applyMicStateForTest(MicState.LISTENING)
        activity.handlePartialTranscript("I like apples and bananas")
        ShadowLooper.idleMainLooper(300, TimeUnit.MILLISECONDS)
        layoutRoot(activity)
        render(activity, "06_mic_listening")

        activity.findViewById<View>(R.id.btnEndCall).performClick()
        val detail = activity.findViewById<View>(R.id.screenReviewDetail)
        var waited = 0
        while (detail.visibility != View.VISIBLE && waited < 60) {
            ShadowLooper.idleMainLooper(100, TimeUnit.MILLISECONDS)
            Thread.sleep(50)
            waited++
        }
        ShadowLooper.idleMainLooper(500, TimeUnit.MILLISECONDS)
        assertTrue("Review detail did not open after ending the call", detail.visibility == View.VISIBLE)
        render(activity, "04_review_detail")

        controller.pause().stop().destroy()
    }

    @Test
    @Config(sdk = [35], qualifiers = "ko-rKR-w411dp-h914dp-xxhdpi")
    fun renderKoreanStoreScreenshots() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        render(activity, "store_ko_01_home")

        activity.findViewById<View>(R.id.btnStart).performClick()
        ShadowLooper.idleMainLooper(500, TimeUnit.MILLISECONDS)
        activity.applyMicStateForTest(MicState.SPEAKING)
        layoutRoot(activity)
        render(activity, "02_call")
        val input = activity.findViewById<EditText>(R.id.etInput)
        input.setText("I go to school yesterday")
        activity.findViewById<View>(R.id.btnSend).performClick()
        ShadowLooper.idleMainLooper(1, TimeUnit.SECONDS)
        layoutRoot(activity)
        ShadowLooper.idleMainLooper(300, TimeUnit.MILLISECONDS)
        activity.applyMicStateForTest(MicState.SPEAKING)
        layoutRoot(activity)
        render(activity, "store_ko_02_call_correction")

        // Live listening state: red mic button + "mic on" badge + live English caption.
        activity.applyMicStateForTest(MicState.LISTENING)
        activity.handlePartialTranscript("I like apples and bananas")
        ShadowLooper.idleMainLooper(300, TimeUnit.MILLISECONDS)
        layoutRoot(activity)
        render(activity, "store_ko_05_mic_listening")

        activity.applyMicStateForTest(MicState.SPEAKING)
        activity.findViewById<View>(R.id.btnEndCall).performClick()
        val detail = activity.findViewById<View>(R.id.screenReviewDetail)
        var waited = 0
        while (detail.visibility != View.VISIBLE && waited < 60) {
            ShadowLooper.idleMainLooper(100, TimeUnit.MILLISECONDS)
            Thread.sleep(50)
            waited++
        }
        ShadowLooper.idleMainLooper(500, TimeUnit.MILLISECONDS)
        assertTrue("Review detail did not open", detail.visibility == View.VISIBLE)
        render(activity, "store_ko_03_review_detail")

        activity.findViewById<View>(R.id.tabSettings).performClick()
        ShadowLooper.idleMainLooper(500, TimeUnit.MILLISECONDS)
        activity.findViewById<View>(R.id.rbOpenai).performClick()
        ShadowLooper.idleMainLooper(500, TimeUnit.MILLISECONDS)
        render(activity, "store_ko_04_settings")

        controller.pause().stop().destroy()
    }

    @Test
    fun renderSettings() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        activity.findViewById<View>(R.id.tabSettings).performClick()
        ShadowLooper.idleMainLooper(500, TimeUnit.MILLISECONDS)
        activity.findViewById<View>(R.id.rbOpenai).performClick()
        ShadowLooper.idleMainLooper(500, TimeUnit.MILLISECONDS)
        render(activity, "05_settings")
        controller.pause().stop().destroy()
    }
}
