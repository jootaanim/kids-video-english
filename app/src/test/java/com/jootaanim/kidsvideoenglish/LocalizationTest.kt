package com.jootaanim.kidsvideoenglish

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * v1.1.0: all 10 locale files stay in sync, contain the 24 topic titles, the new age/level,
 * mic, live caption and reminder strings, and the updated API key / Gemini model hints.
 */
class LocalizationTest {

    private val locales = listOf(
        "values", "values-ko", "values-ja", "values-zh-rTW", "values-es",
        "values-pt-rBR", "values-de", "values-fr", "values-in", "values-vi"
    )

    private val stringRegex = Regex("<string name=\"([^\"]+)\">(.*?)</string>")

    private fun projectRoot(): File {
        val prop = System.getProperty("project.root")
        if (!prop.isNullOrBlank()) {
            val f = File(prop)
            if (f.isDirectory) return f
        }
        var dir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        repeat(4) {
            if (File(dir, "settings.gradle.kts").isFile) return dir
            dir = dir.parentFile ?: return@repeat
        }
        return File(System.getProperty("user.dir") ?: ".").absoluteFile
    }

    private fun stringsOf(locale: String): Map<String, String> {
        val file = File(projectRoot(), "app/src/main/res/$locale/strings.xml")
        assertTrue("Missing ${file.path}", file.isFile)
        val text = file.readText(Charsets.UTF_8)
        return stringRegex.findAll(text).associate { m -> m.groupValues[1] to m.groupValues[2] }
    }

    @Test
    fun allTenLocalesHaveTheSameKeysAndNoBlankTranslations() {
        val base = stringsOf("values")
        assertTrue("Expected 150+ strings, got ${base.size}", base.size >= 150)
        for (locale in locales) {
            val strings = stringsOf(locale)
            assertEquals("$locale key set differs from values", base.keys, strings.keys)
            for ((k, v) in strings) {
                assertTrue("$locale has blank value for $k", v.isNotBlank())
            }
        }
    }

    @Test
    fun v121WordingHasNoPaidUpgradeFeeling() {
        // Korean: the built-in engine is the "기본 대화 모드", never the "무료 모드".
        val ko = stringsOf("values-ko")
        assertEquals("지금은 기본 대화 모드로 대화해요", ko.getValue("home_engine_builtin"))
        assertEquals("기본 대화 모드", ko.getValue("settings_provider_builtin"))
        for (key in listOf("home_engine_builtin", "settings_provider_builtin", "settings_engine_desc", "settings_builtin_selected", "call_ai_fallback")) {
            assertTrue("${key} must not say 무료: ${ko.getValue(key)}", !ko.getValue(key).contains("무료"))
        }
        for (locale in locales) {
            val strings = stringsOf(locale)
            for (key in listOf("home_engine_builtin", "settings_provider_builtin", "settings_builtin_selected")) {
                assertTrue("$locale $key must not say free: ${strings.getValue(key)}",
                    !strings.getValue(key).contains("free", ignoreCase = true) &&
                        !strings.getValue(key).contains("gratuit", ignoreCase = true) &&
                        !strings.getValue(key).contains("kostenlos", ignoreCase = true) &&
                        !strings.getValue(key).contains("gratis", ignoreCase = true) &&
                        !strings.getValue(key).contains("無料") &&
                        !strings.getValue(key).contains("免費") &&
                        !strings.getValue(key).contains("miễn phí", ignoreCase = true)
                )
            }
        }
        // The factual Gemini free-tier note keeps the word "free" on purpose.
        assertTrue(stringsOf("values").getValue("api_guide_gemini_body").contains("Free tier"))
    }

    @Test
    fun allTopicTitlesExistInEveryLocale() {
        val topicKeys = com.jootaanim.kidsvideoenglish.engine.TopicId.entries.map { "topic_${it.key}" }
        // TopicId keys match string resource suffixes except the enum key is already snake_case.
        assertEquals(35, topicKeys.size)
        for (locale in locales) {
            val strings = stringsOf(locale)
            for (key in topicKeys) {
                assertTrue("$locale missing $key", strings.containsKey(key))
                assertTrue("$locale empty $key", strings.getValue(key).isNotBlank())
            }
        }
        // Korean titles are actually translated (not English leftovers).
        val ko = stringsOf("values-ko")
        assertTrue(ko.getValue("topic_animals").contains("동물"))
        assertTrue(ko.getValue("topic_mini_debate").contains("의견"))
    }

    @Test
    fun newFeatureStringsAndKeyHintsArePresentEverywhere() {
        val required = listOf(
            "home_profile_section", "age_6_7", "age_8_9", "age_10_11", "age_12_13",
            "level_starter", "level_beginner", "level_intermediate",
            // v1.2.3: dropdown boxes + explanation box replace the repeated summary line
            "settings_profile_diff_title", "level_diff_starter", "level_diff_beginner",
            "level_diff_intermediate", "age_diff_note",
            "home_topic_count_recommended",
            "home_topics_show_all", "home_topics_show_less",
            "call_mic_idle_badge", "call_mic_listening_badge", "call_mic_thinking_badge",
            "call_mic_speaking_badge", "call_mic_stop",
            "call_live_caption_label", "call_live_caption_final_label", "call_live_caption_hint",
            "settings_reminder_title", "settings_reminder_desc", "settings_reminder_time_label",
            "settings_reminder_days_label", "reminder_day_mon", "reminder_day_sun",
            "reminder_off", "reminder_next_today", "reminder_next_tomorrow", "reminder_next_day",
            "reminder_perm_denied", "reminder_notifications_blocked", "reminder_need_day",
            "reminder_channel_name", "reminder_channel_desc", "reminder_notification_title",
            "reminder_notification_body",
            // v1.1.2: English text toggle, talking speed, API high-precision STT
            "settings_english_text_title", "settings_english_text_desc", "call_listen_only_hint",
            "settings_speech_speed_title", "settings_speech_speed_desc",
            "settings_speech_speed_slow", "settings_speech_speed_normal", "settings_speech_speed_fast",
            "settings_speech_speed_preview",
            "settings_api_stt_title", "settings_api_stt_desc", "settings_api_stt_need_key",
            "call_stt_recognizing", "call_stt_failed", "call_stt_recording_hint",
            "api_guide_gemini_button", "api_guide_openai_button",
            "api_guide_gemini_title", "api_guide_gemini_body",
            "api_guide_openai_title", "api_guide_openai_body",
            "api_guide_open_page", "api_guide_open_failed",
            // v1.1.3: settings share / developer apps / contact · app info
            "settings_section_share", "settings_share_app", "settings_share_app_desc", "share_app_text",
            "settings_more_apps", "settings_more_apps_desc", "settings_contact", "settings_privacy",
            "privacy_policy", "settings_version", "contact_page", "toast_open_failed", "toast_cant_open_browser",
            // v1.2.0: pastel home (kid pill, hero card, custom topic preview) + settings profile card
            "home_kid_pill_default", "home_today_friend", "home_hero_subtitle", "home_topic_preview",
            "home_topic_preview_fallback", "settings_profile_section",
            // v1.2.1: one-screen friend / topic pickers + speech retry wording
            "home_friend_picker_cta", "home_friend_picker_hint", "home_friend_picker_value",
            "home_topic_picker_cta", "home_topic_picker_hint", "home_topic_picker_value",
            "home_topic_picker_none", "call_retry_prompt", "call_mic_retry", "call_child_label",
            "call_no_answer", "picker_close",
            // v1.2.2: end-of-conversation card after the last goodbye
            "call_conversation_ended", "call_new_conversation", "call_view_review"
        )
        for (locale in locales) {
            val strings = stringsOf(locale)
            for (key in required) {
                assertTrue("$locale missing $key", strings.containsKey(key))
            }
            assertTrue("$locale API key hint should mention AQ.", strings.getValue("settings_apikey_hint").contains("AQ."))
            assertEquals("gemini-3.8-flash", strings.getValue("settings_model_hint_gemini"))
            assertTrue(strings.getValue("settings_model_helper_gemini").contains("gemini-3.8-flash"))
        }
    }
}
