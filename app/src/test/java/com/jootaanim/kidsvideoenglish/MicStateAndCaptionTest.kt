package com.jootaanim.kidsvideoenglish

import android.content.Context
import android.speech.RecognizerIntent
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.test.core.app.ApplicationProvider
import com.google.android.material.button.MaterialButton
import com.jootaanim.kidsvideoenglish.speech.SpeechController
import com.jootaanim.kidsvideoenglish.ui.MainActivity
import com.jootaanim.kidsvideoenglish.ui.MicState
import com.jootaanim.kidsvideoenglish.ui.MicStateController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * v1.1.0: mic state UI (off / listening / thinking / tutor speaking) and live partial captions.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-rKR-w411dp-h914dp-xxhdpi")
class MicStateAndCaptionTest {

    private fun launch(): MainActivity =
        Robolectric.buildActivity(MainActivity::class.java).setup().get()

    private fun color(activity: MainActivity, res: Int): Int = ContextCompat.getColor(activity, res)

    @Test
    fun idleStateShowsMicOffAndTalkButton() {
        val activity = launch()
        activity.applyMicStateForTest(MicState.IDLE)

        val btnMic = activity.findViewById<MaterialButton>(R.id.btnMic)
        val pulse = activity.findViewById<View>(R.id.micPulse)
        val levelRow = activity.findViewById<LinearLayout>(R.id.micLevelRow)
        val badge = activity.findViewById<TextView>(R.id.tvCallStatus)

        assertEquals(activity.getString(R.string.call_mic), btnMic.text.toString())
        assertTrue(btnMic.isEnabled)
        assertEquals(color(activity, R.color.primary), btnMic.backgroundTintList?.defaultColor)
        assertEquals(View.INVISIBLE, pulse.visibility)
        assertEquals(View.GONE, levelRow.visibility)
        assertFalse(activity.isMicPulseAnimating)
        assertEquals(activity.getString(R.string.call_mic_idle_badge), badge.text.toString())
        assertTrue("Idle badge should say the mic is off", badge.text.toString().contains("마이크 꺼짐"))
        assertEquals(MicState.IDLE, activity.currentMicState)
    }

    @Test
    fun listeningStateShowsRedStopButtonPulseMeterAndMicOnBadge() {
        val activity = launch()
        activity.applyMicStateForTest(MicState.LISTENING)

        val btnMic = activity.findViewById<MaterialButton>(R.id.btnMic)
        val pulse = activity.findViewById<View>(R.id.micPulse)
        val levelRow = activity.findViewById<LinearLayout>(R.id.micLevelRow)
        val badge = activity.findViewById<TextView>(R.id.tvCallStatus)

        assertEquals(activity.getString(R.string.call_mic_stop), btnMic.text.toString())
        assertTrue(btnMic.isEnabled)
        assertEquals(color(activity, R.color.mic_listening), btnMic.backgroundTintList?.defaultColor)
        assertEquals(0xFFEF4444.toInt(), color(activity, R.color.mic_listening))
        assertEquals(View.VISIBLE, pulse.visibility)
        assertEquals(View.VISIBLE, levelRow.visibility)
        assertTrue(activity.isMicPulseAnimating)
        assertTrue(activity.micControllerForTest.isDotBlinking)
        assertEquals(activity.getString(R.string.call_mic_listening_badge), badge.text.toString())
        assertTrue("Listening badge should say the mic is on", badge.text.toString().contains("마이크 켜짐"))
        assertEquals(MicState.LISTENING, activity.currentMicState)
    }

    @Test
    fun thinkingDisablesButtonAndSpeakingShowsTutorTone() {
        val activity = launch()
        val btnMic = activity.findViewById<MaterialButton>(R.id.btnMic)
        val pulse = activity.findViewById<View>(R.id.micPulse)
        val badge = activity.findViewById<TextView>(R.id.tvCallStatus)

        activity.applyMicStateForTest(MicState.THINKING)
        assertFalse(btnMic.isEnabled)
        assertEquals(View.INVISIBLE, pulse.visibility)
        assertEquals(activity.getString(R.string.call_mic_thinking_badge), badge.text.toString())
        assertEquals(color(activity, R.color.warning_soft), btnMic.backgroundTintList?.defaultColor)
        assertFalse(activity.isMicPulseAnimating)

        activity.applyMicStateForTest(MicState.SPEAKING)
        assertTrue(btnMic.isEnabled)
        assertEquals(color(activity, R.color.primary_soft), btnMic.backgroundTintList?.defaultColor)
        assertEquals(
            activity.getString(R.string.call_mic_speaking_badge, activity.getString(R.string.tutor_emma_name)),
            badge.text.toString()
        )
        assertTrue(badge.text.toString().contains("말하는 중"))
        assertFalse(activity.isMicPulseAnimating)
    }

    @Test
    fun voiceLevelBarsFollowRecognizerRms() {
        val activity = launch()
        activity.applyMicStateForTest(MicState.LISTENING)
        val controller: MicStateController = activity.micControllerForTest
        assertEquals(MicStateController.BAR_COUNT, activity.findViewById<LinearLayout>(R.id.micLevelRow).childCount)

        controller.onRmsChanged(-5f)
        assertEquals(0f, controller.lastVoiceLevel, 0.001f)
        assertEquals(MicStateController.MIN_BAR_SCALE, controller.barScaleY(0), 0.001f)

        controller.onRmsChanged(9f)
        assertTrue(controller.lastVoiceLevel > 0.8f)
        val center = MicStateController.BAR_COUNT / 2
        assertTrue(
            "center bar (${controller.barScaleY(center)}) should be taller than edge (${controller.barScaleY(0)})",
            controller.barScaleY(center) > controller.barScaleY(0)
        )
        assertTrue(controller.barScaleY(center) > 0.8f)

        // Leaving the listening state resets the meter.
        activity.applyMicStateForTest(MicState.IDLE)
        assertEquals(0f, controller.lastVoiceLevel, 0.001f)
        assertEquals(MicStateController.MIN_BAR_SCALE, controller.barScaleY(center), 0.001f)
    }

    @Test
    fun liveCaptionShowsPartialImmediatelyAndIgnoresBlankFlicker() {
        val activity = launch()
        val card = activity.findViewById<View>(R.id.cardLiveCaption)
        val caption = activity.findViewById<TextView>(R.id.tvLiveCaption)
        val label = activity.findViewById<TextView>(R.id.tvLiveCaptionLabel)

        assertEquals(View.GONE, card.visibility)

        activity.applyMicStateForTest(MicState.LISTENING)
        activity.handlePartialTranscript("I like")
        assertEquals(View.VISIBLE, card.visibility)
        assertEquals("I like", caption.text.toString())
        assertEquals(activity.getString(R.string.call_live_caption_label), label.text.toString())

        // A blank partial must not wipe the text the child just saw.
        activity.handlePartialTranscript("   ")
        assertEquals("I like", caption.text.toString())
        assertEquals(View.VISIBLE, card.visibility)

        activity.handlePartialTranscript("I like apples and")
        assertEquals("I like apples and", caption.text.toString())

        // Final result is confirmed in the same card before entering the correction flow.
        activity.handleFinalTranscript("I like apples and bananas")
        assertEquals("I like apples and bananas", caption.text.toString())
        assertEquals(activity.getString(R.string.call_live_caption_final_label), label.text.toString())
        assertEquals(color(activity, R.color.text_primary), caption.currentTextColor)
    }

    @Test
    fun manualStopKeepsTranscriptInBufferAndReturnsToIdle() {
        val activity = launch()
        activity.findViewById<View>(R.id.btnStart).performClick()

        activity.applyMicStateForTest(MicState.LISTENING)
        activity.handlePartialTranscript("I like apple")
        assertEquals(MicState.LISTENING, activity.currentMicState)

        val btnMic = activity.findViewById<MaterialButton>(R.id.btnMic)
        btnMic.performClick()

        // v1.1.1: pausing the mic keeps the words in the send buffer (nothing auto-sent) and the
        // mic button offers "Keep talking" so the child can append more before pressing Send.
        assertEquals(MicState.IDLE, activity.currentMicState)
        assertEquals(activity.getString(R.string.call_continue_speaking), btnMic.text.toString())
        assertEquals(View.INVISIBLE, activity.findViewById<View>(R.id.micPulse).visibility)
        assertEquals("I like apple", activity.accumulatedTranscriptForTest)
        assertEquals("I like apple", activity.findViewById<TextView>(R.id.tvLiveCaption).text.toString())
        assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.cardLiveCaption).visibility)
        assertEquals("", activity.findViewById<EditText>(R.id.etInput).text.toString())
    }

    @Test
    fun recognizerIntentEnablesPartialResultsInEnglish() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val speech = SpeechController(context)
        val intent = speech.recognitionIntent()
        assertEquals(RecognizerIntent.ACTION_RECOGNIZE_SPEECH, intent.action)
        assertEquals("en-US", intent.getStringExtra(RecognizerIntent.EXTRA_LANGUAGE))
        assertTrue(intent.getBooleanExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false))
        speech.destroy()
    }
}
