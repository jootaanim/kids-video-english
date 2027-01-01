package com.jootaanim.kidsvideoenglish.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * JSON codec for saved sessions. Pure functions so they can be unit-tested without Android.
 * Malformed entries are skipped instead of crashing the review screen.
 */
object SessionJson {

    fun encodeSession(session: SessionRecord): JSONObject {
        val o = JSONObject()
        o.put("id", session.id)
        o.put("tutorId", session.tutorId)
        o.put("topicId", session.topicId)
        o.put("startedAt", session.startedAt)
        o.put("endedAt", session.endedAt)
        o.put("overview", session.overview)
        o.put("engine", session.engine)
        o.put("ageGroup", session.ageGroup)
        o.put("level", session.level)
        val arr = JSONArray()
        for (s in session.sentences) {
            val so = JSONObject()
            so.put("original", s.original)
            so.put("corrected", s.corrected)
            so.put("meaningKo", s.meaningKo)
            so.put("tipKo", s.tipKo)
            so.put("changed", s.changed)
            so.put("tutorLine", s.tutorLine)
            so.put("tutorLineKo", s.tutorLineKo)
            so.put("atMillis", s.atMillis)
            arr.put(so)
        }
        o.put("sentences", arr)
        return o
    }

    fun decodeSession(o: JSONObject): SessionRecord? {
        val id = o.optString("id", "")
        if (id.isBlank()) return null
        val sentences = mutableListOf<ReviewSentence>()
        val arr = o.optJSONArray("sentences") ?: JSONArray()
        for (i in 0 until arr.length()) {
            val so = arr.optJSONObject(i) ?: continue
            val original = so.optString("original", "")
            val corrected = so.optString("corrected", "")
            if (original.isBlank() && corrected.isBlank()) continue
            sentences += ReviewSentence(
                original = original,
                corrected = corrected.ifBlank { original },
                meaningKo = so.optString("meaningKo", ""),
                tipKo = so.optString("tipKo", ""),
                changed = so.optBoolean("changed", false),
                tutorLine = so.optString("tutorLine", ""),
                tutorLineKo = so.optString("tutorLineKo", ""),
                atMillis = so.optLong("atMillis", 0L)
            )
        }
        return SessionRecord(
            id = id,
            tutorId = o.optString("tutorId", "emma"),
            topicId = o.optString("topicId", "free_talk"),
            startedAt = o.optLong("startedAt", 0L),
            endedAt = o.optLong("endedAt", 0L),
            sentences = sentences,
            overview = o.optString("overview", ""),
            engine = o.optString("engine", "builtin"),
            ageGroup = o.optString("ageGroup", ""),
            level = o.optString("level", "")
        )
    }

    fun encode(sessions: List<SessionRecord>): String {
        val arr = JSONArray()
        for (s in sessions) arr.put(encodeSession(s))
        return arr.toString()
    }

    fun decode(raw: String?): List<SessionRecord> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            val result = mutableListOf<SessionRecord>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                decodeSession(o)?.let { result += it }
            }
            result
        } catch (e: Exception) {
            emptyList()
        }
    }
}
