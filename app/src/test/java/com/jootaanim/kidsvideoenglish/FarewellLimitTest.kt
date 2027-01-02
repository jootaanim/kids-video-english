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
import com.jootaanim.kidsvideoenglish.ai.CallContext
import com.jootaanim.kidsvideoenglish.ai.ChatTurn
import com.jootaanim.kidsvideoenglish.ai.ConnectionTestResult
import com.jootaanim.kidsvideoenglish.ai.ConversationAi
import com.jootaanim.kidsvideoenglish.ai.ConversationOrchestrator
import com.jootaanim.kidsvideoenglish.data.AppPrefs
import com.jootaanim.kidsvideoenglish.data.ReviewSentence
import com.jootaanim.kidsvideoenglish.engine.CorrectionEngine
import com.jootaanim.kidsvideoenglish.engine.EnglishLevel
import com.jootaanim.kidsvideoenglish.engine.FarewellPolicy
import com.jootaanim.kidsvideoenglish.engine.SmartContext
import com.jootaanim.kidsvideoenglish.engine.SmartConversationEngine
import com.jootaanim.kidsvideoenglish.engine.TopicId
import com.jootaanim.kidsvideoenglish.engine.TutorId
import com.jootaanim.kidsvideoenglish.security.SettingsRepository
import com.jootaanim.kidsvideoenglish.ui.MainActivity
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
 * v1.2.2 feedback: "아이가 인사를 하니 계속 마지막 인사를 주고받고 있어 / 마지막 인사는 2번까지만".
 * The goodbye exchange is capped at two in the offline engine, the AI prompt and the call screen;
 * after the second farewell the conversation ends with a clean "chat ended" card.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-rKR-w411dp-h914dp-xxhdpi")
class FarewellLimitTest {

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

    /** Waits for the quiet end-of-chat save (IO dispatcher) to finish. */
    private fun waitUntil(timeoutMs: Long = 4000, condition: () -> Boolean) {
        var waited = 0L
        while (!condition() && waited < timeoutMs) {
            shadowOf(Looper.getMainLooper()).idleFor(100, TimeUnit.MILLISECONDS)
            Thread.sleep(30)
            waited += 100
        }
    }

    // ---------------------------------------------------------------------
    // Pure policy
    // ---------------------------------------------------------------------

    @Test
    fun farewellDetectorRecognizesKidFarewells() {
        for (text in listOf(
            "bye", "Bye!", "goodbye", "Goodbye, Ella!", "see you", "See you next time.",
            "Have a wonderful day.", "have a great day!", "take care", "good night",
            "Good night!", "bye-bye", "잘 가", "안녕히 가세요", "또 만나"
        )) {
            assertTrue("farewell: $text", FarewellPolicy.isFarewell(text))
        }
        for (text in listOf(
            "high five", "I like apples.", "My name is Ella.", "What is your dog's name?",
            "I have to go to school.", "How old are you?"
        )) {
            assertFalse("not a farewell: $text", FarewellPolicy.isFarewell(text))
        }
    }

    @Test
    fun farewellCounterCapsAtTwoAndEndsTheConversation() {
        assertEquals(0, FarewellPolicy.nextFarewellCount(0, false, false))
        val first = FarewellPolicy.nextFarewellCount(0, true, false)
        assertEquals(1, first)
        assertFalse(FarewellPolicy.mustEndConversation(first))
        val second = FarewellPolicy.nextFarewellCount(first, true, false)
        assertEquals(2, second)
        assertTrue(FarewellPolicy.mustEndConversation(second))
        // Never goes above two even if a third goodbye somehow comes in.
        assertEquals(2, FarewellPolicy.nextFarewellCount(second, true, true))
    }

    @Test
    fun offlineEngineRepliesToOneShortGoodbyeWithTheName() {
        val smart = SmartConversationEngine()
        val reply = smart.reply(
            SmartContext(
                tutorId = TutorId.COCO,
                topicId = TopicId.SELF_INTRO,
                turnIndex = 3,
                childText = "See you next time.",
                correction = CorrectionEngine().correct("See you next time."),
                level = EnglishLevel.BEGINNER,
                childName = "Ella"
            )
        )
        assertEquals("Goodbye, Ella! Have a wonderful day!", reply.en)
        assertTrue(reply.ko.contains("Ella"))
    }

    // ---------------------------------------------------------------------
    // Call screen: offline
    // ---------------------------------------------------------------------

    @Test
    fun secondGoodbyeEndsTheConversationWithButtonsAndDisabledInput() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        AppPrefs(context).childName = "Ella"
        val activity = launch()
        startCall(activity)

        send(activity, "See you next time.")
        assertFalse("first goodbye keeps the chat open", activity.isConversationOverForTest)
        assertEquals(1, activity.callFarewellCountForTest)
        assertEquals("Goodbye, Ella! Have a wonderful day!", activity.lastTutorEnglishForTest)

        send(activity, "Have a wonderful day.")
        assertTrue("second goodbye ends the chat", activity.isConversationOverForTest)
        assertEquals(2, activity.callFarewellCountForTest)
        assertEquals("Goodbye, Ella! See you next time!", activity.lastTutorEnglishForTest)

        // End card with "start a new chat" and "see my review" is in the history.
        val ended = activity.findViewById<TextView>(R.id.tvConversationEnded)
        assertNotNull(ended)
        assertEquals(View.VISIBLE, ended.visibility)
        assertEquals("대화가 끝났어요", ended.text.toString())
        assertNotNull(activity.findViewById<View>(R.id.btnNewConversation))
        assertNotNull(activity.findViewById<View>(R.id.btnViewReview))
        assertTrue(activity.findViewById<MaterialButton>(R.id.btnNewConversation).text.toString().isNotBlank())

        // Input/mic/send are disabled so no third goodbye can loop.
        assertFalse(activity.findViewById<EditText>(R.id.etInput).isEnabled)
        assertFalse(activity.findViewById<MaterialButton>(R.id.btnSend).isEnabled)
        assertFalse(activity.findViewById<MaterialButton>(R.id.btnMic).isEnabled)
        assertEquals(2, activity.callTurnIndexForTest)

        // The session was saved quietly for the review.
        waitUntil { activity.endedSessionForTest != null }
        assertNotNull("ended session saved", activity.endedSessionForTest)
        assertEquals(2, activity.endedSessionForTest!!.sentences.size)
    }

    @Test
    fun newChatButtonStartsFreshStateAfterEnding() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        AppPrefs(context).childName = "Ella"
        val activity = launch()
        startCall(activity)
        send(activity, "bye")
        send(activity, "bye")
        assertTrue(activity.isConversationOverForTest)
        waitUntil { activity.endedSessionForTest != null }

        activity.findViewById<View>(R.id.btnNewConversation).performClick()
        idle()
        assertFalse("new chat clears the ended state", activity.isConversationOverForTest)
        assertEquals(0, activity.callFarewellCountForTest)
        assertTrue("input works again", activity.findViewById<EditText>(R.id.etInput).isEnabled)
        assertTrue("mic works again", activity.findViewById<MaterialButton>(R.id.btnMic).isEnabled)
        assertEquals(0, activity.callTurnIndexForTest)
        assertTrue("opening line is shown again", activity.lastTutorEnglishForTest.contains("Hi, Ella!"))
    }

    @Test
    fun seeReviewButtonOpensTheSavedReview() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        AppPrefs(context).childName = "Ella"
        val activity = launch()
        startCall(activity)
        send(activity, "See you.")
        send(activity, "Bye-bye.")
        waitUntil { activity.endedSessionForTest != null }
        activity.findViewById<View>(R.id.btnViewReview).performClick()
        idle()
        assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.screenReviewDetail).visibility)
    }

    // ---------------------------------------------------------------------
    // AI mode: a model that keeps saying goodbye is stopped at the second farewell
    // ---------------------------------------------------------------------

    private class GoodbyeLoopAi : ConversationAi {
        override val provider: AiProvider = AiProvider.GEMINI
        override val model: String = "gemini-3.5-flash-lite"
        var turnCalls = 0
        var lastPrompt = ""

        override suspend fun testConnection(): ConnectionTestResult = ConnectionTestResult(true, model)

        override suspend fun nextTurn(systemPrompt: String, history: List<ChatTurn>, childText: String): AiTurnResult {
            turnCalls++
            lastPrompt = systemPrompt
            return AiTurnResult(
                reply = "Yay! You are amazing, Ella! See you next time!",
                koreanMeaning = "신나! 엘라 정말 멋져! 다음에 또 만나!",
                needsCorrection = false,
                original = childText,
                corrected = childText,
                tipKo = "",
                correctedMeaningKo = ""
            )
        }

        override suspend fun summarize(systemPrompt: String, sentences: List<ReviewSentence>): AiSummaryResult =
            AiSummaryResult(overview = "", sentences = sentences)
    }

    @Test
    fun aiGoodbyeLoopIsStoppedAtTheSecondFarewell() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        AppPrefs(context).childName = "Ella"
        val ai = GoodbyeLoopAi()
        val activity = launch()
        activity.orchestratorOverrideForTest = ConversationOrchestrator(ai = ai)
        startCall(activity)

        // Turn 1: the model itself says "See you next time!" -> that counts as the first goodbye.
        send(activity, "high five")
        assertEquals(1, ai.turnCalls)
        assertEquals(1, activity.callFarewellCountForTest)
        assertFalse(activity.isConversationOverForTest)
        assertTrue("first goodbye from the tutor is shown", activity.lastTutorEnglishForTest.contains("See you next time"))

        // Turn 2: the child says goodbye again -> one short final goodbye, NO further AI call.
        send(activity, "See you next time.")
        assertEquals("no AI call for the closing goodbye", 1, ai.turnCalls)
        assertTrue(activity.isConversationOverForTest)
        assertEquals("Goodbye, Ella! See you next time!", activity.lastTutorEnglishForTest)
        assertFalse(activity.findViewById<EditText>(R.id.etInput).isEnabled)
        // The AI prompt always carries the two-goodbye rule.
        assertTrue(ai.lastPrompt.contains("Goodbyes are limited to at most two exchanges"))
    }

    @Test
    fun aiTutorCannotSayGoodbyeAThirdTime() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        AppPrefs(context).childName = "Ella"
        val ai = GoodbyeLoopAi()
        val activity = launch()
        activity.orchestratorOverrideForTest = ConversationOrchestrator(ai = ai)
        startCall(activity)

        // Two normal turns where the model ends both replies with a goodbye: capped at the 2nd.
        send(activity, "I like apples.")
        assertFalse(activity.isConversationOverForTest)
        send(activity, "I like bananas.")
        assertTrue("second tutor goodbye ends the chat", activity.isConversationOverForTest)
        assertEquals("Goodbye, Ella! See you next time!", activity.lastTutorEnglishForTest)
        assertEquals(2, ai.turnCalls)
    }
}
