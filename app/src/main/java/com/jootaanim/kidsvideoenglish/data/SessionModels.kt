package com.jootaanim.kidsvideoenglish.data

/** One reviewed sentence from a video call. */
data class ReviewSentence(
    val original: String,
    val corrected: String,
    val meaningKo: String = "",
    val tipKo: String = "",
    val changed: Boolean = false,
    val tutorLine: String = "",
    val tutorLineKo: String = "",
    val atMillis: Long = 0L
)

/** A finished video call saved on the device for the review tab. */
data class SessionRecord(
    val id: String,
    val tutorId: String,
    val topicId: String,
    val startedAt: Long,
    val endedAt: Long,
    val sentences: List<ReviewSentence>,
    val overview: String = "",
    val engine: String = "builtin",
    // Added in v1.1.0. Empty on sessions saved by v1.0.0 so old JSON still decodes.
    val ageGroup: String = "",
    val level: String = ""
) {
    val correctedCount: Int get() = sentences.count { it.changed }
}
