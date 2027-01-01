package com.jootaanim.kidsvideoenglish.data

import android.content.Context

/**
 * Local store for finished sessions (SharedPreferences + JSON).
 * Saving the same session id twice replaces the earlier copy instead of duplicating it.
 */
class SessionStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadAll(): List<SessionRecord> = SessionJson.decode(prefs.getString(KEY_SESSIONS, null))

    fun save(session: SessionRecord): Boolean {
        return try {
            val current = loadAll().filterNot { it.id == session.id }
            val updated = (listOf(session) + current).sortedByDescending { it.endedAt }.take(MAX_SESSIONS)
            prefs.edit().putString(KEY_SESSIONS, SessionJson.encode(updated)).apply()
            true
        } catch (e: Exception) {
            false
        }
    }

    fun delete(id: String): Boolean {
        return try {
            val updated = loadAll().filterNot { it.id == id }
            prefs.edit().putString(KEY_SESSIONS, SessionJson.encode(updated)).apply()
            true
        } catch (e: Exception) {
            false
        }
    }

    fun latest(): SessionRecord? = loadAll().firstOrNull()

    companion object {
        const val PREFS_NAME = "review_sessions"
        private const val KEY_SESSIONS = "sessions_v1"
        private const val MAX_SESSIONS = 60
    }
}
