package com.jootaanim.kidsvideoenglish.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Stores API keys encrypted with Android Keystore (AES-256-GCM / AES-256-SIV).
 * On devices or test environments where the keystore is unavailable, it falls back to
 * an app-private SharedPreferences file (never exported, excluded from backup) so the app
 * still works instead of crashing.
 *
 * Values are never logged by this class.
 */
class SecureKeyStore(context: Context) {

    private val prefs: SharedPreferences
    val isEncrypted: Boolean

    init {
        val appContext = context.applicationContext
        val encrypted = try {
            createEncrypted(appContext)
        } catch (t: Throwable) {
            null
        }
        if (encrypted != null) {
            prefs = encrypted
            isEncrypted = true
        } else {
            prefs = appContext.getSharedPreferences(FALLBACK_PREFS, Context.MODE_PRIVATE)
            isEncrypted = false
        }
    }

    fun getString(key: String): String = try {
        prefs.getString(key, "") ?: ""
    } catch (t: Throwable) {
        ""
    }

    fun putString(key: String, value: String) {
        try {
            prefs.edit().putString(key, value).apply()
        } catch (t: Throwable) {
            // Ignore write failures so a keystore issue never crashes the app.
        }
    }

    fun remove(key: String) {
        try {
            prefs.edit().remove(key).apply()
        } catch (t: Throwable) {
            // ignore
        }
    }

    companion object {
        const val ENCRYPTED_PREFS = "secure_ai_keys"
        const val FALLBACK_PREFS = "secure_ai_keys_fallback"

        private fun createEncrypted(context: Context): SharedPreferences {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            return EncryptedSharedPreferences.create(
                context,
                ENCRYPTED_PREFS,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        }
    }
}

/** Small helpers that keep secrets out of UI text and error messages. */
object Secrets {

    /** Shows only the last 4 characters, e.g. "••••••••ab12". */
    fun mask(secret: String): String {
        val trimmed = secret.trim()
        if (trimmed.isEmpty()) return ""
        val tail = if (trimmed.length <= 4) trimmed.takeLast(1) else trimmed.takeLast(4)
        return "••••••••$tail"
    }

    /** Removes any occurrence of the secret from text before it is shown to a person. */
    fun redact(text: String, secret: String?): String {
        val s = secret?.trim().orEmpty()
        if (s.isEmpty()) return text
        return text.replace(s, "••••")
    }
}
