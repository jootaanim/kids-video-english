package com.jootaanim.kidsvideoenglish.engine

/** Result of checking one child utterance. */
data class CorrectionResult(
    val original: String,
    val corrected: String,
    val changed: Boolean,
    val tipKo: String,
    val tipEn: String,
    val ruleId: String,
    val meaningKo: String = ""
)

/**
 * Rule-based correction engine for common Korean elementary-school learner mistakes:
 * articles, past tense, subject-verb agreement, prepositions, word order, plurals, capitalization.
 * Works fully offline and is also used as the fallback when an AI request fails.
 */
class CorrectionEngine {

    private class Rule(
        val id: String,
        val pattern: Regex,
        val tipKo: String,
        val tipEn: String,
        val apply: (MatchResult, String) -> String
    )

    private val rules: List<Rule> = listOf(
        Rule(
            id = "years_old_have",
            pattern = Regex("""\bi have (\d+|one|two|three|four|five|six|seven|eight|nine|ten) years? old\b""", RegexOption.IGNORE_CASE),
            tipKo = "나이는 'I am ~ years old'로 말해요.",
            tipEn = "Say 'I am ~ years old' for your age."
        ) { m, _ -> "I am ${m.groupValues[1]} years old" },
        Rule(
            id = "years_old_missing_s",
            pattern = Regex("""\bi am (\d+|one|two|three|four|five|six|seven|eight|nine|ten) year old\b""", RegexOption.IGNORE_CASE),
            tipKo = "숫자 뒤에는 years old처럼 s를 붙여요.",
            tipEn = "Use 'years old' after a number."
        ) { m, _ -> "I am ${m.groupValues[1]} years old" },
        Rule(
            id = "years_old_missing_word",
            pattern = Regex("""\bi am (\d+) years\b(?!\s+old)""", RegexOption.IGNORE_CASE),
            tipKo = "나이는 'I am 10 years old'처럼 old까지 말해요.",
            tipEn = "Say 'years old' to tell your age."
        ) { m, _ -> "I am ${m.groupValues[1]} years old" },
        Rule(
            id = "yesterday_past",
            pattern = Regex("""\b(i|we|he|she|they) (go|eat|play|see|do|have|like|watch|read|study|swim|buy|drink) (.*?) yesterday\b""", RegexOption.IGNORE_CASE),
            tipKo = "yesterday가 있으면 동사를 과거형으로 바꿔요. (go → went, eat → ate)",
            tipEn = "With 'yesterday', use the past tense of the verb."
        ) { m, _ ->
            val s = m.groupValues[1].lowercase()
            val subj = subjectCase(s)
            val past = pastTense(m.groupValues[2].lowercase())
            "$subj $past ${m.groupValues[3].trim()} yesterday".trim()
        },
        Rule(
            id = "yesterday_before_subject",
            pattern = Regex("""\byesterday\b[,]?\s+(i|we|he|she|they) (go|eat|play|see|do|have|like|watch|read|study|swim|buy|drink)\b""", RegexOption.IGNORE_CASE),
            tipKo = "yesterday가 있으면 동사를 과거형으로 바꿔요.",
            tipEn = "With 'yesterday', use the past tense of the verb."
        ) { m, _ ->
            val subj = subjectCase(m.groupValues[1].lowercase())
            val past = pastTense(m.groupValues[2].lowercase())
            "$subj $past"
        },
        Rule(
            id = "be_plus_base_verb",
            pattern = Regex("""\bi am (go|eat|play|see|do|have|like|watch|read|study|swim|want|live)\b""", RegexOption.IGNORE_CASE),
            tipKo = "be동사(am)와 일반동사는 같이 쓰지 않아요. 'I go' 또는 'I am going'으로 말해요.",
            tipEn = "Don't put 'am' before a base verb. Say 'I go' or 'I am going'."
        ) { m, _ -> "I ${m.groupValues[1].lowercase()}" },
        Rule(
            id = "ing_without_be",
            pattern = Regex("""\bi (playing|eating|going|watching|reading|doing|having|swimming|studying|buying)\b""", RegexOption.IGNORE_CASE),
            tipKo = "지금 하는 일은 'I am + -ing'로 말해요.",
            tipEn = "For things happening now, use 'I am + -ing'."
        ) { m, _ -> "I am ${m.groupValues[1].lowercase()}" },
        Rule(
            id = "third_person_dont",
            pattern = Regex("""\b(he|she|it) don't\b""", RegexOption.IGNORE_CASE),
            tipKo = "he, she, it 뒤에는 doesn't를 써요.",
            tipEn = "Use 'doesn't' after he, she, or it."
        ) { m, _ -> "${subjectCase(m.groupValues[1].lowercase())} doesn't" },
        Rule(
            id = "third_person_have",
            pattern = Regex("""\b(he|she|it) have\b""", RegexOption.IGNORE_CASE),
            tipKo = "he, she, it 뒤에는 has를 써요.",
            tipEn = "Use 'has' after he, she, or it."
        ) { m, _ -> "${subjectCase(m.groupValues[1].lowercase())} has" },
        Rule(
            id = "third_person_verb_s",
            pattern = Regex("""(?<!doesn't |don't |can |will |to |didn't |does |did )\b(he|she|it) (play|like|go|eat|watch|read|want|live|love|study|swim)\b""", RegexOption.IGNORE_CASE),
            tipKo = "he, she, it 뒤 동사에는 -s를 붙여요. (plays, likes, goes)",
            tipEn = "Add -s to the verb after he, she, or it."
        ) { m, _ ->
            val subj = subjectCase(m.groupValues[1].lowercase())
            "$subj ${thirdPerson(m.groupValues[2].lowercase())}"
        },
        Rule(
            id = "very_verb",
            pattern = Regex("""\bi very (like|love|want|enjoy)\b""", RegexOption.IGNORE_CASE),
            tipKo = "'very'는 동사를 꾸미지 못해요. 'really like'처럼 말해요.",
            tipEn = "Say 'really like' instead of 'very like'."
        ) { m, _ -> "I really ${m.groupValues[1].lowercase()}" },
        Rule(
            id = "me_plus_adjective",
            pattern = Regex("""\bme (happy|sad|tired|hungry|angry|scared|bored|excited|fine|good|thirsty|sleepy|hot|cold|ok|okay|busy|full)\b""", RegexOption.IGNORE_CASE),
            tipKo = "주어는 I로 말하고 be동사를 넣어요. (Me happy → I am happy)",
            tipEn = "Say 'I am ...' instead of 'Me ...'."
        ) { m, _ -> "I am ${m.groupValues[1].lowercase()}" },
        Rule(
            id = "me_as_subject",
            pattern = Regex("""\bme (like|love|want|have|go|went|play|eat|think|need|see|make|got|know|am|is)\b""", RegexOption.IGNORE_CASE),
            tipKo = "주어로는 I를 써요. (Me like → I like)",
            tipEn = "Use 'I' as the subject: 'I like'."
        ) { m, _ -> "I ${m.groupValues[1].lowercase()}" },
        Rule(
            id = "negative_without_do",
            pattern = Regex("""\bi (no|not) (like|love|want|have|go|know|eat|play|see|think|understand)\b""", RegexOption.IGNORE_CASE),
            tipKo = "부정은 'don't + 동사'로 말해요. (I don't like)",
            tipEn = "Use 'don't' to say no: 'I don't like'."
        ) { m, _ -> "I don't ${m.groupValues[2].lowercase()}" },
        Rule(
            id = "go_place_missing_to",
            pattern = Regex("""\b(go|goes|going|went) (school|bed|class|work)\b""", RegexOption.IGNORE_CASE),
            tipKo = "장소 앞에는 to를 넣어요. (go to school)",
            tipEn = "Put 'to' before the place: 'go to school'."
        ) { m, _ -> "${m.groupValues[1].lowercase()} to ${m.groupValues[2].lowercase()}" },
        Rule(
            id = "want_to",
            pattern = Regex("""\b(want|need|hope|plan|try) (go|play|eat|see|study|read|watch|have|swim|buy)\b""", RegexOption.IGNORE_CASE),
            tipKo = "'want' 뒤에는 to를 넣어요. (want to go)",
            tipEn = "Put 'to' after want: 'want to go'."
        ) { m, _ -> "${m.groupValues[1].lowercase()} to ${m.groupValues[2].lowercase()}" },
        Rule(
            id = "much_countable",
            pattern = Regex("""\bmuch (friends|books|apples|bananas|things|games|toys|dogs|cats|sisters|brothers|pens|pencils|eggs|cookies|students)\b""", RegexOption.IGNORE_CASE),
            tipKo = "셀 수 있는 명사에는 'many'를 써요.",
            tipEn = "Use 'many' with countable nouns."
        ) { m, _ -> "many ${m.groupValues[1].lowercase()}" },
        Rule(
            id = "missing_article",
            pattern = Regex("""\bi have (?!a\b|an\b|the\b|my\b|your\b|his\b|her\b|our\b|their\b|no\b|some\b|any\b|one\b|two\b|three\b|four\b|five\b|six\b|seven\b|eight\b|nine\b|ten\b|many\b|much\b|a lot\b|lots\b)(dog|cat|sister|brother|friend|book|apple|toy|pencil|bike|ball|pet)\.?$""", RegexOption.IGNORE_CASE),
            tipKo = "하나를 말할 때는 a를 붙여요. (a dog, a friend)",
            tipEn = "Add 'a' before one thing: 'a dog'."
        ) { m, _ -> "I have a ${m.groupValues[1].lowercase()}." },
        Rule(
            id = "plural_after_number",
            pattern = Regex("""\b(two|three|four|five|six|seven|eight|nine|ten|many|some|a lot of) (sister|brother|friend|dog|cat|book|apple|banana|pencil|toy|game|year|month|day|hour|egg|cookie|hobby|subject|animal|bird|strawberry)\b""", RegexOption.IGNORE_CASE),
            tipKo = "하나보다 많으면 명사에 -s를 붙여요. (two sisters)",
            tipEn = "Use a plural noun after a number: 'two sisters'."
        ) { m, _ -> "${m.groupValues[1].lowercase()} ${plural(m.groupValues[2].lowercase())}" },
        Rule(
            id = "like_plural",
            pattern = Regex("""\b(like|love|hate) (apple|banana|strawberry|grape|orange|egg|cookie|toy|game|dog|cat)\b""", RegexOption.IGNORE_CASE),
            tipKo = "좋아하는 것 여러 개는 복수형으로 말해요. (like apples)",
            tipEn = "Talk about things you like in the plural: 'like apples'."
        ) { m, _ -> "${m.groupValues[1].lowercase()} ${plural(m.groupValues[2].lowercase())}" },
        Rule(
            id = "boring_vs_bored",
            pattern = Regex("""\b(i am|i) boring\b""", RegexOption.IGNORE_CASE),
            tipKo = "내가 지루하면 'I am bored'라고 해요.",
            tipEn = "Say 'I am bored' when you feel bored."
        ) { _, _ -> "I am bored" },
        Rule(
            id = "interesting_vs_interested",
            pattern = Regex("""\b(i am|i) interesting\b""", RegexOption.IGNORE_CASE),
            tipKo = "내가 흥미롭다면 'I am interested'라고 해요.",
            tipEn = "Say 'I am interested' about your feeling."
        ) { _, _ -> "I am interested" },
        Rule(
            id = "its_name",
            pattern = Regex("""\bit'?s name is\b""", RegexOption.IGNORE_CASE),
            tipKo = "소유를 말할 때는 'Its name is'로 아포스트로피 없이 써요.",
            tipEn = "Use 'Its name is' without an apostrophe for possession."
        ) { _, _ -> "Its name is" },
        Rule(
            id = "by_foot",
            pattern = Regex("""\bby foot\b""", RegexOption.IGNORE_CASE),
            tipKo = "걸어서 간다고 할 때는 'on foot'이라고 해요.",
            tipEn = "Say 'on foot', not 'by foot'."
        ) { _, _ -> "on foot" },
        Rule(
            id = "go_to_there",
            pattern = Regex("""\bgo to (there|home)\b""", RegexOption.IGNORE_CASE),
            tipKo = "there, home 앞에는 to를 쓰지 않아요. (go there, go home)",
            tipEn = "Don't use 'to' before there or home."
        ) { m, _ -> "go ${m.groupValues[1].lowercase()}" },
        Rule(
            id = "there_is_many",
            pattern = Regex("""\bthere is (many|some|a lot of)\b""", RegexOption.IGNORE_CASE),
            tipKo = "여러 개면 'There are'로 시작해요.",
            tipEn = "Use 'There are' for more than one thing."
        ) { m, _ -> "There are ${m.groupValues[1].lowercase()}" },
        Rule(
            id = "dont_spelling",
            pattern = Regex("""\b(dont|doesnt|didnt|cant|wont|im|ive)\b""", RegexOption.IGNORE_CASE),
            tipKo = "줄임말에는 아포스트로피(')를 넣어요. (don't, I'm)",
            tipEn = "Use an apostrophe in contractions: don't, I'm."
        ) { m, _ ->
            when (m.groupValues[1].lowercase()) {
                "dont" -> "don't"
                "doesnt" -> "doesn't"
                "didnt" -> "didn't"
                "cant" -> "can't"
                "wont" -> "won't"
                "im" -> "I'm"
                else -> "I've"
            }
        }
    )

    private val phrasebook: Map<String, String> = Phrasebook.meaningMap

    fun correct(rawInput: String): CorrectionResult {
        val original = rawInput.trim().replace(Regex("\\s+"), " ")
        if (original.isEmpty()) {
            return CorrectionResult("", "", false, "", "", "empty")
        }
        var text = original
        val matchedIds = mutableListOf<String>()
        var firstTipKo = ""
        var firstTipEn = ""

        for (rule in rules) {
            val match = rule.pattern.find(text) ?: continue
            val replaced = rule.apply(match, text)
            val candidate = text.replaceRange(match.range, replaced)
            if (candidate != text) {
                if (matchedIds.isEmpty()) {
                    firstTipKo = rule.tipKo
                    firstTipEn = rule.tipEn
                }
                matchedIds += rule.id
                text = candidate
            }
        }

        text = polish(text)

        // Only a grammar/word choice rule counts as "needs correction". A sentence that was already
        // natural except for capitalization or punctuation is simply polished without a correction card.
        val changed = matchedIds.isNotEmpty() && text != polish(original)
        val tipKo = if (matchedIds.isNotEmpty()) firstTipKo else ""
        val tipEn = if (matchedIds.isNotEmpty()) firstTipEn else ""
        val ruleId = matchedIds.firstOrNull() ?: "ok"
        val meaning = phrasebook[normalizeKey(text)] ?: ""
        return CorrectionResult(
            original = original,
            corrected = text,
            changed = changed,
            tipKo = tipKo,
            tipEn = tipEn,
            ruleId = ruleId,
            meaningKo = meaning
        )
    }

    /** Capitalizes sentence starts and standalone "i", fixes spacing and adds end punctuation. */
    fun polish(input: String): String {
        var text = input.trim().replace(Regex("\\s+"), " ")
        text = text.replace(Regex("\\s+([,.?!])"), "$1")
        text = text.replace(Regex("(?i)\\bi\\b"), "I")
        text = text.replace(Regex("(?i)\\bi'm\\b"), "I'm")
        text = text.replace(Regex("(?i)\\bi've\\b"), "I've")
        text = text.replace(Regex("(?i)\\bi'll\\b"), "I'll")
        text = text.replace(Regex("(?i)\\bi'd\\b"), "I'd")
        if (text.isNotEmpty()) {
            // Capitalize the first letter of every sentence.
            val sb = StringBuilder(text)
            var capNext = true
            for (i in sb.indices) {
                val c = sb[i]
                if (capNext && c.isLetter()) {
                    sb.setCharAt(i, c.uppercaseChar())
                    capNext = false
                } else if (c == '.' || c == '?' || c == '!') {
                    capNext = true
                }
            }
            text = sb.toString()
        }
        if (text.isNotEmpty() && text.last() !in charArrayOf('.', '?', '!')) {
            text += "."
        }
        return text
    }

    private fun subjectCase(lower: String): String = when (lower) {
        "i" -> "I"
        else -> lower.replaceFirstChar { it.uppercase() }
    }

    private fun pastTense(verb: String): String = when (verb) {
        "go" -> "went"
        "eat" -> "ate"
        "play" -> "played"
        "see" -> "saw"
        "do" -> "did"
        "have" -> "had"
        "like" -> "liked"
        "watch" -> "watched"
        "read" -> "read"
        "study" -> "studied"
        "swim" -> "swam"
        "buy" -> "bought"
        "drink" -> "drank"
        else -> "$verb" + "ed"
    }

    private fun thirdPerson(verb: String): String = when (verb) {
        "go" -> "goes"
        "have" -> "has"
        "do" -> "does"
        "study" -> "studies"
        "watch" -> "watches"
        else -> verb + "s"
    }

    private fun plural(noun: String): String = when (noun) {
        "hobby" -> "hobbies"
        "strawberry" -> "strawberries"
        "sister" -> "sisters"
        "brother" -> "brothers"
        "friend" -> "friends"
        "dog" -> "dogs"
        "cat" -> "cats"
        "book" -> "books"
        "apple" -> "apples"
        "banana" -> "bananas"
        "pencil" -> "pencils"
        "toy" -> "toys"
        "game" -> "games"
        "year" -> "years"
        "month" -> "months"
        "day" -> "days"
        "hour" -> "hours"
        "egg" -> "eggs"
        "cookie" -> "cookies"
        "subject" -> "subjects"
        "animal" -> "animals"
        "bird" -> "birds"
        "grape" -> "grapes"
        "orange" -> "oranges"
        else -> noun + "s"
    }

    companion object {
        fun normalizeKey(sentence: String): String =
            sentence.trim().lowercase().replace(Regex("[.!?]"), "").replace(Regex("\\s+"), " ")
    }
}
