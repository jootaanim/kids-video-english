package com.jootaanim.kidsvideoenglish.engine

/**
 * v1.1.1: "Repeat After Me" practice after a correction. When the child's sentence is corrected,
 * the tutor reads the natural sentence and asks the child to repeat it twice. Each spoken attempt
 * (sent only when the child presses Send) is scored by normalized word similarity against the
 * target sentence; 65% or more counts as a success, two successes finish the practice.
 */
class RepeatPracticeTracker(
    private val threshold: Double = DEFAULT_THRESHOLD,
    private val maxRepeats: Int = DEFAULT_REPEATS
) {
    enum class Outcome { INACTIVE, SUCCESS, RETRY, COMPLETED }

    data class Result(
        val outcome: Outcome,
        val counted: Int,
        val total: Int,
        val message: String?
    )

    var target: String = ""
        private set
    var successes: Int = 0
        private set

    val isActive: Boolean get() = target.isNotBlank()
    val total: Int get() = maxRepeats

    /** Starts (or restarts) practice for [naturalSentence] and returns the first guide line. */
    fun start(naturalSentence: String): String {
        target = naturalSentence.trim()
        successes = 0
        return guideMessage(target)
    }

    /**
     * Scores [spoken] against [target]. Only called when the child pressed Send, so a pause in
     * speech never counts as an attempt.
     */
    fun submit(spoken: String): Result {
        if (!isActive) return Result(Outcome.INACTIVE, 0, maxRepeats, null)
        val score = similarity(target, spoken)
        if (score >= threshold) {
            successes++
            if (successes >= maxRepeats) {
                val done = successes
                target = ""
                return Result(Outcome.COMPLETED, done, maxRepeats, completedMessage())
            }
            return Result(Outcome.SUCCESS, successes, maxRepeats, successMessage(target))
        }
        return Result(Outcome.RETRY, successes, maxRepeats, retryMessage(target))
    }

    /** Leaves practice immediately and returns to normal conversation. */
    fun skip() {
        target = ""
        successes = 0
    }

    companion object {
        const val DEFAULT_THRESHOLD = 0.65
        const val DEFAULT_REPEATS = 2

        fun guideMessage(natural: String): String =
            "Almost! Try saying: \"$natural\". Repeat after me!"

        /**
         * v1.2.2: the one tutor line shown after a correction. The offline engine already quotes
         * the corrected sentence inside its reply ("Good try! We can say \"…\" instead."), so the
         * guide line must not quote it a second time ("Good try…" overlap fix).
         */
        fun correctionLine(reply: String, natural: String): String {
            val r = reply.trim()
            val guide = guideMessage(natural)
            if (r.isBlank()) return guide
            val core = natural.trim().trimEnd('.', '!', '?').trim()
            val alreadyQuoted = core.isNotEmpty() && r.contains(core, ignoreCase = true)
            if (!alreadyQuoted) return "$r\n$guide"
            return if (r.contains("Repeat after me", ignoreCase = true)) r else "$r Repeat after me!"
        }

        fun successMessage(natural: String): String =
            "Great job! One more time: \"$natural\""

        fun retryMessage(natural: String): String =
            "Nice try! Listen once more: \"$natural\""

        fun completedMessage(): String =
            "Awesome! You said it twice perfectly!"

        /** Lowercase words without punctuation, used for the similarity comparison. */
        fun words(text: String): List<String> =
            text.lowercase()
                .replace(Regex("[^a-z0-9'\\s]"), " ")
                .split(Regex("\\s+"))
                .filter { it.isNotEmpty() }

        /**
         * Share of the target sentence's words that the child reproduced in order
         * (word-level longest common subsequence / target word count).
         */
        fun similarity(target: String, spoken: String): Double {
            val t = words(target)
            val s = words(spoken)
            if (t.isEmpty()) return 0.0
            if (s.isEmpty()) return 0.0
            val dp = Array(t.size + 1) { IntArray(s.size + 1) }
            for (i in 1..t.size) {
                for (j in 1..s.size) {
                    dp[i][j] = if (t[i - 1] == s[j - 1]) {
                        dp[i - 1][j - 1] + 1
                    } else {
                        maxOf(dp[i - 1][j], dp[i][j - 1])
                    }
                }
            }
            return dp[t.size][s.size].toDouble() / t.size.toDouble()
        }
    }
}
