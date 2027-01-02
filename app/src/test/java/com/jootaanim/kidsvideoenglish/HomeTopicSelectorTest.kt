package com.jootaanim.kidsvideoenglish

import android.content.Context
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.jootaanim.kidsvideoenglish.data.AppPrefs
import com.jootaanim.kidsvideoenglish.engine.AgeGroup
import com.jootaanim.kidsvideoenglish.engine.EnglishLevel
import com.jootaanim.kidsvideoenglish.engine.TopicSituations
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
 * v1.2.1 home screen:
 * 1) the custom topic input stays on Home,
 * 2) "오늘의 친구를 선택해 보세요" and "오늘의 주제를 선택해 보세요" open one-screen popups instead of
 *    horizontal rows - nothing hides off the right edge any more,
 * 3) the topic popup holds all 8 categories plus the 4 situations of the selected one.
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

    private fun launch(): MainActivity =
        Robolectric.buildActivity(MainActivity::class.java).setup().get()

    private fun hasHangul(text: String) = text.any { it in '\uAC00'..'\uD7A3' }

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

    private fun chipByTextContains(group: ChipGroup, part: String): Chip =
        (0 until group.childCount).map { group.getChildAt(it) as Chip }
            .first { it.text.toString().contains(part) }

    private fun categoriesOf(activity: MainActivity): ChipGroup =
        activity.topicPickerContentForTest.findViewById(R.id.chipGroupCategories)

    private fun situationsOf(activity: MainActivity): ChipGroup =
        activity.topicPickerContentForTest.findViewById(R.id.chipGroupSituations)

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
        // The "대화 엔진" title sits directly above the engine status line.
        assertTrue("engine title sits above the engine status", engineTitleIdx in 0 until engineStatusIdx)

        val etCustom = activity.findViewById<EditText>(R.id.etCustomTopic)
        assertTrue(
            "hint should invite a Korean or English topic: ${etCustom.hint}",
            etCustom.hint.toString().contains("눈썰매")
        )
        assertEquals(View.GONE, activity.findViewById<View>(R.id.tvTopicPreview).visibility)

        // Chips are only inside the popup, never on the home screen itself.
        assertNull("category chips must not be on Home", findViewByIdIn(home, R.id.chipGroupCategories))
        assertNull("situation chips must not be on Home", findViewByIdIn(home, R.id.chipGroupSituations))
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
        // 3-tab bottom bar stays.
        assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.tabHome).visibility)
        assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.tabReview).visibility)
        assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.tabSettings).visibility)
        // The picker rows say what they do.
        assertEquals(
            "오늘의 친구를 선택해 보세요",
            activity.findViewById<TextView>(R.id.tvFriendPickerCta).text.toString()
        )
        assertEquals(
            "오늘의 주제를 선택해 보세요",
            activity.findViewById<TextView>(R.id.tvTopicPickerCta).text.toString()
        )
        assertEquals("지금 친구 · Emma", activity.findViewById<TextView>(R.id.tvFriendPickerValue).text.toString())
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

        // Tapping a friend selects it and closes the popup.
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
        assertEquals(8, categoriesOf(activity).childCount)
    }

    // ---------------------------------------------------------------------
    // Topic popup: 8 categories + 4 situations, all visible
    // ---------------------------------------------------------------------

    @Test
    fun topicPickerOpensWithEightCategoriesAndTheirSituations() {
        val activity = launch()
        activity.findViewById<View>(R.id.cardTopicPicker).performClick()
        idle()
        assertTrue("topic popup is showing", activity.isTopicPickerShowing())

        val categories = categoriesOf(activity)
        assertEquals(8, categories.childCount)
        val labels = chipTexts(categories)
        for (expected in listOf("놀이", "음식", "운동", "동물", "학교", "여행", "계절·날씨", "상상·게임")) {
            assertTrue("missing category $expected in $labels", labels.any { it.contains(expected) })
        }
        assertTrue("first category (놀이) is selected by default", (categories.getChildAt(0) as Chip).isChecked)
        // Wrapping chip group instead of a single sideways row.
        assertFalse("categories wrap onto several lines", categories.isSingleLine)

        val situations = situationsOf(activity)
        assertEquals(4, situations.childCount)
        val situationTexts = chipTexts(situations)
        assertTrue(situationTexts.contains("눈썰매 타기"))
        assertTrue(situationTexts.contains("레고 만들기"))
        assertTrue(situationTexts.contains("보드게임"))
        assertTrue(situationTexts.contains("놀이터 미끄럼틀"))

        val horizontal = preOrder(activity.topicPickerContentForTest).filterIsInstance<HorizontalScrollView>()
        assertTrue("topic popup must not scroll sideways", horizontal.isEmpty())
    }

    @Test
    fun tappingCategoryTabUpdatesDetailSituationsImmediately() {
        val activity = launch()
        activity.findViewById<View>(R.id.cardTopicPicker).performClick()
        idle()
        val categories = categoriesOf(activity)
        val situations = situationsOf(activity)

        chipByTextContains(categories, "음식").performClick()
        idle()
        assertEquals(4, situations.childCount)
        val food = chipTexts(situations)
        assertTrue("food situations: $food", food.contains("피자·떡볶이"))
        assertTrue(food.contains("아이스크림 고르기"))
        assertTrue(food.contains("학교 급식"))
        assertTrue(food.contains("생일 케이크"))
        assertFalse("old category situations must be gone: $food", food.contains("눈썰매 타기"))
        assertEquals("food", AppPrefs(activity).selectedCategoryId)

        chipByTextContains(categories, "상상·게임").performClick()
        idle()
        val imagination = chipTexts(situations)
        assertTrue(imagination.contains("마법 학교"))
        assertTrue(imagination.contains("우주 여행"))
        assertTrue(imagination.contains("마인크래프트·게임"))
        assertTrue(imagination.contains("슈퍼히어로"))
    }

    @Test
    fun selectingSituationHighlightsItUpdatesHomeAndStartsCallWithEnglishTopic() {
        val activity = launch()
        activity.findViewById<View>(R.id.cardTopicPicker).performClick()
        idle()
        chipByTextContains(categoriesOf(activity), "음식").performClick()
        idle()
        val pizzaChip = chipByTextContains(situationsOf(activity), "피자")
        pizzaChip.performClick()
        idle()
        assertTrue("tapped situation is highlighted", pizzaChip.isChecked)
        assertEquals("food_pizza", AppPrefs(activity).selectedSituation)
        assertFalse("the popup closes after choosing", activity.isTopicPickerShowing())
        assertEquals(
            "지금 주제 · 🍕 음식 · 피자·떡볶이",
            activity.findViewById<TextView>(R.id.tvTopicPickerValue).text.toString()
        )

        activity.findViewById<View>(R.id.btnStart).performClick()
        idle()
        assertEquals("Pizza & tteokbokki", activity.findViewById<TextView>(R.id.tvCallTopic).text.toString())
        val line = activity.findViewById<TextView>(R.id.tvTutorLine).text.toString()
        assertTrue("tutor greets with the situation topic in English: $line", line.contains("Today let's talk about pizza & tteokbokki!"))
        assertFalse("no Hangul in the English tutor line: $line", hasHangul(line))
    }

    // ---------------------------------------------------------------------
    // Custom input: Korean → English preview, overrides situation, no Hangul in call
    // ---------------------------------------------------------------------

    @Test
    fun typingKoreanTopicShowsConvertedEnglishPreviewAndOverridesSituation() {
        val activity = launch()
        val sleddingChip = activity.situationChipForTest("play_sledding")
        assertNotNull("play_sledding chip is built in the topic popup", sleddingChip)
        sleddingChip!!.performClick()
        idle()
        assertTrue(sleddingChip.isChecked)

        val etCustom = activity.findViewById<EditText>(R.id.etCustomTopic)
        etCustom.setText("눈썰매")
        idle()
        val preview = activity.findViewById<TextView>(R.id.tvTopicPreview)
        assertEquals(View.VISIBLE, preview.visibility)
        assertEquals("→ sledding", preview.text.toString())
        assertFalse("typing a custom topic clears the situation highlight", sleddingChip.isChecked)
        assertEquals("", AppPrefs(activity).selectedSituation)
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
        // Korean translation stays hidden during calls by default.
        assertEquals(View.GONE, activity.findViewById<View>(R.id.tvTutorLineKo).visibility)
    }

    @Test
    fun tappingSituationClearsCustomTopicAndPreview() {
        val activity = launch()
        val etCustom = activity.findViewById<EditText>(R.id.etCustomTopic)
        etCustom.setText("공룡")
        idle()
        assertEquals("→ dinosaurs", activity.findViewById<TextView>(R.id.tvTopicPreview).text.toString())

        activity.categoryChipForTest("animals")!!.performClick()
        idle()
        val dinoChip = activity.situationChipForTest("animals_dinosaurs")
        assertNotNull("dinosaur situation after switching to the animal category", dinoChip)
        dinoChip!!.performClick()
        idle()
        assertEquals("", activity.findViewById<EditText>(R.id.etCustomTopic).text.toString())
        assertEquals("", AppPrefs(activity).customTopic)
        assertEquals(View.GONE, activity.findViewById<View>(R.id.tvTopicPreview).visibility)
        assertEquals("animals_dinosaurs", AppPrefs(activity).selectedSituation)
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
        val ageIdx = settingsOrder.indexOfFirst { it.id == R.id.chipGroupAges }
        val levelIdx = settingsOrder.indexOfFirst { it.id == R.id.chipGroupLevels }
        val reminderIdx = settingsOrder.indexOfFirst { it.id == R.id.cardReminder }
        assertTrue(nameIdx >= 0 && ageIdx >= 0 && levelIdx >= 0)
        assertTrue("name/age/level card is at the top of Settings (before the reminder card)", nameIdx < reminderIdx && ageIdx < reminderIdx && levelIdx < reminderIdx)

        activity.findViewById<EditText>(R.id.etChildName).setText("은성")
        idle()
        assertEquals("은성", AppPrefs(activity).childName)

        val ages = activity.findViewById<ChipGroup>(R.id.chipGroupAges)
        assertEquals(4, ages.childCount)
        (ages.getChildAt(1) as Chip).performClick() // 8~9세
        idle()
        assertEquals(AgeGroup.AGE_8_9, SettingsRepository(activity).selectedAgeGroup())

        val levels = activity.findViewById<ChipGroup>(R.id.chipGroupLevels)
        assertEquals(3, levels.childCount)
        (levels.getChildAt(2) as Chip).performClick() // Intermediate
        idle()
        assertEquals(EnglishLevel.INTERMEDIATE, SettingsRepository(activity).selectedLevel())

        // Home header kid pill shows the name from Settings.
        activity.findViewById<View>(R.id.tabHome).performClick()
        idle()
        assertEquals("은성", activity.findViewById<TextView>(R.id.tvKidPill).text.toString())
        // A call started now carries the new profile.
        activity.findViewById<View>(R.id.btnStart).performClick()
        idle()
        val badge = activity.findViewById<TextView>(R.id.tvTutorBadge).text.toString()
        assertTrue("call badge reflects age/level: $badge", badge.contains("8~9세") && badge.contains("Intermediate"))
        val line = activity.findViewById<TextView>(R.id.tvTutorLine).text.toString()
        assertTrue("greeting uses the child name from Settings: $line", line.contains("Hi, 은성!"))
    }

    @Test
    fun allThirtyTwoSituationsTranslateToEnglishTopicPhrases() {
        assertEquals(32, TopicSituations.allSituations.size)
        for (situation in TopicSituations.allSituations) {
            assertEquals(situation.english, TopicTranslator.toEnglish(situation.labelKo))
            assertFalse(hasHangul(situation.english))
            assertNull(TopicTranslator.badgeText(situation.english))
        }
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
