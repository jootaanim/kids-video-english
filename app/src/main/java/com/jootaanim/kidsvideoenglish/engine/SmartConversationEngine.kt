package com.jootaanim.kidsvideoenglish.engine

/** Input for one offline reply turn. */
data class SmartContext(
    val tutorId: TutorId,
    val topicId: TopicId,
    val turnIndex: Int,
    val childText: String,
    val correction: CorrectionResult,
    val ageGroup: AgeGroup = AgeGroup.DEFAULT,
    val level: EnglishLevel = EnglishLevel.DEFAULT
)

/**
 * Offline, free conversation engine. It keeps a natural multi-turn flow per topic and English level,
 * reacts to known keywords, and folds the child's corrected sentence back into the reply.
 */
class SmartConversationEngine(
    private val scripts: Map<TopicId, Map<EnglishLevel, TopicScript>> = TopicScripts.all,
    private val keywordReplies: List<Pair<List<String>, Bilingual>> = TopicScripts.keywordReplies
) {

    private val praiseByLevel: Map<EnglishLevel, List<Pair<String, String>>> = mapOf(
        EnglishLevel.STARTER to listOf(
            "Great!" to "잘했어!",
            "Good job!" to "잘했어!",
            "Nice!" to "좋아!",
            "Well done!" to "잘했어!",
            "Super!" to "최고야!",
            "Yay!" to "신난다!"
        ),
        EnglishLevel.BEGINNER to listOf(
            "Great job!" to "잘했어!",
            "Awesome!" to "멋지다!",
            "Nice!" to "좋아!",
            "I like that!" to "그거 좋다!",
            "Well done!" to "잘했어!",
            "Cool!" to "멋져!"
        ),
        EnglishLevel.INTERMEDIATE to listOf(
            "Great job!" to "잘했어!",
            "That's a great point!" to "좋은 생각이야!",
            "I like your thinking!" to "생각이 멋지다!",
            "Well said!" to "잘 말했어!",
            "Interesting!" to "흥미롭다!",
            "Excellent!" to "훌륭해!"
        )
    )

    private val starterCorrectionHeads = listOf(
        "Good try! Say \"%s\". " to "좋은 시도야! \"%s\"라고 말해 보자. ",
        "Almost! Say \"%s\". " to "거의 다 왔어! \"%s\"라고 말해 보자. "
    )

    fun tutorName(tutorId: TutorId): String = tutorId.displayName

    fun opening(
        tutorId: TutorId,
        topicId: TopicId,
        level: EnglishLevel = EnglishLevel.DEFAULT,
        ageGroup: AgeGroup = AgeGroup.DEFAULT,
        customTopic: String = "",
        childName: String = "",
        customTopicKo: String = ""
    ): Bilingual {
        val name = childName.trim()
        val tutor = tutorName(tutorId)
        val greetingEn: String
        val greetingKo: String
        if (name.isNotEmpty()) {
            greetingEn = "Hi, $name! I'm $tutor. So happy to see you today!"
            greetingKo = "안녕, $name! 나는 ${tutor}야. 오늘 만나서 정말 반가워!"
        } else {
            greetingEn = "Hi! I'm $tutor."
            greetingKo = "안녕! 나는 ${tutor}야."
        }
        val customRaw = customTopic.trim()
        if (customRaw.isNotEmpty()) {
            // v1.2.0: a Korean topic is always spoken in English ("눈썰매" → "sledding").
            val customEn = TopicTranslator.toEnglish(customRaw)
            val koWording = customTopicKo.trim().ifEmpty {
                if (TopicTranslator.containsHangul(customRaw)) customRaw else ""
            }
            val koreanLine = if (koWording.isNotEmpty()) {
                "$greetingKo 오늘은 ${koWording}에 대해 이야기해 보자! 가장 좋아하는 게 뭐야?"
            } else {
                "$greetingKo 오늘은 ${customEn}에 대해 이야기해 보자! 가장 좋아하는 게 뭐야?"
            }
            return Bilingual(
                "$greetingEn Today let's talk about $customEn! What do you like most about it?",
                koreanLine
            )
        }
        val script = scriptFor(topicId, level)
        return Bilingual(
            "$greetingEn ${script.opening.en}",
            "$greetingKo ${script.opening.ko}"
        )
    }

    fun reply(ctx: SmartContext): Bilingual {
        val script = scriptFor(ctx.topicId, ctx.level)
        val praiseList = praiseByLevel.getValue(ctx.level)
        val (praiseEn, praiseKo) = praiseList[Math.floorMod(ctx.turnIndex, praiseList.size)]

        val keyword = findKeywordReply(ctx.childText)
        val nextPrompt = nextPrompt(script, ctx.turnIndex)

        if (keyword != null) {
            val changedHead = correctionHead(ctx.correction, ctx.level)
            val headEn = if (ctx.correction.changed) changedHead.first else "$praiseEn "
            val headKo = if (ctx.correction.changed) changedHead.second else "$praiseKo "
            return Bilingual(headEn + keyword.en, headKo + keyword.ko)
        }

        if (ctx.correction.changed) {
            val (headEn, headKo) = correctionHead(ctx.correction, ctx.level)
            return Bilingual(
                "$headEn$praiseEn ${nextPrompt.en}".trim(),
                "$headKo${nextPrompt.ko}".trim()
            )
        }

        return Bilingual("$praiseEn ${nextPrompt.en}".trim(), "$praiseKo ${nextPrompt.ko}".trim())
    }

    private fun correctionHead(correction: CorrectionResult, level: EnglishLevel): Pair<String, String> {
        if (!correction.changed) return "" to ""
        return when (level) {
            EnglishLevel.STARTER -> {
                val head = starterCorrectionHeads[Math.floorMod(correction.corrected.length, starterCorrectionHeads.size)]
                head.first.format(correction.corrected) to head.second.format(correction.corrected)
            }
            EnglishLevel.BEGINNER ->
                "Good try! We can say \"${correction.corrected}\" instead. " to
                    "좋은 시도야! \"${correction.corrected}\"라고 말하면 더 자연스러워. "
            EnglishLevel.INTERMEDIATE ->
                "Good try! A more natural way is \"${correction.corrected}\". " to
                    "좋은 시도야! 더 자연스러운 표현은 \"${correction.corrected}\"야. "
        }
    }

    fun nextPrompt(script: TopicScript, turnIndex: Int): Bilingual {
        return if (turnIndex < script.prompts.size) {
            script.prompts[turnIndex]
        } else {
            script.followUps[Math.floorMod(turnIndex - script.prompts.size, script.followUps.size)]
        }
    }

    fun findKeywordReply(childText: String): Bilingual? {
        val lower = childText.lowercase()
        return keywordReplies.firstOrNull { (words, _) ->
            words.any { word -> Regex("\\b${Regex.escape(word)}").containsMatchIn(lower) }
        }?.second
    }

    fun topicGuide(topicId: TopicId, level: EnglishLevel = EnglishLevel.DEFAULT): String =
        scriptFor(topicId, level).aiGuide

    fun scriptFor(topicId: TopicId, level: EnglishLevel): TopicScript =
        scripts.getValue(topicId).getValue(level)
}
