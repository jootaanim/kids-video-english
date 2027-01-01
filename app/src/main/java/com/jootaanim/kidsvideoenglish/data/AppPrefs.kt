package com.jootaanim.kidsvideoenglish.data

import android.content.Context

/**
 * Small app-wide display and speech preferences.
 *
 * v1.1.1: Korean translations during a video call are OFF by default so the child stays in
 * English. Parents can turn them on in Settings; review notes always keep their Korean meanings.
 *
 * v1.1.2:
 * - [showEnglishText] (default ON): when OFF, the tutor's ordinary English lines are hidden during
 *   a call (only the "listen with your ears" hint shows) — but correction sentences are always
 *   shown in English regardless of this setting.
 * - [speechSpeedMultiplier] (default 1.0f, range 0.70f..1.30f): the "talking speed" chosen in
 *   Settings (0.8x / 0.9x / 1.0x / 1.1x / 1.2x) is multiplied into every tutor TTS speech rate.
 * - [useApiStt] (default OFF): "API high-precision speech recognition" — record the child's clip
 *   and transcribe it with the connected OpenAI (Whisper) or Gemini API instead of the device
 *   SpeechRecognizer. Falls back to the device recognizer when off or no AI key is connected.
 */
class AppPrefs(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var showKoreanTranslation: Boolean
        get() = prefs.getBoolean(KEY_SHOW_KOREAN_TRANSLATION, false)
        set(value) {
            prefs.edit().putBoolean(KEY_SHOW_KOREAN_TRANSLATION, value).apply()
        }

    /**
     * v1.1.2: show the tutor's English text during a call. ON by default; when OFF, ordinary
     * conversation lines are hidden (sound only) while correction cards always show English.
     */
    var showEnglishText: Boolean
        get() = prefs.getBoolean(KEY_SHOW_ENGLISH_TEXT, true)
        set(value) {
            prefs.edit().putBoolean(KEY_SHOW_ENGLISH_TEXT, value).apply()
        }

    /** v1.1.2: API high-precision speech recognition (OpenAI Whisper / Gemini). OFF by default. */
    var useApiStt: Boolean
        get() = prefs.getBoolean(KEY_USE_API_STT, false)
        set(value) {
            prefs.edit().putBoolean(KEY_USE_API_STT, value).apply()
        }

    /** v1.1.1: turn the mic on automatically when a call starts and after each tutor reply. */
    var autoMicOnStart: Boolean
        get() = prefs.getBoolean(KEY_AUTO_MIC_ON_START, true)
        set(value) {
            prefs.edit().putBoolean(KEY_AUTO_MIC_ON_START, value).apply()
        }

    /**
     * v1.1.2: talking speed multiplier picked in Settings (0.8x..1.2x presets, stored range
     * 0.70f..1.30f). Out-of-range values are clamped both when saving and when reading back.
     */
    var speechSpeedMultiplier: Float
        get() = clampSpeechSpeed(prefs.getFloat(KEY_SPEECH_SPEED, DEFAULT_SPEECH_SPEED))
        set(value) {
            prefs.edit().putFloat(KEY_SPEECH_SPEED, clampSpeechSpeed(value)).apply()
        }

    /** v1.1.1: the child's own topic typed on the home screen (blank = use the chosen topic chip). */
    var customTopic: String
        get() = prefs.getString(KEY_CUSTOM_TOPIC, "").orEmpty().trim()
        set(value) {
            prefs.edit().putString(KEY_CUSTOM_TOPIC, value.trim().take(MAX_CUSTOM_TOPIC)).apply()
        }

    /** v1.1.1: the child's name used in greetings and AI prompts. */
    var childName: String
        get() = prefs.getString(KEY_CHILD_NAME, "").orEmpty().trim()
        set(value) {
            prefs.edit().putString(KEY_CHILD_NAME, value.trim().take(MAX_CHILD_NAME)).apply()
        }

    /** v1.2.0: last pastel category tab picked on the home topic selector (blank = first tab). */
    var selectedCategoryId: String
        get() = prefs.getString(KEY_SELECTED_CATEGORY, "").orEmpty().trim()
        set(value) {
            prefs.edit().putString(KEY_SELECTED_CATEGORY, value.trim().take(40)).apply()
        }

    /** v1.2.0: chosen detail situation card id on the home topic selector (blank = none). */
    var selectedSituation: String
        get() = prefs.getString(KEY_SELECTED_SITUATION, "").orEmpty().trim()
        set(value) {
            prefs.edit().putString(KEY_SELECTED_SITUATION, value.trim().take(40)).apply()
        }

    companion object {
        const val PREFS_NAME = "app_prefs"
        const val KEY_SHOW_KOREAN_TRANSLATION = "show_korean_translation"
        const val KEY_SHOW_ENGLISH_TEXT = "show_english_text"
        const val KEY_AUTO_MIC_ON_START = "auto_mic_on_start"
        const val KEY_SPEECH_SPEED = "speech_speed_multiplier"
        const val KEY_USE_API_STT = "use_api_stt"
        const val KEY_CUSTOM_TOPIC = "custom_topic"
        const val KEY_CHILD_NAME = "child_name"
        const val KEY_SELECTED_CATEGORY = "selected_category_id"
        const val KEY_SELECTED_SITUATION = "selected_situation_id"
        const val MAX_CUSTOM_TOPIC = 40
        const val MAX_CHILD_NAME = 24

        const val DEFAULT_SPEECH_SPEED = 1.0f
        const val MIN_SPEECH_SPEED = 0.70f
        const val MAX_SPEECH_SPEED = 1.30f
        const val MIN_EFFECTIVE_RATE = 0.5f
        const val MAX_EFFECTIVE_RATE = 1.8f

        /** Preset chips shown in Settings: slow → normal → fast. */
        val SPEECH_SPEED_PRESETS = listOf(0.8f, 0.9f, 1.0f, 1.1f, 1.2f)

        /** Clamps a stored/selected multiplier into the supported 0.70f..1.30f range. */
        fun clampSpeechSpeed(value: Float): Float = value.coerceIn(MIN_SPEECH_SPEED, MAX_SPEECH_SPEED)

        /**
         * v1.1.2: the speech rate actually sent to TTS for a tutor whose own character rate is
         * [baseRate] (e.g. TutorId.speechRate) with the parent's talking-speed [multiplier].
         * Clamped to 0.5f..1.8f so neither slow replay nor fast talking gets distorted.
         */
        fun effectiveSpeechRate(baseRate: Float, multiplier: Float): Float =
            (baseRate * clampSpeechSpeed(multiplier)).coerceIn(MIN_EFFECTIVE_RATE, MAX_EFFECTIVE_RATE)
    }
}
