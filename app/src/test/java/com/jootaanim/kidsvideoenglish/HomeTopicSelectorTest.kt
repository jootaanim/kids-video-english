package com.jootaanim.kidsvideoenglish

import android.content.Context
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.Spinner
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.jootaanim.kidsvideoenglish.data.AppPrefs
import com.jootaanim.kidsvideoenglish.engine.AgeGroup
import com.jootaanim.kidsvideoenglish.engine.EnglishLevel
import com.jootaanim.kidsvideoenglish.engine.TopicCatalog
import com.jootaanim.kidsvideoenglish.engine.TopicId
import com.jootaanim.kidsvideoenglish.engine.TopicTranslator
import com.jootaanim.kidsvideoenglish.engine.TutorId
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

/**
 * v1.2.2 home screen and topic picker:
 * 1) the custom topic input stays on Home,
 * 2) "오늘의 친구를 선택해 보세요" and "오늘의 주제를 선택해 보세요" open one-screen popups,
 * 3) the topic popup shows every basic topic of [TopicCatalog] (35) in one wrapping grid —
 *    the old two-tier "category → sub-topic(situation)" structure is completely gone.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-rKR-w411dp-h914dp-xxhdpi")
class HomeTopicSelectorTest {

    @Before
    fun clearPrefs() {
        val context: Context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences(AppPrefs.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private val controllers = mutableListOf<org.robolectric.android.controller.ActivityController<MainActivity>>()

    private fun launch(): MainActivity {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        controllers += controller
        return controller.get()
    }

    @org.junit.After
    fun tearDown() {
        controllers.forEach { runCatching { it.pause().stop().destroy() } }
        controllers.clear()
    }

    private fun hasHangul(text: String) = text.any { it in '\uAC00'..'\uD7A3' }

    private fun projectRoot(): java.io.File {
        val prop = System.getProperty("project.root")
        if (!prop.isNullOrBlank()) {
            val f = java.io.File(prop)
            if (f.isDirectory) return f
        }
        return java.io.File(System.getProperty("user.dir") ?: ".")
    }

    private fun preOrder(root: View): List<View> {
        val out = ArrayList<View>()
        fun walk(v: View) {
            out.add(v)
            if (v is ViewGroup) for (i in 0 until v.childCount) walk(v.getChildAt(i))
        }
        walk(root)
        return out
    }

    private fun chipTexts(group: ChipGroup): List<String> =
        (0 until group.childCount).map { (group.getChildAt(it) as Chip).text.toString() }

    private fun topicsOf(activity: MainActivity): ChipGroup =
        activity.topicPickerContentForTest.findViewById(R.id.chipGroupTopics)

    // ---------------------------------------------------------------------
    // Layout: no horizontal rows, popup buttons instead
    // ---------------------------------------------------------------------

    @Test
    fun homeHasNoHorizontalScrollingAndUsesPickerRows() {
        val activity = launch()
        val home = activity.findViewById<View>(R.id.screenHome)
        val horizontal = preOrder(home).filterIsInstance<HorizontalScrollView>()
        assertTrue("Home must not scroll sideways: $horizontal", horizontal.isEmpty())

        val order = preOrder(home)
        val customIdx = order.indexOfFirst { it.id == R.id.etCustomTopic }
        val topicPickerIdx = order.indexOfFirst { it.id == R.id.cardTopicPicker }
        val friendPickerIdx = order.indexOfFirst { it.id == R.id.cardFriendPicker }
        val engineTitleIdx = order.indexOfFirst { it.id == R.id.tvEngineSection }
        val engineStatusIdx = order.indexOfFirst { it.id == R.id.tvEngineStatus }
        assertTrue("custom input exists in Home", customIdx >= 0)
        assertTrue("topic picker row exists in Home", topicPickerIdx >= 0)
        assertTrue("friend picker row exists in Home", friendPickerIdx >= 0)
        assertTrue("custom input sits above the topic picker", customIdx < topicPickerIdx)
        assertTrue("engine title sits above the engine status", engineTitleIdx in 0 until engineStatusIdx)

        val etCustom = activity.findViewById<EditText>(R.id.etCustomTopic)
        assertTrue(
            "hint should invite a Korean or English topic: ${etCustom.hint}",
            etCustom.hint.toString().contains("눈썰매")
        )
        assertEquals(View.GONE, activity.findViewById<View>(R.id.tvTopicPreview).visibility)

        // Chips are only inside the popup, never on the home screen itself.
        assertNull("topic chips must not be on Home", findViewByIdIn(home, R.id.chipGroupTopics))
        // v1.2.2: the old two-tier category/sub-topic (situation) views are gone from the layout.
        val dialogXml = java.io.File(projectRoot(), "app/src/main/res/layout/dialog_topic_picker.xml").readText()
        assertFalse("old category chip group is gone", dialogXml.contains("chipGroupCategories"))
        assertFalse("old situation chip group is gone", dialogXml.contains("chipGroupSituations"))
    }

    @Test
    fun homeShowsPastelHeroCtaAndThreeTabBarWithoutContactIcon() {
        val activity = launch()
        val hero = activity.findViewById<TextView>(R.id.tvHeroFriend)
        assertEquals("오늘의 친구 · Emma", hero.text.toString())
        assertTrue(activity.findViewById<TextView>(R.id.tvHeroSubtitle).text.toString().contains("Emma"))
        assertEquals("대화 시작하기!", activity.findViewById<TextView>(R.id.btnStart).text.toString())
        assertNotNull(activity.findViewById<View>(R.id.tvKidPill))
        assertEquals("우리 아이", activity.findViewById<TextView>(R.id.tvKidPill).text.toString())
        assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.tabHome).visibility)
        assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.tabReview).visibility)
        assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.tabSettings).visibility)
        assertEquals(
            "오늘의 친구를 선택해 보세요",
            activity.findViewById<TextView>(R.id.tvFriendPickerCta).text.toString()
        )
        assertEquals(
            "오늘의 주제를 선택해 보세요",
            activity.findViewById<TextView>(R.id.tvTopicPickerCta).text.toString()
        )
        assertEquals("지금 친구 · Emma", activity.findViewById<TextView>(R.id.tvFriendPickerValue).text.toString())
        // v1.2.2: the first basic topic is selected by default.
        assertEquals(
            "지금 주제 · 🙋 자기소개",
            activity.findViewById<TextView>(R.id.tvTopicPickerValue).text.toString()
        )
    }

    @Test
    fun selectingTutorUpdatesHeroCardAndPersists() {
        val activity = launch()
        activity.tutorCardForTest(TutorId.LEO)!!.performClick()
        idle()
        assertEquals("오늘의 친구 · Leo", activity.findViewById<TextView>(R.id.tvHeroFriend).text.toString())
        assertTrue(activity.findViewById<TextView>(R.id.tvHeroSubtitle).text.toString().contains("Leo"))
        assertEquals(TutorId.LEO, SettingsRepository(activity).selectedTutor())
        assertEquals("지금 친구 · Leo", activity.findViewById<TextView>(R.id.tvFriendPickerValue).text.toString())
    }

    // ---------------------------------------------------------------------
    // Friend popup: all 8 friends on one screen
    // ---------------------------------------------------------------------

    @Test
    fun friendPickerOpensOneScreenWithAllEightFriends() {
        val activity = launch()
        activity.findViewById<View>(R.id.cardFriendPicker).performClick()
        idle()
        assertTrue("friend popup is showing", activity.isFriendPickerShowing())

        val grid = activity.tutorGridForTest()
        assertNotNull(grid)
        assertEquals("4 rows of 2 friends, no sideways scrolling", 4, grid!!.childCount)
        val cards = TutorId.entries.map { activity.tutorCardForTest(it) }
        assertTrue("all 8 friends are laid out at once", cards.all { it != null })
        val horizontal = preOrder(activity.friendPickerContentForTest).filterIsInstance<HorizontalScrollView>()
        assertTrue("friend popup must not scroll sideways", horizontal.isEmpty())

        activity.tutorCardForTest(TutorId.MOMO)!!.performClick()
        idle()
        assertEquals(TutorId.MOMO, SettingsRepository(activity).selectedTutor())
        assertFalse("picking a friend closes the popup", activity.isFriendPickerShowing())
        assertEquals("오늘의 친구 · Momo", activity.findViewById<TextView>(R.id.tvHeroFriend).text.toString())
    }

    @Test
    fun pickersCanBeOpenedAgainAndAgain() {
        val activity = launch()
        repeat(3) {
            activity.findViewById<View>(R.id.cardFriendPicker).performClick()
            idle()
            assertTrue("friend popup opens on attempt $it", activity.isFriendPickerShowing())
            activity.closePickersForTest()
            idle()
            activity.findViewById<View>(R.id.cardTopicPicker).performClick()
            idle()
            assertTrue("topic popup opens on attempt $it", activity.isTopicPickerShowing())
            activity.closePickersForTest()
            idle()
        }
        // The popup content is reused, so it must not crash with "child already has a parent".
        assertEquals(TopicCatalog.all.size, topicsOf(activity).childCount)
    }

    // ---------------------------------------------------------------------
    // Topic popup: every basic topic on one screen, no sub-topic step
    // ---------------------------------------------------------------------

    @Test
    fun topicPickerShowsManyBasicTopicsWithNoSubTopics() {
        val activity = launch()
        activity.findViewById<View>(R.id.cardTopicPicker).performClick()
        idle()
        assertTrue("topic popup is showing", activity.isTopicPickerShowing())

        val topics = topicsOf(activity)
        assertEquals("all 35 basic topics are in the picker", 35, topics.childCount)
        assertTrue("at least 20~24 basic topics", topics.childCount >= 24)
        assertFalse("topics wrap onto several lines", topics.isSingleLine)

        val labels = chipTexts(topics)
        for (expected in listOf("자기소개", "학교 생활", "가족", "음식", "동물 친구", "눈썰매·겨울놀이", "바다·여름방학", "공룡", "음악·춤", "쇼핑·마트", "병원·건강", "교통수단", "요리·베이킹", "로봇·과학", "그림·만들기", "자연·곤충")) {
            assertTrue("missing basic topic $expected in $labels", labels.any { it.contains(expected) })
        }
        assertTrue("first basic topic (자기소개) is selected by default", (topics.getChildAt(0) as Chip).isChecked)

        // No sub-topic (old situation) labels show up anywhere in the popup.
        val allTexts = preOrder(activity.topicPickerContentForTest).filterIsInstance<TextView>().map { it.text.toString() }
        assertFalse("old sub-topics are gone: $allTexts", allTexts.any { it.contains("눈썰매 타기") || it.contains("피자·떡볶이") })

        val horizontal = preOrder(activity.topicPickerContentForTest).filterIsInstance<HorizontalScrollView>()
        assertTrue("topic popup must not scroll sideways", horizontal.isEmpty())
    }

    @Test
    fun tappingABasicTopicSelectsItUpdatesHomeAndStartsCallWithThatTopic() {
        val activity = launch()
        activity.findViewById<View>(R.id.cardTopicPicker).performClick()
        idle()
        val foodChip = activity.topicChipForTest(TopicId.FOOD)
        assertNotNull("food chip is in the picker", foodChip)
        foodChip!!.performClick()
        idle()
        assertTrue("tapped topic is highlighted", activity.topicChipForTest(TopicId.FOOD)!!.isChecked)
        assertEquals(TopicId.FOOD, SettingsRepository(activity).selectedTopic())
        assertFalse("the popup closes after choosing", activity.isTopicPickerShowing())
        assertEquals(
            "지금 주제 · 🍕 음식",
            activity.findViewById<TextView>(R.id.tvTopicPickerValue).text.toString()
        )

        activity.findViewById<View>(R.id.btnStart).performClick()
        idle()
        assertEquals("🍕 음식", activity.findViewById<TextView>(R.id.tvCallTopic).text.toString())
        val line = activity.findViewById<TextView>(R.id.tvTutorLine).text.toString()
        assertTrue("tutor greets with the English script of the chosen topic: $line", line.contains("Hi! I'm Emma."))
        assertTrue("food opening asks about the topic: $line", line.contains("?"))
        assertFalse("no Hangul in the English tutor line: $line", hasHangul(line))
    }

    @Test
    fun dinosaurTopicStartsAnOfflineConversationWithoutRepeatingOldSituations() {
        val activity = launch()
        activity.findViewById<View>(R.id.cardTopicPicker).performClick()
        idle()
        activity.topicChipForTest(TopicId.DINOSAURS)!!.performClick()
        idle()
        assertEquals("지금 주제 · 🦕 공룡", activity.findViewById<TextView>(R.id.tvTopicPickerValue).text.toString())

        activity.findViewById<View>(R.id.btnStart).performClick()
        idle()
        assertEquals("🦕 공룡", activity.findViewById<TextView>(R.id.tvCallTopic).text.toString())
        val line = activity.findViewById<TextView>(R.id.tvTutorLine).text.toString()
        assertTrue("dinosaur opening: $line", line.contains("Let's talk about dinosaurs") && line.contains("favorite dinosaur"))
    }

    // ---------------------------------------------------------------------
    // Custom input: Korean → English preview, overrides the chosen topic, no Hangul in call
    // ---------------------------------------------------------------------

    @Test
    fun typingKoreanTopicShowsConvertedEnglishPreviewAndOverridesTopic() {
        val activity = launch()
        activity.findViewById<View>(R.id.cardTopicPicker).performClick()
        idle()
        val dinoChip = activity.topicChipForTest(TopicId.DINOSAURS)!!
        dinoChip.performClick()
        idle()
        // Re-open to check the highlight on a chosen basic topic.
        activity.findViewById<View>(R.id.cardTopicPicker).performClick()
        idle()
        assertTrue(activity.topicChipForTest(TopicId.DINOSAURS)!!.isChecked)
        activity.closePickersForTest()
        idle()

        val etCustom = activity.findViewById<EditText>(R.id.etCustomTopic)
        etCustom.setText("눈썰매")
        idle()
        val preview = activity.findViewById<TextView>(R.id.tvTopicPreview)
        assertEquals(View.VISIBLE, preview.visibility)
        assertEquals("→ sledding", preview.text.toString())
        assertFalse("typing a custom topic clears the topic highlight", activity.topicChipForTest(TopicId.DINOSAURS)!!.isChecked)
        assertEquals("눈썰매", AppPrefs(activity).customTopic)
        assertEquals(
            "지금 주제 · 눈썰매 → sledding",
            activity.findViewById<TextView>(R.id.tvTopicPickerValue).text.toString()
        )

        activity.findViewById<View>(R.id.btnStart).performClick()
        idle()
        assertEquals("Sledding", activity.findViewById<TextView>(R.id.tvCallTopic).text.toString())
        val line = activity.findViewById<TextView>(R.id.tvTutorLine).text.toString()
        assertTrue("tutor says sledding in English: $line", line.contains("Today let's talk about sledding!"))
        assertFalse("raw Hangul topic must never appear: $line", line.contains("눈썰매"))
        assertFalse("English line should have no Hangul at all: $line", hasHangul(line))
        assertEquals(View.GONE, activity.findViewById<View>(R.id.tvTutorLineKo).visibility)
    }

    @Test
    fun tappingABasicTopicClearsCustomTopicAndPreview() {
        val activity = launch()
        val etCustom = activity.findViewById<EditText>(R.id.etCustomTopic)
        etCustom.setText("공룡")
        idle()
        assertEquals("→ dinosaurs", activity.findViewById<TextView>(R.id.tvTopicPreview).text.toString())

        activity.findViewById<View>(R.id.cardTopicPicker).performClick()
        idle()
        activity.topicChipForTest(TopicId.ANIMALS)!!.performClick()
        idle()
        assertEquals("", activity.findViewById<EditText>(R.id.etCustomTopic).text.toString())
        assertEquals("", AppPrefs(activity).customTopic)
        assertEquals(View.GONE, activity.findViewById<View>(R.id.tvTopicPreview).visibility)
        assertEquals(TopicId.ANIMALS, SettingsRepository(activity).selectedTopic())
    }

    @Test
    fun unknownKoreanTopicNeverLeaksHangulIntoTheCall() {
        val activity = launch()
        activity.findViewById<EditText>(R.id.etCustomTopic).setText("블루베리스무디")
        idle()
        val preview = activity.findViewById<TextView>(R.id.tvTopicPreview).text.toString()
        assertTrue("fallback preview: $preview", preview.contains("something fun"))

        activity.findViewById<View>(R.id.btnStart).performClick()
        idle()
        val line = activity.findViewById<TextView>(R.id.tvTutorLine).text.toString()
        assertTrue("fallback English topic is used: $line", line.contains("something fun"))
        assertFalse("unknown Hangul topic must not appear: $line", line.contains("블루베리스무디"))
        assertFalse("English line must be Hangul-free: $line", hasHangul(line))
    }

    // ---------------------------------------------------------------------
    // Name / Age / Level in Settings; kid pill + hero stay in sync
    // ---------------------------------------------------------------------

    @Test
    fun settingsTopHasNameAgeLevelAndKidPillMirrorsNameOnHome() {
        val activity = launch()
        activity.findViewById<View>(R.id.tabSettings).performClick()
        idle()

        val settingsOrder = preOrder(activity.findViewById(R.id.screenSettings))
        val nameIdx = settingsOrder.indexOfFirst { it.id == R.id.etChildName }
        val ageIdx = settingsOrder.indexOfFirst { it.id == R.id.spAgePicker }
        val levelIdx = settingsOrder.indexOfFirst { it.id == R.id.spLevelPicker }
        val reminderIdx = settingsOrder.indexOfFirst { it.id == R.id.cardReminder }
        assertTrue(nameIdx >= 0 && ageIdx >= 0 && levelIdx >= 0)
        assertTrue("name/age/level card is above the reminder card", nameIdx < reminderIdx && ageIdx < reminderIdx && levelIdx < reminderIdx)

        activity.findViewById<EditText>(R.id.etChildName).setText("은성")
        idle()
        assertEquals("은성", AppPrefs(activity).childName)

        // v1.2.3: age and level are dropdown boxes (Spinners) instead of multi-line chips.
        val ages = activity.findViewById<Spinner>(R.id.spAgePicker)
        assertEquals(4, ages.adapter.count)
        ages.setSelection(1) // 8~9세
        idle()
        assertEquals(AgeGroup.AGE_8_9, SettingsRepository(activity).selectedAgeGroup())

        val levels = activity.findViewById<Spinner>(R.id.spLevelPicker)
        assertEquals(3, levels.adapter.count)
        levels.setSelection(2) // Intermediate
        idle()
        assertEquals(EnglishLevel.INTERMEDIATE, SettingsRepository(activity).selectedLevel())

        activity.findViewById<View>(R.id.tabHome).performClick()
        idle()
        assertEquals("은성", activity.findViewById<TextView>(R.id.tvKidPill).text.toString())
        activity.findViewById<View>(R.id.btnStart).performClick()
        idle()
        val badge = activity.findViewById<TextView>(R.id.tvTutorBadge).text.toString()
        assertTrue("call badge reflects age/level: $badge", badge.contains("8~9세") && badge.contains("Intermediate"))
        val line = activity.findViewById<TextView>(R.id.tvTutorLine).text.toString()
        assertTrue("greeting uses the child name from Settings: $line", line.contains("Hi, 은성!"))
        // v1.2.2: with the name known, the self-introduction topic must not ask "What's your name?"
        assertFalse("name is never asked again: $line", line.contains("your name", ignoreCase = true) || line.contains("이름"))
    }

    @Test
    fun allTopicTitlesTranslateToEnglishAndEveryTopicIsAvailable() {
        assertEquals(35, TopicCatalog.all.size)
        for (meta in TopicCatalog.all) {
            assertTrue("emoji for ${meta.id}", meta.emoji.isNotBlank())
        }
        // The custom input dictionary stays intact for typical English phrases.
        assertEquals("sledding", TopicTranslator.toEnglish("눈썰매"))
        assertFalse(hasHangul(TopicTranslator.toEnglish("눈썰매")))
    }

    private fun findViewByIdIn(root: View, id: Int): View? {
        if (root.id == id) return root
        if (root is ViewGroup) {
            for (i in 0 until root.childCount) {
                findViewByIdIn(root.getChildAt(i), id)?.let { return it }
            }
        }
        return null
    }
}
