package com.jootaanim.kidsvideoenglish.data

/**
 * Builds the offline end-of-session review summary when no AI engine is connected
 * (or the AI call failed).
 */
object ReviewSummaryBuilder {

    /** @param formatWithCorrections template with %1$d total and %2$d corrected. */
    fun buildOverview(
        sentences: List<ReviewSentence>,
        formatWithCorrections: String,
        formatAllNatural: String
    ): String {
        val total = sentences.size
        val corrected = sentences.count { it.changed }
        return if (corrected == 0) {
            String.format(formatAllNatural, total)
        } else {
            String.format(formatWithCorrections, total, corrected)
        }
    }

    /** Fills a missing Korean meaning from the offline phrasebook where possible. */
    fun fillMissingMeanings(
        sentences: List<ReviewSentence>,
        meaningLookup: (String) -> String
    ): List<ReviewSentence> = sentences.map { s ->
        if (s.meaningKo.isBlank()) {
            val meaning = meaningLookup(s.corrected)
            if (meaning.isNotBlank()) s.copy(meaningKo = meaning) else s
        } else {
            s
        }
    }
}
