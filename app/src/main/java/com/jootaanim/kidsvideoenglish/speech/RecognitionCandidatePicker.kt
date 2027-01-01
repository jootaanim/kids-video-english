package com.jootaanim.kidsvideoenglish.speech

import com.jootaanim.kidsvideoenglish.engine.RepeatPracticeTracker

/**
 * v1.1.2: Android speech recognition can return several candidate sentences (up to 5) with
 * confidence scores. Picking only the first one meant a single bad guess could not be recovered,
 * so this picker chooses the most plausible candidate:
 *
 * - During "Repeat After Me" ([targetHint] is the corrected sentence), the candidate whose word
 *   LCS similarity to the target is highest wins; ties fall back to higher confidence, then to
 *   the earlier candidate.
 * - In normal conversation, the candidate with the highest confidence among mostly-English
 *   sentences wins, so Korean/noise mis-recognitions are skipped whenever an English candidate
 *   exists. Missing confidences keep the engine's original order.
 */
object RecognitionCandidatePicker {

    /** A candidate counts as English when at least half of its letters are ASCII A–Z. */
    const val MIN_ENGLISH_RATIO = 0.5f
    private const val EPS = 1e-9

    fun pick(
        candidates: List<String>,
        confidences: List<Float>? = null,
        targetHint: String? = null
    ): String {
        val cleaned = candidates.map { it.trim() }
        val valid = cleaned.withIndex().filter { it.value.isNotEmpty() }
        if (valid.isEmpty()) return ""
        if (!targetHint.isNullOrBlank()) return pickForHint(valid, confidences, targetHint)
        return pickByConfidence(valid, confidences)
    }

    private fun pickForHint(
        valid: List<IndexedValue<String>>,
        confidences: List<Float>?,
        targetHint: String
    ): String {
        var best = valid.first()
        var bestScore = RepeatPracticeTracker.similarity(targetHint, best.value)
        for (item in valid.drop(1)) {
            val score = RepeatPracticeTracker.similarity(targetHint, item.value)
            val better = when {
                score > bestScore + EPS -> true
                kotlin.math.abs(score - bestScore) <= EPS ->
                    confidenceOf(confidences, item.index) > confidenceOf(confidences, best.index) + EPS
                else -> false
            }
            if (better) {
                best = item
                bestScore = score
            }
        }
        return best.value
    }

    private fun pickByConfidence(valid: List<IndexedValue<String>>, confidences: List<Float>?): String {
        val english = valid.filter { isEnglish(it.value) }
        val pool = if (english.isNotEmpty()) english else valid
        var best = pool.first()
        for (item in pool.drop(1)) {
            if (confidenceOf(confidences, item.index) > confidenceOf(confidences, best.index) + EPS) {
                best = item
            }
        }
        return best.value
    }

    private fun confidenceOf(confidences: List<Float>?, index: Int): Float {
        val value = confidences?.getOrNull(index) ?: return -1f
        return if (value.isNaN()) -1f else value
    }

    /** Share of letters in [text] that are ASCII English letters (0f when there are no letters). */
    fun englishRatio(text: String): Float {
        var letters = 0
        var asciiLetters = 0
        for (c in text) {
            if (c.isLetter()) {
                letters++
                if (c in 'a'..'z' || c in 'A'..'Z') asciiLetters++
            }
        }
        if (letters == 0) return 0f
        return asciiLetters.toFloat() / letters.toFloat()
    }

    fun isEnglish(text: String): Boolean = englishRatio(text) >= MIN_ENGLISH_RATIO
}
