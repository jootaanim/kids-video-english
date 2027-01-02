package com.jootaanim.kidsvideoenglish

import android.content.Context
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.Spinner
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.jootaanim.kidsvideoenglish.data.AppPrefs
import com.jootaanim.kidsvideoenglish.engine.AgeGroup
import com.jootaanim.kidsvideoenglish.engine.EnglishLevel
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
import java.io.File

/**
 * v1.2.3 feedback: "나이와 레벨 선택이 두줄로 되어있어서 디자인상 별로야 / 차라리 드롭다운 박스
 * 스타일이 낫겠어", "레벨 아래에 한 번 더 써 주는 부분은 없어도 될 것 같고", "이 내용을 설정에서
 * 해당 정보를 선택하는 부분에 넣어 줘".
 *
 * - Age / Level are two tidy dropdown boxes (Spinners) in the Settings child-info card.
 * - The repeated one-line summary is gone.
 * - A soft box inside the card explains what the chosen level and age really change.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-rKR-w411dp-h914dp-xxhdpi")
class SettingsProfileDropdownTest {

    @Before
    fun clearPrefs() {
        val context: Context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences(AppPrefs.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private fun launch(): MainActivity =
        Robolectric.buildActivity(MainActivity::class.java).setup().get()

    private fun openSettings(activity: MainActivity) {
        activity.findViewById<View>(R.id.tabSettings).performClick()
        idle()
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

    private fun spinnerLabels(spinner: Spinner): List<String> =
        (0 until spinner.adapter.count).map { spinner.adapter.getItem(it).toString() }

    private fun projectRoot(): File {
        val prop = System.getProperty("project.root")
        if (!prop.isNullOrBlank()) {
            val f = File(prop)
            if (f.isDirectory) return f
        }
        return File(System.getProperty("user.dir") ?: ".")
    }

    @Test
    fun ageAndLevelAreDropdownBoxesWithOnlyTheChoiceLabels() {
        val activity = launch()
        openSettings(activity)

        val card = activity.findViewById<View>(R.id.cardProfile)
        val age = activity.findViewById<Spinner>(R.id.spAgePicker)
        val level = activity.findViewById<Spinner>(R.id.spLevelPicker)
        assertNotNull("age dropdown box", activity.findViewById<View>(R.id.ageDropdownBox))
        assertNotNull("level dropdown box", activity.findViewById<View>(R.id.levelDropdownBox))
        assertTrue("age spinner lives in the child-info card", preOrder(card).contains(age))
        assertTrue("level spinner lives in the child-info card", preOrder(card).contains(level))

        // v1.2.3: the options are just the age / level names — no repeated "초등 고학년" sub-label.
        assertEquals(listOf("6~7세", "8~9세", "10~11세", "12~13세"), spinnerLabels(age))
        assertEquals(listOf("Starter", "Beginner", "Intermediate"), spinnerLabels(level))
        assertFalse("age option has no extra grade wording", spinnerLabels(age).any { it.contains("초등") || it.contains("유치") })

        // Defaults stay exactly as before: 10~11세 / Beginner.
        assertEquals(AgeGroup.entries.indexOf(AgeGroup.AGE_10_11), age.selectedItemPosition)
        assertEquals(EnglishLevel.entries.indexOf(EnglishLevel.BEGINNER), level.selectedItemPosition)
        assertEquals("10~11세", age.selectedItem.toString())
        assertEquals("Beginner", level.selectedItem.toString())

        // The old multi-line chips and the repeated summary view are gone from the layout.
        val xml = File(projectRoot(), "app/src/main/res/layout/screen_settings.xml").readText()
        assertFalse("chipGroupAges removed", xml.contains("chipGroupAges"))
        assertFalse("chipGroupLevels removed", xml.contains("chipGroupLevels"))
        assertFalse("tvProfileSummary removed", xml.contains("tvProfileSummary"))
        assertFalse("gray subtitle removed (rule 16)", xml.contains("tvProfileDesc"))
        assertTrue("dropdown box background", xml.contains("bg_dropdown_box"))
        assertTrue("explanation box background", xml.contains("bg_profile_info_box"))
        activity.finish()
    }

    @Test
    fun choosingFromTheDropdownsSavesTheChoiceAndTheExplanationFollows() {
        val activity = launch()
        openSettings(activity)

        val age = activity.findViewById<Spinner>(R.id.spAgePicker)
        val level = activity.findViewById<Spinner>(R.id.spLevelPicker)
        val meaning = activity.findViewById<TextView>(R.id.tvLevelMeaning)

        // Beginner is the default and its explanation is on screen right away.
        assertEquals(activity.getString(R.string.level_diff_beginner), meaning.text.toString())

        level.setSelection(0) // Starter
        idle()
        assertEquals(EnglishLevel.STARTER, SettingsRepository(activity).selectedLevel())
        assertEquals("Starter", level.selectedItem.toString())
        assertEquals(activity.getString(R.string.level_diff_starter), meaning.text.toString())
        val starterText = meaning.text.toString()

        level.setSelection(2) // Intermediate
        idle()
        assertEquals(EnglishLevel.INTERMEDIATE, SettingsRepository(activity).selectedLevel())
        assertEquals(activity.getString(R.string.level_diff_intermediate), meaning.text.toString())
        val intermediateText = meaning.text.toString()
        assertTrue("each level shows its own difference", starterText != intermediateText)

        age.setSelection(3) // 12~13세
        idle()
        assertEquals(AgeGroup.AGE_12_13, SettingsRepository(activity).selectedAgeGroup())
        assertEquals("12~13세", age.selectedItem.toString())
        // The age note is about how the age is used, not a repeated age label.
        val ageNote = activity.findViewById<TextView>(R.id.tvAgeNote).text.toString()
        assertEquals(activity.getString(R.string.age_diff_note), ageNote)
        activity.finish()

        // The choices come back from SettingsRepository on the next launch.
        val reloaded = launch()
        openSettings(reloaded)
        val age2 = reloaded.findViewById<Spinner>(R.id.spAgePicker)
        val level2 = reloaded.findViewById<Spinner>(R.id.spLevelPicker)
        assertEquals(3, age2.selectedItemPosition)
        assertEquals(2, level2.selectedItemPosition)
        assertEquals(intermediateText, reloaded.findViewById<TextView>(R.id.tvLevelMeaning).text.toString())
        reloaded.finish()
    }

    @Test
    fun explanationBoxSitsInsideTheCardBelowTheDropdownsAndNoSummaryIsRepeated() {
        val activity = launch()
        openSettings(activity)

        val card = activity.findViewById<View>(R.id.cardProfile)
        val order = preOrder(card)
        val levelIdx = order.indexOfFirst { it.id == R.id.spLevelPicker }
        val titleIdx = order.indexOfFirst { it.id == R.id.tvProfileDiffTitle }
        val meaningIdx = order.indexOfFirst { it.id == R.id.tvLevelMeaning }
        val noteIdx = order.indexOfFirst { it.id == R.id.tvAgeNote }
        assertTrue("explanation box is below the dropdowns", levelIdx >= 0 && levelIdx < titleIdx)
        assertTrue("level explanation inside the box", titleIdx < meaningIdx && meaningIdx < noteIdx)
        assertTrue("box sits inside the child-info card", preOrder(card).any { it.id == R.id.profileDiffBox })

        // No single line repeats the chosen age + level like the old summary line did.
        val texts = order.filterIsInstance<TextView>()
            .filter { it.visibility == View.VISIBLE }
            .map { it.text.toString() }
        assertFalse(
            "no repeated age+level summary line",
            texts.any { it.contains("10~11세") && it.contains("Beginner") }
        )
        assertFalse("no combined summary wording", texts.any { it.contains("초등 중학년") })

        // The explanation box says what changes, honestly for basic and AI mode.
        val boxTexts = preOrder(activity.findViewById(R.id.profileDiffBox)).filterIsInstance<TextView>()
            .map { it.text.toString() }
        assertTrue("box title", boxTexts.any { it.contains("이렇게 달라져요") })
        assertTrue("level line names both modes", boxTexts.any { it.contains("기본·AI 모드 모두") })
        assertTrue("age line names AI mode", boxTexts.any { it.contains("AI 모드") })
        assertTrue("age line says basic mode follows the level", boxTexts.any { it.contains("기본 대화 모드") && it.contains("레벨") })
        activity.finish()
    }

    @Test
    fun everyLevelHasItsOwnHonestExplanationInKorean() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val starter = ctx.getString(R.string.level_diff_starter)
        val beginner = ctx.getString(R.string.level_diff_beginner)
        val intermediate = ctx.getString(R.string.level_diff_intermediate)
        assertEquals(3, setOf(starter, beginner, intermediate).size)

        assertTrue("Starter: short 3~6-word sentences, one question, praise", starter.contains("3~6단어") && starter.contains("질문 1개씩") && starter.contains("칭찬"))
        assertTrue("Beginner: 1~2 everyday sentences up to 12 words", beginner.contains("1~2문장") && beginner.contains("12단어"))
        assertTrue("Intermediate: why / how did you feel", intermediate.contains("Why?") && intermediate.contains("How did you feel?"))
        for (text in listOf(starter, beginner, intermediate)) {
            assertTrue("level applies to both modes: $text", text.contains("기본·AI 모드 모두"))
        }
        val ageNote = ctx.getString(R.string.age_diff_note)
        assertTrue("age applies in AI mode with a key", ageNote.contains("AI 모드") && ageNote.contains("API 키"))
        assertTrue("basic mode script is chosen by level", ageNote.contains("레벨"))
    }
}
