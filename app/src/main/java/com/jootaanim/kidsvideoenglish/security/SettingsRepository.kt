package com.jootaanim.kidsvideoenglish.security

import android.content.Context
import com.jootaanim.kidsvideoenglish.ai.AiProvider
import com.jootaanim.kidsvideoenglish.ai.AiSettings
import com.jootaanim.kidsvideoenglish.ai.ModelNames
import com.jootaanim.kidsvideoenglish.engine.AgeGroup
import com.jootaanim.kidsvideoenglish.engine.EnglishLevel
import com.jootaanim.kidsvideoenglish.engine.TopicId
import com.jootaanim.kidsvideoenglish.engine.TutorId

/**
 * Saves the AI provider choice, model names (plain prefs) and API keys (encrypted keystore prefs).
 * Also remembers the child's last tutor/topic choice for a friendly next launch.
 */
class SettingsRepository(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val keyStore = SecureKeyStore(appContext)

    val keysEncrypted: Boolean get() = keyStore.isEncrypted

    fun load(providerOverride: AiProvider? = null): AiSettings {
        val provider = providerOverride ?: AiProvider.fromKey(prefs.getString(KEY_PROVIDER, AiProvider.BUILT_IN.key))
        val savedModel = prefs.getString(modelKey(provider), provider.defaultModel()).orEmpty()
        val model = ModelNames.migrateLegacy(provider, ModelNames.normalize(savedModel))
        val key = if (provider == AiProvider.BUILT_IN) "" else keyStore.getString(keyKey(provider))
        return AiSettings(
            provider = provider,
            apiKey = key,
            model = model.ifBlank { provider.defaultModel() }
        )
    }

    fun savedKey(provider: AiProvider): String =
        if (provider == AiProvider.BUILT_IN) "" else keyStore.getString(keyKey(provider))

    /**
     * Saves provider and model. When [apiKeyInput] is non-blank it replaces the stored key;
     * when null/blank the previously stored key stays.
     */
    fun save(provider: AiProvider, model: String, apiKeyInput: String?) {
        prefs.edit().putString(KEY_PROVIDER, provider.key).apply()
        if (provider != AiProvider.BUILT_IN) {
            val normalized = ModelNames.migrateLegacy(provider, ModelNames.normalize(model))
                .ifBlank { provider.defaultModel() }
            prefs.edit().putString(modelKey(provider), normalized).apply()
            val cleanedKey = apiKeyInput?.trim().orEmpty()
            if (cleanedKey.isNotEmpty()) {
                keyStore.putString(keyKey(provider), cleanedKey)
            }
        }
    }

    fun saveModel(provider: AiProvider, model: String) {
        if (provider == AiProvider.BUILT_IN) return
        val normalized = ModelNames.migrateLegacy(provider, ModelNames.normalize(model))
        prefs.edit().putString(modelKey(provider), normalized).apply()
    }

    fun clearKey(provider: AiProvider) {
        if (provider == AiProvider.BUILT_IN) return
        keyStore.remove(keyKey(provider))
    }

    fun selectedTutor(): TutorId = TutorId.fromKey(prefs.getString(KEY_TUTOR, TutorId.EMMA.key))

    fun saveSelectedTutor(tutorId: TutorId) {
        prefs.edit().putString(KEY_TUTOR, tutorId.key).apply()
    }

    fun selectedTopic(): TopicId = TopicId.fromKey(prefs.getString(KEY_TOPIC, TopicId.SELF_INTRO.key))

    fun saveSelectedTopic(topicId: TopicId) {
        prefs.edit().putString(KEY_TOPIC, topicId.key).apply()
    }

    fun selectedAgeGroup(): AgeGroup =
        AgeGroup.fromKey(prefs.getString(KEY_AGE_GROUP, AgeGroup.DEFAULT.key))

    fun saveSelectedAgeGroup(ageGroup: AgeGroup) {
        prefs.edit().putString(KEY_AGE_GROUP, ageGroup.key).apply()
    }

    fun selectedLevel(): EnglishLevel =
        EnglishLevel.fromKey(prefs.getString(KEY_LEVEL, EnglishLevel.DEFAULT.key))

    fun saveSelectedLevel(level: EnglishLevel) {
        prefs.edit().putString(KEY_LEVEL, level.key).apply()
    }

    private fun modelKey(provider: AiProvider) = "model_${provider.key}"

    private fun keyKey(provider: AiProvider) = "api_key_${provider.key}"

    companion object {
        const val PREFS_NAME = "app_settings"
        private const val KEY_PROVIDER = "provider"
        private const val KEY_TUTOR = "selected_tutor"
        private const val KEY_TOPIC = "selected_topic"
        private const val KEY_AGE_GROUP = "selected_age_group"
        private const val KEY_LEVEL = "selected_english_level"
    }
}
