package com.jootaanim.kidsvideoenglish.engine

import java.util.Locale

/**
 * v1.2.2: goodbye guard for the video call.
 *
 * Children (and AI models) tend to bounce "See you next time!" → "Have a wonderful day!" →
 * "Bye-bye!" forever. The call keeps a farewell counter and allows at most [MAX_FAREWELLS]
 * farewell exchanges: the first goodbye is answered normally, and as soon as the child (or the
 * tutor) says goodbye again the tutor gives one short final goodbye ([lastFarewell]) and the
 * conversation ends. The counter itself lives on the call screen; this object only recognizes
 * farewells, writes the two fixed farewell lines and steps the counter, so the offline engine,
 * the AI prompt and the UI all agree.
 */
object FarewellPolicy {

    /** Maximum number of farewell exchanges in one call (the last one ends the conversation). */
    const val MAX_FAREWELLS = 2

    private val englishFarewells = listOf(
        Regex("\\bbye(-?bye)?\\b"),
        Regex("\\bgood\\s?bye\\b"),
        Regex("\\bsee\\s+(you|ya)\\b"),
        Regex("\\bhave a (wonderful|great|nice|good|lovely|happy) (day|one|time|evening|night|weekend)\\b"),
        Regex("\\btake care\\b"),
        Regex("\\bgood\\s?night\\b"),
        Regex("\\bsee you around\\b"),
        Regex("\\bbye for now\\b"),
        Regex("\\bfarewell\\b"),
        Regex("\\bnice talking to you\\b")
    )

    private val koreanFarewells = listOf(
        "잘 가", "잘가", "안녕히", "또 만나", "다음에 만나", "바이바이", "굿바이", "다음에 봐", "잘 자"
    )

    /**
     * True when [text] is a farewell (bye, goodbye, see you, have a wonderful day, take care,
     * good night … or the Korean equivalents). Ordinary English sentences such as "I have to go
     * to school" are not treated as farewells.
     */
    fun isFarewell(text: String): Boolean {
        val t = text.trim().lowercase(Locale.ROOT)
        if (t.isEmpty()) return false
        if (englishFarewells.any { it.containsMatchIn(t) }) return true
        return koreanFarewells.any { t.contains(it) }
    }

    /** The first goodbye the tutor says in a call (offline engine fallback). */
    fun firstFarewell(name: String): Bilingual {
        val n = name.trim()
        return if (n.isNotEmpty()) {
            Bilingual("Goodbye, $n! Have a wonderful day!", "안녕, $n! 멋진 하루 보내!")
        } else {
            Bilingual("Goodbye! Have a wonderful day!", "안녕! 멋진 하루 보내!")
        }
    }

    /** The short second (and last) goodbye right before the conversation ends. */
    fun lastFarewell(name: String): Bilingual {
        val n = name.trim()
        return if (n.isNotEmpty()) {
            Bilingual("Goodbye, $n! See you next time!", "안녕, $n! 다음에 또 만나!")
        } else {
            Bilingual("Goodbye! See you next time!", "안녕! 다음에 또 만나!")
        }
    }

    /**
     * Pure state step: the farewell count after one turn where [childFarewell] tells whether the
     * child said goodbye and [tutorFarewell] whether the tutor's reply said goodbye.
     * Returns the new count (never above [MAX_FAREWELLS]).
     */
    fun nextFarewellCount(current: Int, childFarewell: Boolean, tutorFarewell: Boolean): Int {
        if (!childFarewell && !tutorFarewell) return current
        return (current + 1).coerceAtMost(MAX_FAREWELLS)
    }

    /** True once the farewell limit has been reached and the conversation must end. */
    fun mustEndConversation(countAfterTurn: Int): Boolean = countAfterTurn >= MAX_FAREWELLS
}
