package com.jootaanim.kidsvideoenglish.ai

import com.jootaanim.kidsvideoenglish.data.ReviewSentence

/** One earlier turn of the call, used as chat history for the AI provider. */
data class ChatTurn(val role: String, val text: String) {
    companion object {
        const val CHILD = "child"
        const val TUTOR = "tutor"
    }
}

/** Structured result the AI returns for one child utterance. */
data class AiTurnResult(
    val reply: String,
    val koreanMeaning: String,
    val needsCorrection: Boolean,
    val original: String,
    val corrected: String,
    val tipKo: String,
    val correctedMeaningKo: String = ""
)

/** Structured end-of-session summary returned by the AI provider. */
data class AiSummaryResult(
    val overview: String,
    val sentences: List<ReviewSentence>
)

/** Result of the Settings "Test connection" button. */
data class ConnectionTestResult(
    val ok: Boolean,
    val detail: String
)
