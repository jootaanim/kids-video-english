package com.jootaanim.kidsvideoenglish

import android.content.Context
import android.os.Looper
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.google.android.material.button.MaterialButton
import com.jootaanim.kidsvideoenglish.data.AppPrefs
import com.jootaanim.kidsvideoenglish.security.SettingsRepository
import com.jootaanim.kidsvideoenglish.ui.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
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
 * v1.2.1 conversation fixes:
 * 1) everything said during a call stays on screen in order (tutor lines, the child's words and
 *    correction cards) instead of the previous bubble being overwritten,
 * 2) a silent / failed recognition never moves the conversation on - the tutor asks the child to
 *    say it again and the mic re-arms itself,
 * 3) a child's answer is always followed by a correction card when their English has a mistake.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-rKR-w411dp-h914dp-xxhdpi")
class ConversationHistoryAndRetryTest {

    @Before
    fun clearPrefs() {
        val context: Context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences(AppPrefs.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private fun settle() = shadowOf(Looper.getMainLooper()).idleFor(1500, TimeUnit.MILLISECONDS)

    private fun launch(): MainActivity =
        Robolectric.buildActivity(MainActivity::class.java).setup().get()

    private fun startCall(activity: MainActivity) {
        activity.findViewById<View>(R.id.btnStart).performClick()
        idle()
    }

    private fun send(activity: MainActivity, text: String) {
        activity.findViewById<EditText>(R.id.etInput).setText(text)
        activity.findViewById<MaterialButton>(R.id.btnSend).performClick()
        settle()
    }

    private fun chatTexts(activity: MainActivity): List<String> {
        val list = activity.findViewById<View>(R.id.chatList) as android.view.ViewGroup
        val out = mutableListOf<String>()
        fun collect(view: View) {
            if (view is TextView && view.visibility == View.VISIBLE && view.text.isNotBlank()) {
                out += view.text.toString()
            }
            if (view is android.view.ViewGroup) for (i in 0 until view.childCount) collect(view.getChildAt(i))
        }
        collect(list)
        return out
    }

    // ---------------------------------------------------------------------
    // 1. Accumulating history
    // ---------------------------------------------------------------------

    @Test
    fun tutorAndChildLinesAccumulateInOrderInsteadOfBeingReplaced() {
        val activity = launch()
        startCall(activity)
        assertEquals("opening line only", 1, activity.tutorBubbleTextsForTest().size)

        send(activity, "My name is Mina.")
        send(activity, "I like apples.")

        val tutorLines = activity.tutorBubbleTextsForTest()
        assertEquals("every tutor line stays", 3, tutorLines.size)
        assertTrue(tutorLines[0].contains("Emma"))
        assertTrue(tutorLines[1].isNotBlank())
        assertTrue(tutorLines[2].isNotBlank())
        assertNotEquals(tutorLines[1], tutorLines[2])
        // The newest tutor line is the one the call screen exposes.
        assertEquals(tutorLines[2], activity.lastTutorEnglishForTest)
        assertEquals(
            tutorLines[2],
            activity.findViewById<TextView>(R.id.tvTutorLine).text.toString()
        )

        val childLines = activity.childBubbleTextsForTest()
        assertEquals(listOf("My name is Mina.", "I like apples."), childLines)
        assertEquals(2, activity.callTurnIndexForTest)

        // All of it is on screen at once, in order, inside one scrolling list.
        val rendered = chatTexts(activity)
        val firstChild = rendered.indexOf("My name is Mina.")
        val secondChild = rendered.indexOf("I like apples.")
        assertTrue("child lines keep their order", firstChild in 0 until secondChild)
        assertTrue("the newest tutor line is below the newest child line", rendered.lastIndexOf(tutorLines[2]) > secondChild)
    }

    @Test
    fun correctionCardStaysInHistoryAfterTheConversationContinues() {
        val activity = launch()
        startCall(activity)
        send(activity, "I go to school yesterday")
        assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.cardCorrection).visibility)
        // Finish the repeat practice, then move on to another turn.
        send(activity, "I went to school yesterday.")
        send(activity, "I went to school yesterday.")
        send(activity, "I like apples.")

        val rendered = chatTexts(activity)
        assertTrue(
            "the corrected sentence is still in the history: $rendered",
            rendered.count { it.contains("I went to school yesterday.") } >= 2
        )
        assertTrue("the child's next answer is there too: $rendered", rendered.contains("I like apples."))
        // The live card is hidden again, but its content stayed.
        assertEquals(View.GONE, activity.findViewById<View>(R.id.cardCorrection).visibility)
        assertTrue("history keeps growing", activity.tutorBubbleTextsForTest().size >= 4)
    }

    // ---------------------------------------------------------------------
    // 2. Silent recognition never skips the turn
    // ---------------------------------------------------------------------

    @Test
    fun silentRecognitionKeepsTheTurnAndAsksAgain() {
        val activity = launch()
        startCall(activity)
        val opening = activity.lastTutorEnglishForTest
        val turnsBefore = activity.callTurnIndexForTest

        activity.applyMicStateForTest(com.jootaanim.kidsvideoenglish.ui.MicState.LISTENING)
        activity.onSpeechErrorForTest()
        idle()

        assertEquals("no turn was consumed", turnsBefore, activity.callTurnIndexForTest)
        assertEquals("the tutor did not move on", opening, activity.lastTutorEnglishForTest)
        assertEquals(
            "the mic offers a retry",
            activity.getString(R.string.call_mic_retry),
            activity.findViewById<MaterialButton>(R.id.btnMic).text.toString()
        )
        assertTrue(
            "the tutor asks the child to say it again",
            chatTexts(activity).contains(activity.getString(R.string.call_retry_prompt))
        )
        assertEquals("", activity.accumulatedTranscriptForTest)
        assertFalse(activity.findViewById<MaterialButton>(R.id.btnSend).isEnabled)
    }

    @Test
    fun silentRecognitionRearmsTheMicrophoneForTheSameTurn() {
        val activity = launch()
        startCall(activity)
        activity.applyMicStateForTest(com.jootaanim.kidsvideoenglish.ui.MicState.SPEAKING)
        val before = activity.micRetryArms

        activity.applyMicStateForTest(com.jootaanim.kidsvideoenglish.ui.MicState.LISTENING)
        activity.onSpeechErrorForTest()
        settle()

        assertEquals(
            "the mic re-arms itself once after a silent turn",
            before + 1,
            activity.micRetryArms
        )
        assertEquals(0, activity.callTurnIndexForTest)
    }

    // ---------------------------------------------------------------------
    // 3. Every small mistake ends in a correction card
    // ---------------------------------------------------------------------

    @Test
    fun representativeMistakesAlwaysShowACorrectionCard() {
        val cases = listOf(
            "I go school yesterday" to "I went to school yesterday.",
            "I am like apple" to "I like apples.",
            "She have a cat" to "She has a cat.",
            "I want play" to "I want to play.",
            "Me happy" to "I am happy.",
            "I no like vegetables" to "I don't like vegetables."
        )
        val activity = launch()
        startCall(activity)
        for ((said, expected) in cases) {
            send(activity, said)
            assertEquals(
                "correction card for \"$said\"",
                View.VISIBLE,
                activity.findViewById<View>(R.id.cardCorrection).visibility
            )
            assertEquals(
                "corrected sentence for \"$said\"",
                expected,
                activity.findViewById<TextView>(R.id.tvCorrected).text.toString()
            )
            assertTrue(
                "the tutor asks the child to repeat it: ${activity.lastTutorEnglishForTest}",
                activity.lastTutorEnglishForTest.contains("Repeat after me")
            )
            assertTrue("repeat practice started", activity.repeatTrackerForTest.isActive)
            activity.findViewById<View>(R.id.btnSkipRepeat).performClick()
            idle()
            assertEquals(View.GONE, activity.findViewById<View>(R.id.cardCorrection).visibility)
        }
        // Six turns were recorded, each with its correction kept in the history.
        assertEquals(6, activity.callTurnIndexForTest)
    }

    @Test
    fun correctSentenceDoesNotShowACorrectionCard() {
        val activity = launch()
        startCall(activity)
        send(activity, "I like apples.")
        assertEquals(View.GONE, activity.findViewById<View>(R.id.cardCorrection).visibility)
        assertFalse(activity.repeatTrackerForTest.isActive)
        assertTrue("the tutor still answers", activity.lastTutorEnglishForTest.isNotBlank())
    }
}
