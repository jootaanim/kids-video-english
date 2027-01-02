package com.jootaanim.kidsvideoenglish

import android.content.Context
import android.os.Looper
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.google.android.material.button.MaterialButton
import com.jootaanim.kidsvideoenglish.ai.AiProvider
import com.jootaanim.kidsvideoenglish.ai.AiSummaryResult
import com.jootaanim.kidsvideoenglish.ai.AiTurnResult
import com.jootaanim.kidsvideoenglish.ai.ChatTurn
import com.jootaanim.kidsvideoenglish.ai.ConnectionTestResult
import com.jootaanim.kidsvideoenglish.ai.ConversationAi
import com.jootaanim.kidsvideoenglish.ai.ConversationOrchestrator
import com.jootaanim.kidsvideoenglish.data.AppPrefs
import com.jootaanim.kidsvideoenglish.data.ReviewSentence
import com.jootaanim.kidsvideoenglish.engine.SmartConversationEngine
import com.jootaanim.kidsvideoenglish.security.SettingsRepository
import com.jootaanim.kidsvideoenglish.ui.MainActivity
import com.jootaanim.kidsvideoenglish.ui.MicState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
 * v1.1.3: when the child finishes "Repeat After Me" (two correct repeats of the corrected sentence),
 * the tutor praises the child and immediately continues the conversation with the next
 * question/turn. Works in free mode and AI mode, respects auto-mic ON/OFF, manual Send and the
 * English-text toggle, and never calls the AI/engine twice for one completion.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-rKR-w411dp-h914dp-xxhdpi")
class RepeatCompletionContinuationTest {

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

    private fun offlineQuestion(activity: MainActivity, index: Int): String {
        val repo = SettingsRepository(activity)
        val engine = SmartConversationEngine()
        return engine.nextPrompt(engine.scriptFor(repo.selectedTopic(), repo.selectedLevel()), index).en
    }

    private class FakeTutorAi : ConversationAi {
        override val provider: AiProvider = AiProvider.OPENAI
        override val model: String = "gpt-4o-mini"
        var turnCalls = 0
        var continuationPrompt = ""
        var continuationChildText = ""
        var historySizeAtContinuation = -1
        var failContinuation = false

        override suspend fun testConnection(): ConnectionTestResult = ConnectionTestResult(true, model)

        override suspend fun nextTurn(systemPrompt: String, history: List<ChatTurn>, childText: String): AiTurnResult? {
            turnCalls++
            if (turnCalls == 1) {
                return AiTurnResult(
                    reply = "Good try! We say \"I went to school yesterday.\" What did you do at school?",
                    koreanMeaning = "좋은 시도야! \"I went to school yesterday.\"라고 말해. 학교에서 뭐 했어?",
                    needsCorrection = true,
                    original = "I go to school yesterday",
                    corrected = "I went to school yesterday.",
                    tipKo = "yesterday에는 과거형 went를 써요.",
                    correctedMeaningKo = "나는 어제 학교에 갔어요."
                )
            }
            continuationPrompt = systemPrompt
            continuationChildText = childText
            historySizeAtContinuation = history.size
            if (failContinuation) throw RuntimeException("network down")
            return AiTurnResult(
                reply = "Fantastic! Now, what is your favorite subject?",
                koreanMeaning = "굉장해! 이제 가장 좋아하는 과목은 뭐야?",
                needsCorrection = false,
                original = childText,
                corrected = childText,
                tipKo = ""
            )
        }

        override suspend fun summarize(systemPrompt: String, sentences: List<ReviewSentence>): AiSummaryResult =
            AiSummaryResult(overview = "", sentences = sentences)
    }

    @Test
    fun freeMode_twoRepeatsComplete_tutorPraisesAndAsksNextQuestion() {
        val activity = launch()
        startCall(activity)

        send(activity, "I go to school yesterday")
        assertNotNull("correction card", activity.findViewById<View>(R.id.cardCorrection))
        assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.cardCorrection).visibility)
        assertTrue(activity.repeatTrackerForTest.isActive)
        assertEquals(1, activity.callTurnIndexForTest)

        // First correct repeat: one more time, still in practice.
        send(activity, "I went to school yesterday.")
        assertTrue(activity.repeatTrackerForTest.isActive)
        assertEquals(1, activity.repeatTrackerForTest.successes)
        assertTrue(activity.lastTutorEnglishForTest.contains("One more time"))
        assertEquals(1, activity.callTurnIndexForTest)

        // Second correct repeat: praise + immediately the next conversation question.
        send(activity, "I went to school yesterday.")
        assertFalse("practice ends after two correct repeats", activity.repeatTrackerForTest.isActive)
        assertEquals(View.GONE, activity.findViewById<View>(R.id.tvRepeatBadge).visibility)
        val expected = "Awesome! You said it twice perfectly! ${offlineQuestion(activity, 0)}"
        assertEquals(expected, activity.lastTutorEnglishForTest)
        assertEquals(expected, activity.findViewById<TextView>(R.id.tvTutorLine).text.toString())
        assertFalse("continuation is a regular tutor turn again", activity.lastTutorLineForceEnglishForTest)
        // No extra child turn was sent automatically (manual Send is respected).
        assertEquals(1, activity.callTurnIndexForTest)
        assertFalse(activity.findViewById<MaterialButton>(R.id.btnSend).isEnabled)

        // The next child answer continues the normal flow from the following prompt.
        send(activity, "I like apples")
        assertEquals(2, activity.callTurnIndexForTest)
        assertTrue(activity.lastTutorEnglishForTest.contains(offlineQuestion(activity, 1)))
        activity.finish()
    }

    @Test
    fun autoMicOn_startsAfterContinuationSpeech_off_doesNot() {
        val activity = launch()
        startCall(activity)
        send(activity, "I go to school yesterday")
        send(activity, "I went to school yesterday.")
        send(activity, "I went to school yesterday.")
        assertTrue(activity.lastTutorEnglishForTest.contains(offlineQuestion(activity, 0)))

        activity.applyMicStateForTest(MicState.SPEAKING)
        val before = activity.autoMicStartAttempts
        activity.onTutorSpeechFinishedForTest()
        assertEquals("auto mic ON starts listening after the continuation line", before + 1, activity.autoMicStartAttempts)

        AppPrefs(activity).autoMicOnStart = false
        activity.applyMicStateForTest(MicState.SPEAKING)
        val offBefore = activity.autoMicStartAttempts
        activity.onTutorSpeechFinishedForTest()
        assertEquals("auto mic OFF does not start listening", offBefore, activity.autoMicStartAttempts)
        activity.finish()
    }

    @Test
    fun englishTextOff_correctionStaysEnglishAndContinuationFollowsToggle() {
        AppPrefs(ApplicationProvider.getApplicationContext()).showEnglishText = false
        val activity = launch()
        startCall(activity)
        val hint = activity.getString(R.string.call_listen_only_hint)
        // v1.2.1: every tutor line is its own bubble, so the newest one is looked up each time.
        fun newestTutorLine(): String =
            activity.findViewById<TextView>(R.id.tvTutorLine).text.toString()

        send(activity, "I go to school yesterday")
        assertTrue("correction guidance stays English", activity.lastTutorLineForceEnglishForTest)
        assertTrue(newestTutorLine() != hint)

        send(activity, "I went to school yesterday.")
        assertTrue("first repeat feedback stays English", activity.lastTutorLineForceEnglishForTest)
        assertTrue(newestTutorLine() != hint)

        send(activity, "I went to school yesterday.")
        assertFalse("after practice the normal English-text toggle applies", activity.lastTutorLineForceEnglishForTest)
        assertEquals(hint, newestTutorLine())
        assertTrue("next question is still spoken/stored", activity.lastTutorEnglishForTest.contains(offlineQuestion(activity, 0)))
        activity.finish()
    }

    @Test
    fun aiMode_twoRepeatsComplete_asksAiOnceForNextTurn() {
        val fake = FakeTutorAi()
        val activity = launch()
        activity.orchestratorOverrideForTest = ConversationOrchestrator(ai = fake)
        startCall(activity)

        send(activity, "I go to school yesterday")
        assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.cardCorrection).visibility)
        assertTrue(activity.repeatTrackerForTest.isActive)
        assertEquals(1, fake.turnCalls)

        send(activity, "I went to school yesterday.")
        assertEquals("no AI request while practice is still active", 1, fake.turnCalls)
        assertTrue(activity.repeatTrackerForTest.isActive)

        send(activity, "I went to school yesterday.")
        assertFalse(activity.repeatTrackerForTest.isActive)
        assertEquals("one AI request for the next turn, no duplicate", 2, fake.turnCalls)
        assertTrue("continuation rule sent: ${fake.continuationPrompt}", fake.continuationPrompt.contains("twice correctly"))
        assertTrue(fake.continuationPrompt.contains("next question"))
        assertEquals("I went to school yesterday.", fake.continuationChildText)
        assertTrue("history includes the child's repeat attempt", fake.historySizeAtContinuation >= 2)

        val expected = "Awesome! You said it twice perfectly! Fantastic! Now, what is your favorite subject?"
        assertEquals(expected, activity.lastTutorEnglishForTest)
        assertEquals(1, activity.callTurnIndexForTest)
        assertFalse(activity.repeatTrackerForTest.isActive)
        activity.finish()
    }

    @Test
    fun aiMode_continuationFailure_fallsBackToOfflineNextQuestion() {
        val fake = FakeTutorAi()
        fake.failContinuation = true
        val activity = launch()
        activity.orchestratorOverrideForTest = ConversationOrchestrator(ai = fake)
        startCall(activity)

        send(activity, "I go to school yesterday")
        send(activity, "I went to school yesterday.")
        send(activity, "I went to school yesterday.")

        assertEquals("the continuation was requested exactly once", 2, fake.turnCalls)
        assertEquals(
            "Awesome! You said it twice perfectly! ${offlineQuestion(activity, 0)}",
            activity.lastTutorEnglishForTest
        )
        assertFalse(activity.repeatTrackerForTest.isActive)
        activity.finish()
    }
}
