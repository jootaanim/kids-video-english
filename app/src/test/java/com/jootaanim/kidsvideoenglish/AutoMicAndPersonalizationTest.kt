package com.jootaanim.kidsvideoenglish

import android.content.Context
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.switchmaterial.SwitchMaterial
import com.jootaanim.kidsvideoenglish.ai.AiPrompts
import com.jootaanim.kidsvideoenglish.ai.CallContext
import com.jootaanim.kidsvideoenglish.ai.ConversationOrchestrator
import com.jootaanim.kidsvideoenglish.data.AppPrefs
import com.jootaanim.kidsvideoenglish.engine.EnglishLevel
import com.jootaanim.kidsvideoenglish.engine.SmartConversationEngine
import com.jootaanim.kidsvideoenglish.engine.TopicId
import com.jootaanim.kidsvideoenglish.engine.TutorId
import com.jootaanim.kidsvideoenglish.security.SettingsRepository
import com.jootaanim.kidsvideoenglish.ui.MainActivity
import com.jootaanim.kidsvideoenglish.ui.MicState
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
import java.util.concurrent.TimeUnit

/**
 * v1.1.1: auto mic on start (default ON), custom topic, child name and the hidden level
 * description text on the home screen.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-rKR-w411dp-h914dp-xxhdpi")
class AutoMicAndPersonalizationTest {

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

    @Test
    fun autoMicIsOnByDefaultAndSettingsSwitchTogglesIt() {
        val context: Context = ApplicationProvider.getApplicationContext()
        assertTrue("autoMicOnStart must default to true", AppPrefs(context).autoMicOnStart)

        val activity = launch()
        activity.findViewById<View>(R.id.tabSettings).performClick()
        idle()
        val switch = activity.findViewById<SwitchMaterial>(R.id.switchAutoMic)
        assertTrue("Settings switch should be ON by default", switch.isChecked)

        switch.performClick()
        idle()
        assertFalse(switch.isChecked)
        assertFalse(AppPrefs(activity).autoMicOnStart)

        switch.performClick()
        idle()
        assertTrue(switch.isChecked)
        assertTrue(AppPrefs(activity).autoMicOnStart)
    }

    @Test
    fun autoMicStartsAfterTutorSpeaksWhenEnabledAndNotWhenDisabled() {
        val activity = launch()
        startCall(activity)
        activity.applyMicStateForTest(MicState.SPEAKING)
        val before = activity.autoMicStartAttempts
        // Simulates the tutor's TTS onDone callback for the first greeting.
        activity.onTutorSpeechFinishedForTest()
        assertEquals(before + 1, activity.autoMicStartAttempts)

        // Also starts again after a later tutor reply (every turn).
        activity.findViewById<EditText>(R.id.etInput).setText("Hello")
        activity.findViewById<MaterialButton>(R.id.btnSend).performClick()
        settle()
        val afterReply = activity.autoMicStartAttempts
        activity.applyMicStateForTest(MicState.IDLE)
        activity.onTutorSpeechFinishedForTest()
        assertEquals(afterReply + 1, activity.autoMicStartAttempts)

        // OFF: no automatic start.
        AppPrefs(activity).autoMicOnStart = false
        val offBefore = activity.autoMicStartAttempts
        activity.onTutorSpeechFinishedForTest()
        assertEquals(offBefore, activity.autoMicStartAttempts)
    }

    @Test
    fun autoMicDoesNotRestartAfterManualStopOrAfterCallEnds() {
        val activity = launch()
        startCall(activity)
        activity.applyMicStateForTest(MicState.LISTENING)
        // The child taps the mic to stop it manually for this turn.
        activity.findViewById<MaterialButton>(R.id.btnMic).performClick()
        idle()
        val stoppedBefore = activity.autoMicStartAttempts
        activity.onTutorSpeechFinishedForTest()
        assertEquals("A manually stopped turn must not auto-restart", stoppedBefore, activity.autoMicStartAttempts)

        // Ending the call also blocks auto start.
        val fresh = launch()
        startCall(fresh)
        fresh.findViewById<View>(R.id.btnEndCall).performClick()
        settle()
        val endBefore = fresh.autoMicStartAttempts
        fresh.onTutorSpeechFinishedForTest()
        assertEquals(endBefore, fresh.autoMicStartAttempts)
    }

    @Test
    fun prefsStoreChildNameAndCustomTopicTrimmedAndCapped() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val prefs = AppPrefs(context)
        assertEquals("", prefs.childName)
        assertEquals("", prefs.customTopic)

        prefs.childName = "  Eunsung  "
        assertEquals("Eunsung", AppPrefs(context).childName)
        prefs.childName = "abcdefghijklmnopqrstuvwxyz12345"
        assertEquals(AppPrefs.MAX_CHILD_NAME, AppPrefs(context).childName.length)

        prefs.customTopic = "  포켓몬  "
        assertEquals("포켓몬", AppPrefs(context).customTopic)
    }

    @Test
    fun openingGreetsChildByNameAndUsesCustomTopicOffline() {
        val smart = SmartConversationEngine()
        val named = smart.opening(TutorId.LEO, TopicId.ANIMALS, childName = "은성")
        assertTrue(named.en.startsWith("Hi, 은성! I'm Leo. So happy to see you today!"))
        assertTrue(named.en.trim().endsWith("?"))
        assertTrue(named.ko.contains("은성"))
        assertTrue(named.ko.contains("Leo"))

        val unnamed = smart.opening(TutorId.EMMA, TopicId.ANIMALS)
        assertTrue(unnamed.en.startsWith("Hi! I'm Emma."))

        val custom = smart.opening(TutorId.MOMO, TopicId.FREE_TALK, childName = "은성", customTopic = "포켓몬")
        assertTrue(custom.en.contains("Hi, 은성! I'm Momo."))
        // v1.2.0: a Korean custom topic is spoken in English, never as raw Hangul.
        assertTrue(custom.en.contains("Today let's talk about Pokémon!"))
        assertTrue(custom.en.contains("What do you like most about it?"))
        assertFalse("English line must not leak Hangul topic: ${custom.en}", custom.en.contains("포켓몬"))
        assertTrue(custom.ko.contains("포켓몬"))

        val sledding = smart.opening(TutorId.LEO, TopicId.FREE_TALK, childName = "은성", customTopic = "눈썰매")
        assertTrue(sledding.en.contains("Today let's talk about sledding!"))
        assertFalse("눈썰매 must never appear in the English line: ${sledding.en}", sledding.en.contains("눈썰매"))
    }

    @Test
    fun orchestratorPassesCustomTopicAndChildNameToPromptAndOpening() {
        val ctx = CallContext(
            tutorId = TutorId.MIA,
            topicId = TopicId.FREE_TALK,
            topicTitle = "포켓몬",
            ageGroup = com.jootaanim.kidsvideoenglish.engine.AgeGroup.AGE_8_9,
            level = EnglishLevel.BEGINNER,
            customTopic = "포켓몬",
            childName = "은성"
        )
        val orchestrator = ConversationOrchestrator()
        val opening = orchestrator.opening(ctx)
        assertTrue(opening.en.contains("Hi, 은성! I'm Mia."))
        assertTrue("Korean custom topic becomes English: ${opening.en}", opening.en.contains("Pokémon"))
        assertFalse("No raw Korean topic in English opening: ${opening.en}", opening.en.contains("포켓몬"))
        assertTrue(opening.ko.contains("포켓몬"))

        val prompt = orchestrator.tutorSystemPrompt(ctx)
        assertTrue(prompt.contains("The child's name is \"은성\"."))
        assertTrue("v1.2.2: the model is told the name is already known", prompt.contains("You already know their name"))
        assertTrue("v1.2.2: the model must never ask the name again", prompt.contains("NEVER ask their name"))
        assertTrue(prompt.contains("Today's topic is \"Pokémon\""))
        assertTrue(prompt.contains("the child's own chosen topic"))
        // v1.2.0: the AI is told to translate Korean topics and to answer in English only.
        assertTrue(prompt.contains("translate it into simple, natural kid-friendly English"))
        assertTrue(prompt.contains("Speak and write ONLY English"))

        // Without a child name the prompt has no name line (existing behaviour).
        val noName = AiPrompts.tutorSystemPrompt("Emma", TutorId.EMMA, "Animals", "animals")
        assertFalse(noName.contains("The child's name is"))
    }

    @Test
    fun homeInputsSaveAndStartCallShowsCustomTopicAndNameGreeting() {
        val activity = launch()
        // v1.2.0: the child's name now lives in Settings.
        activity.findViewById<View>(R.id.tabSettings).performClick()
        idle()
        val etChildName = activity.findViewById<EditText>(R.id.etChildName)
        activity.findViewById<View>(R.id.tabHome).performClick()
        idle()
        val etCustomTopic = activity.findViewById<EditText>(R.id.etCustomTopic)

        etChildName.setText("은성")
        etCustomTopic.setText("포켓몬")
        idle()
        assertEquals("은성", AppPrefs(activity).childName)
        assertEquals("포켓몬", AppPrefs(activity).customTopic)
        assertEquals("은성", activity.findViewById<TextView>(R.id.tvKidPill).text.toString())
        assertEquals("→ Pokémon", activity.topicPreviewTextForTest)

        startCall(activity)
        assertEquals("Pokémon", activity.findViewById<TextView>(R.id.tvCallTopic).text.toString())
        val tutorLine = activity.findViewById<TextView>(R.id.tvTutorLine).text.toString()
        assertTrue("Greeting should call the child by name", tutorLine.contains("Hi, 은성!"))
        assertTrue("Offline greeting should use the English custom topic", tutorLine.contains("Pokémon"))
        assertFalse("Raw Korean topic must never be spoken: $tutorLine", tutorLine.contains("포켓몬"))

        // Re-launch: both inputs are restored from AppPrefs.
        val reloaded = launch()
        assertEquals("은성", reloaded.findViewById<EditText>(R.id.etChildName).text.toString())
        assertEquals("포켓몬", reloaded.findViewById<EditText>(R.id.etCustomTopic).text.toString())

        // v1.2.2: choosing a basic topic clears the custom topic input.
        val topicChip = reloaded.topicChipForTest(TopicId.DINOSAURS)
        assertNotNull("dinosaur topic chip should be in the one-screen topic picker", topicChip)
        topicChip!!.performClick()
        idle()
        assertEquals("", AppPrefs(reloaded).customTopic)
        assertEquals("", reloaded.findViewById<EditText>(R.id.etCustomTopic).text.toString())
        assertEquals(TopicId.DINOSAURS, SettingsRepository(reloaded).selectedTopic())
    }

    @Test
    fun profileControlsLiveInSettingsNotOnHome() {
        val activity = launch()
        val home = activity.findViewById<View>(R.id.screenHome)
        val settings = activity.findViewById<View>(R.id.screenSettings)
        // v1.2.0: name, age and level were moved from Home to the top of Settings.
        assertNull("Name input must not be on Home", findById(home, R.id.etChildName))
        assertNull("Age dropdown must not be on Home", findById(home, R.id.spAgePicker))
        assertNull("Level dropdown must not be on Home", findById(home, R.id.spLevelPicker))
        assertNull("Level explanation must not be on Home", findById(home, R.id.tvLevelMeaning))
        assertNotNull(findById(settings, R.id.etChildName))
        assertNotNull(findById(settings, R.id.spAgePicker))
        assertNotNull(findById(settings, R.id.spLevelPicker))
        // v1.2.3: the multi-line chip rows and the repeated summary line are gone for good.
        assertEquals(4, activity.findViewById<Spinner>(R.id.spAgePicker).adapter.count)
        assertEquals(3, activity.findViewById<Spinner>(R.id.spLevelPicker).adapter.count)
    }

    private fun findById(root: View, id: Int): View? {
        if (root.id == id) return root
        if (root is ViewGroup) {
            for (i in 0 until root.childCount) {
                findById(root.getChildAt(i), id)?.let { return it }
            }
        }
        return null
    }
}
