package com.jootaanim.kidsvideoenglish.ai

import com.jootaanim.kidsvideoenglish.data.ReviewSentence
import org.json.JSONArray
import org.json.JSONObject

/**
 * Parses provider envelopes and the structured JSON the model returns.
 * Tolerant of ```json fences and surrounding prose, but validates required fields.
 * Returns null for anything malformed so the caller can fall back to the offline engine.
 */
object AiResponseParser {

    private val FENCE = Regex("```(?:json)?\\s*([\\s\\S]*?)```", RegexOption.IGNORE_CASE)

    fun assistantText(provider: AiProvider, rawResponse: String?): String? {
        if (rawResponse.isNullOrBlank()) return null
        return try {
            val root = JSONObject(rawResponse)
            when (provider) {
                AiProvider.OPENAI -> {
                    val choices = root.optJSONArray("choices") ?: return null
                    val message = choices.optJSONObject(0)?.optJSONObject("message") ?: return null
                    message.optString("content", "").ifBlank { null }
                }
                AiProvider.GEMINI -> {
                    val candidates = root.optJSONArray("candidates") ?: return null
                    val parts = candidates.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts") ?: return null
                    val sb = StringBuilder()
                    for (i in 0 until parts.length()) {
                        val part = parts.optJSONObject(i) ?: continue
                        // Thinking models (e.g. gemini-3.8-flash) may return internal thought parts
                        // with "thought": true. Only the real answer text belongs in the reply.
                        if (part.optBoolean("thought", false)) continue
                        val t = part.optString("text", "").orEmpty()
                        if (t.isNotEmpty()) sb.append(t)
                    }
                    sb.toString().ifBlank { null }
                }
                AiProvider.BUILT_IN -> null
            }
        } catch (e: Exception) {
            null
        }
    }

    fun errorMessage(provider: AiProvider, rawResponse: String?): String? {
        if (rawResponse.isNullOrBlank()) return null
        return try {
            val root = JSONObject(rawResponse)
            val err = root.optJSONObject("error")
            val msg = err?.optString("message", "")?.trim().orEmpty()
            if (msg.isNotEmpty()) msg.take(140) else null
        } catch (e: Exception) {
            null
        }
    }

    fun connectionSucceeded(provider: AiProvider, rawResponse: String?): Boolean =
        !assistantText(provider, rawResponse).isNullOrBlank()

    /**
     * Explains why a 2xx response had no answer text, e.g. "empty response (MAX_TOKENS)" when the
     * model used all output tokens for thoughts or hit a safety stop.
     */
    fun emptyResponseReason(provider: AiProvider, rawResponse: String?): String? {
        if (rawResponse.isNullOrBlank()) return null
        return try {
            val root = JSONObject(rawResponse)
            val reason = when (provider) {
                AiProvider.OPENAI -> root.optJSONArray("choices")?.optJSONObject(0)
                    ?.optString("finish_reason", "")?.trim().orEmpty()
                AiProvider.GEMINI -> root.optJSONArray("candidates")?.optJSONObject(0)
                    ?.optString("finishReason", "")?.trim().orEmpty()
                    .ifBlank {
                        root.optJSONObject("promptFeedback")?.optString("blockReason", "")?.trim().orEmpty()
                    }
                AiProvider.BUILT_IN -> ""
            }
            if (reason.isNotBlank()) "empty response ($reason)" else null
        } catch (e: Exception) {
            null
        }
    }

    /** Extracts the first JSON object from model text, stripping markdown fences if present. */
    fun extractJsonObject(text: String?): JSONObject? {
        if (text.isNullOrBlank()) return null
        var t = text.trim()
        val fence = FENCE.find(t)
        if (fence != null) {
            t = fence.groupValues[1].trim()
        }
        val start = t.indexOf('{')
        if (start < 0) return null
        val end = findMatchingBrace(t, start) ?: return null
        return try {
            JSONObject(t.substring(start, end + 1))
        } catch (e: Exception) {
            null
        }
    }

    private fun findMatchingBrace(text: String, start: Int): Int? {
        var depth = 0
        var inString = false
        var escaped = false
        for (i in start until text.length) {
            val c = text[i]
            if (inString) {
                when {
                    escaped -> escaped = false
                    c == '\\' -> escaped = true
                    c == '"' -> inString = false
                }
                continue
            }
            when (c) {
                '"' -> inString = true
                '{' -> depth++
                '}' -> {
                    depth--
                    if (depth == 0) return i
                }
            }
        }
        return null
    }

    /** Parses the structured tutor turn. Returns null when mandatory fields are missing. */
    fun parseTurn(modelText: String?): AiTurnResult? {
        val o = extractJsonObject(modelText) ?: return null
        val reply = o.optStringAny("reply", "tutorReply", "response").trim()
        if (reply.isBlank()) return null
        val original = o.optStringAny("original", "childText").trim()
        var corrected = o.optStringAny("corrected", "correction").trim()
        var needs = o.optBoolAny("needsCorrection", "needs_correction", "corrected_needed")
        if (!needs) {
            corrected = corrected.ifBlank { original }
        } else if (corrected.isBlank()) {
            corrected = original
            needs = false
        }
        val meaning = o.optStringAny("koreanMeaning", "korean_meaning", "meaning").trim()
        val tip = o.optStringAny("tipKo", "tip_ko", "tip").trim()
        val correctedMeaning = o.optStringAny("correctedMeaningKo", "corrected_meaning_ko", "correctedMeaning").trim()
        return AiTurnResult(
            reply = reply,
            koreanMeaning = meaning,
            needsCorrection = needs,
            original = original,
            corrected = corrected,
            tipKo = tip,
            correctedMeaningKo = correctedMeaning
        )
    }

    fun parseSummary(modelText: String?): AiSummaryResult? {
        val o = extractJsonObject(modelText) ?: return null
        val overview = o.optStringAny("overview", "summary").trim()
        val arr = o.optJSONArray("sentences") ?: o.optJSONArray("items") ?: JSONArray()
        val sentences = mutableListOf<ReviewSentence>()
        for (i in 0 until arr.length()) {
            val so = arr.optJSONObject(i) ?: continue
            val original = so.optStringAny("original", "childText").trim()
            var corrected = so.optStringAny("corrected", "correction").trim()
            val meaning = so.optStringAny("koreanMeaning", "korean_meaning", "meaning").trim()
            val tip = so.optStringAny("tipKo", "tip_ko", "tip").trim()
            var needs = so.optBoolAny("needsCorrection", "needs_correction")
            if (corrected.isBlank()) corrected = original
            if (!needs && corrected.equals(original, ignoreCase = true)) needs = false
            if (original.isBlank() && corrected.isBlank()) continue
            sentences += ReviewSentence(
                original = original,
                corrected = corrected,
                meaningKo = meaning,
                tipKo = tip,
                changed = needs
            )
        }
        if (overview.isBlank() && sentences.isEmpty()) return null
        return AiSummaryResult(overview = overview, sentences = sentences)
    }

    private fun JSONObject.optStringAny(vararg keys: String): String {
        for (k in keys) {
            if (has(k) && !isNull(k)) {
                val v = optString(k, "")
                if (v.isNotBlank()) return v
            }
        }
        return ""
    }

    private fun JSONObject.optBoolAny(vararg keys: String): Boolean {
        for (k in keys) {
            if (!has(k) || isNull(k)) continue
            when (val v = opt(k)) {
                is Boolean -> return v
                is String -> return v.equals("true", ignoreCase = true) || v == "1"
                is Number -> return v.toInt() != 0
            }
        }
        return false
    }
}
