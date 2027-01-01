package com.jootaanim.kidsvideoenglish

import android.content.Context
import android.os.Looper
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.google.android.material.button.MaterialButton
import com.jootaanim.kidsvideoenglish.security.SettingsRepository
import com.jootaanim.kidsvideoenglish.ui.MainActivity
import com.jootaanim.kidsvideoenglish.ui.MicState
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
 * v1.1.1: speech recognition results accumulate in a buffer and are only sent when the child taps
 * Send — a short pause in speaking must never make the tutor answer early.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-rKR-w411dp-h914dp-xxhdpi")
class ManualSendTest {

    @Before
    fun clearPrefs() {
        val context: Context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun settle() {
        shadowOf(Looper.getMainLooper()).idleFor(1500, TimeUnit.MILLISECONDS)
    }

    private fun startCall(): MainActivity {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        activity.findViewById<View>(R.id.btnStart).performClick()
        idle()
        return activity
    }

    @Test
    fun finalResultsAccumulateWithoutAutoSendAndSendButtonSendsOnce() {
        val activity = startCall()
        val btnSend = activity.findViewById<MaterialButton>(R.id.btnSend)
        val caption = activity.findViewById<TextView>(R.id.tvLiveCaption)
        val card = activity.findViewById<View>(R.id.cardLiveCaption)

        // Two recognition results in a row: joined with a single space, nothing sent yet.
        activity.onFinalSpeechResultForTest("I like apples")
        idle()
        assertEquals("I like apples", activity.accumulatedTranscriptForTest)
        assertEquals(0, activity.callTurnIndexForTest)
        assertEquals(View.VISIBLE, card.visibility)
        assertEquals("I like apples", caption.text.toString())
        assertTrue(btnSend.isEnabled)

        activity.onFinalSpeechResultForTest("and bananas")
        idle()
        assertEquals("I like apples and bananas", activity.accumulatedTranscriptForTest)
        assertEquals(0, activity.callTurnIndexForTest)
        assertEquals("I like apples and bananas", caption.text.toString())
        // After a result the tutor is NOT thinking/answering; the mic offers "Keep talking".
        assertEquals(MicState.IDLE, activity.currentMicState)
        assertEquals(
            activity.getString(R.string.call_continue_speaking),
            activity.findViewById<MaterialButton>(R.id.btnMic).text.toString()
        )

        // A live partial is shown after the accumulated text and included when sending.
        activity.handlePartialTranscript("today")
        idle()
        assertEquals("I like apples and bananas today", caption.text.toString())
        assertEquals(0, activity.callTurnIndexForTest)
        assertTrue(btnSend.isEnabled)

        // Only tapping Send sends the whole buffered sentence, exactly once.
        btnSend.performClick()
        settle()
        assertEquals(1, activity.callTurnIndexForTest)
        assertEquals("", activity.accumulatedTranscriptForTest)
        assertEquals(View.GONE, card.visibility)

        // A second tap with an empty buffer does nothing.
        btnSend.performClick()
        settle()
        assertEquals(1, activity.callTurnIndexForTest)
    }

    @Test
    fun speechErrorKeepsBufferWithoutSendingAndAllowsContinuing() {
        val activity = startCall()
        val btnSend = activity.findViewById<MaterialButton>(R.id.btnSend)

        activity.onFinalSpeechResultForTest("My favorite color is")
        idle()
        activity.handlePartialTranscript("blue because")
        idle()
        // Silence timeout / no-match while the child is thinking.
        activity.onSpeechErrorForTest()
        idle()

        assertEquals("My favorite color is blue because", activity.accumulatedTranscriptForTest)
        assertEquals(0, activity.callTurnIndexForTest)
        assertTrue(btnSend.isEnabled)

        // "계속 말하기" appends after the buffer.
        activity.onFinalSpeechResultForTest("the sky")
        idle()
        assertEquals("My favorite color is blue because the sky", activity.accumulatedTranscriptForTest)
        assertEquals(0, activity.callTurnIndexForTest)

        btnSend.performClick()
        settle()
        assertEquals(1, activity.callTurnIndexForTest)
        assertEquals("", activity.accumulatedTranscriptForTest)
    }

    @Test
    fun clearButtonEmptiesBufferAndInputWithoutSending() {
        val activity = startCall()
        val btnSend = activity.findViewById<MaterialButton>(R.id.btnSend)
        val btnClear = activity.findViewById<MaterialButton>(R.id.btnClear)
        val etInput = activity.findViewById<EditText>(R.id.etInput)
        val card = activity.findViewById<View>(R.id.cardLiveCaption)

        activity.onFinalSpeechResultForTest("wrong words")
        activity.handlePartialTranscript("oops")
        etInput.setText("typed")
        idle()
        assertEquals("wrong words", activity.accumulatedTranscriptForTest)
        assertEquals(
            "wrong words oops",
            activity.findViewById<TextView>(R.id.tvLiveCaption).text.toString()
        )
        assertTrue(btnSend.isEnabled)
        assertTrue(btnClear.isEnabled)

        btnClear.performClick()
        idle()

        assertEquals("", activity.accumulatedTranscriptForTest)
        assertEquals("", etInput.text.toString())
        assertEquals(View.GONE, card.visibility)
        assertFalse(btnSend.isEnabled)
        assertEquals(0, activity.callTurnIndexForTest)
        assertEquals(MicState.IDLE, activity.currentMicState)
    }

    @Test
    fun typedInputUsesTheSameSendButton() {
        val activity = startCall()
        val btnSend = activity.findViewById<MaterialButton>(R.id.btnSend)
        val etInput = activity.findViewById<EditText>(R.id.etInput)

        assertFalse("Nothing to send yet", btnSend.isEnabled)
        etInput.setText("Hello Leo")
        idle()
        assertTrue(btnSend.isEnabled)

        btnSend.performClick()
        settle()
        assertEquals(1, activity.callTurnIndexForTest)
        assertEquals("", etInput.text.toString())
    }
}
