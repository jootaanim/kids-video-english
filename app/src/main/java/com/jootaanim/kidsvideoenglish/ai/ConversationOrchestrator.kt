package com.jootaanim.kidsvideoenglish.ai

import com.jootaanim.kidsvideoenglish.data.ReviewSentence
import com.jootaanim.kidsvideoenglish.data.ReviewSummaryBuilder
import com.jootaanim.kidsvideoenglish.engine.AgeGroup
import com.jootaanim.kidsvideoenglish.engine.Bilingual
import com.jootaanim.kidsvideoenglish.engine.CorrectionEngine
import com.jootaanim.kidsvideoenglish.engine.EnglishLevel
import com.jootaanim.kidsvideoenglish.engine.Phrasebook
import com.jootaanim.kidsvideoenglish.engine.SmartContext
import com.jootaanim.kidsvideoenglish.engine.SmartConversationEngine
import com.jootaanim.kidsvideoenglish.engine.TopicId
import com.jootaanim.kidsvideoenglish.engine.TutorId
import kotlinx.coroutines.CancellationException

/** Everything the engines need to know about the current call. */
data class CallContext(
    val tutorId: TutorId,
    val topicId: TopicId,
    val topicTitle: String,
    val ageGroup: AgeGroup = AgeGroup.DEFAULT,
    val level: EnglishLevel = EnglishLevel.DEFAULT,
    val customTopic: String = "",
    val childName: String = ""
)

/** Result of one child turn, already decided between AI and the offline engine. */
data class TurnOutcome(
    val tutorReply: String,
    val tutorReplyKo: String,
    val original: String,
    val corrected: String,
    val needsCorrection: Boolean,
    val meaningKo: String,
    val tipKo: String,
    val tipEn: String,
    val engine: String,
    val fallbackNotice: Boolean
)

/** Result of the end-of-session review summarization. */
data class SummaryOutcome(
    val sentences: List<ReviewSentence>,
    val overview: String?,
    val engine: String,
    val usedAi: Boolean
)

/**
 * Picks the active engine per turn:
 * - AI mode (OpenAI/Gemini) when configured, falling back to the offline smart engine on any error.
 * - Offline smart engine + rule-based correction otherwise.
 * Coroutine cancellation is always rethrown so cancelling a call never shows an error.
 */
class ConversationOrchestrator(
    private val corrector: CorrectionEngine = CorrectionEngine(),
    private val smart: SmartConversationEngine = SmartConversationEngine(),
    private val ai: ConversationAi? = null
) {

    fun opening(ctx: CallContext): Bilingual =
        smart.opening(ctx.tutorId, ctx.topicId, ctx.level, ctx.ageGroup, ctx.customTopic, ctx.childName)

    fun activeEngineName(): String = ai?.provider?.key ?: AiProvider.BUILT_IN.key

    fun tutorSystemPrompt(ctx: CallContext): String {
        val custom = ctx.customTopic.trim()
        val guide = if (custom.isNotEmpty()) {
            "the child's own chosen topic \"$custom\". Keep the conversation naturally on this topic and ask simple questions about it"
        } else {
            smart.topicGuide(ctx.topicId, ctx.level)
        }
        return AiPrompts.tutorSystemPrompt(
            tutorName = smart.tutorName(ctx.tutorId),
            tutorId = ctx.tutorId,
            topicTitle = if (custom.isNotEmpty()) custom else ctx.topicTitle,
            topicGuide = guide,
            ageGroup = ctx.ageGroup,
            level = ctx.level,
            childName = ctx.childName
        )
    }

    suspend fun respond(
        childText: String,
        ctx: CallContext,
        history: List<ChatTurn>,
        turnIndex: Int
    ): TurnOutcome {
        val trimmed = childText.trim()
        val engine = ai
        if (engine != null) {
            val aiResult = try {
                engine.nextTurn(tutorSystemPrompt(ctx), history, trimmed)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
            if (aiResult != null && aiResult.reply.isNotBlank()) {
                return fromAi(aiResult, trimmed, engine.provider.key)
            }
        }
        return fromBuiltIn(trimmed, ctx, turnIndex, fallbackNotice = engine != null)
    }

    private fun fromAi(result: AiTurnResult, childText: String, engineKey: String): TurnOutcome {
        val original = result.original.ifBlank { childText }
        val corrected = result.corrected.ifBlank { original }
        val needs = result.needsCorrection && corrected.trim() != original.trim()
        val correctedForReview = if (result.needsCorrection) corrected else corrected
        val meaning = result.correctedMeaningKo.ifBlank { Phrasebook.meaning(correctedForReview) }
        return TurnOutcome(
            tutorReply = result.reply.trim(),
            tutorReplyKo = result.koreanMeaning.trim(),
            original = original,
            corrected = correctedForReview,
            needsCorrection = needs,
            meaningKo = meaning,
            tipKo = result.tipKo.trim(),
            tipEn = "",
            engine = engineKey,
            fallbackNotice = false
        )
    }

    private fun fromBuiltIn(
        childText: String,
        ctx: CallContext,
        turnIndex: Int,
        fallbackNotice: Boolean
    ): TurnOutcome {
        val correction = corrector.correct(childText)
        val topicForReply = if (ctx.customTopic.isNotBlank()) TopicId.FREE_TALK else ctx.topicId
        val reply = smart.reply(
            SmartContext(
                tutorId = ctx.tutorId,
                topicId = topicForReply,
                turnIndex = turnIndex,
                childText = childText,
                correction = correction,
                ageGroup = ctx.ageGroup,
                level = ctx.level
            )
        )
        val meaning = correction.meaningKo.ifBlank { Phrasebook.meaning(correction.corrected) }
        return TurnOutcome(
            tutorReply = reply.en,
            tutorReplyKo = reply.ko,
            original = correction.original,
            corrected = correction.corrected,
            needsCorrection = correction.changed,
            meaningKo = meaning,
            tipKo = correction.tipKo,
            tipEn = correction.tipEn,
            engine = AiProvider.BUILT_IN.key,
            fallbackNotice = fallbackNotice
        )
    }

    /**
     * v1.1.3: the next tutor line after the child completes "Repeat After Me" (two correct repeats).
     * AI mode asks the provider for the next conversation question; free mode (or on AI failure)
     * uses the pending question from the offline topic script so the conversation always continues.
     * [turnIndex] is the call's turn counter after the original turn was counted (k + 1).
     */
    suspend fun continueAfterRepeat(
        ctx: CallContext,
        history: List<ChatTurn>,
        repeatedSentence: String,
        turnIndex: Int
    ): Bilingual {
        val engine = ai
        if (engine != null) {
            val continuationPrompt = tutorSystemPrompt(ctx) + "\n" + AiPrompts.repeatContinuationRule(repeatedSentence)
            val aiResult = try {
                engine.nextTurn(continuationPrompt, history, repeatedSentence)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
            val reply = aiResult?.reply?.trim().orEmpty()
            if (reply.isNotBlank()) {
                return Bilingual(reply, aiResult?.koreanMeaning?.trim().orEmpty())
            }
        }
        return nextOfflineQuestion(ctx, turnIndex)
    }

    /** The question the offline script has waiting for the child after the turn at [turnIndex]. */
    fun nextOfflineQuestion(ctx: CallContext, turnIndex: Int): Bilingual {
        val topicForReply = if (ctx.customTopic.isNotBlank()) TopicId.FREE_TALK else ctx.topicId
        val script = smart.scriptFor(topicForReply, ctx.level)
        return smart.nextPrompt(script, (turnIndex - 1).coerceAtLeast(0))
    }

    /**
     * Produces the sentence-by-sentence review. Uses the active AI engine when connected,
     * and fills in the offline meaning lookup otherwise. Never throws except on cancellation.
     */
    suspend fun summarize(sentences: List<ReviewSentence>, ctx: CallContext?): SummaryOutcome {
        val engine = ai
        if (engine != null && sentences.isNotEmpty()) {
            val result = try {
                engine.summarize(
                    AiPrompts.summarySystemPrompt(
                        ageGroup = ctx?.ageGroup ?: AgeGroup.DEFAULT,
                        level = ctx?.level ?: EnglishLevel.DEFAULT
                    ),
                    sentences
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
            if (result != null) {
                val merged = mergeSummary(sentences, result)
                return SummaryOutcome(
                    sentences = merged,
                    overview = result.overview.ifBlank { null },
                    engine = engine.provider.key,
                    usedAi = true
                )
            }
        }
        val filled = ReviewSummaryBuilder.fillMissingMeanings(sentences) { Phrasebook.meaning(it) }
        return SummaryOutcome(
            sentences = filled,
            overview = null,
            engine = AiProvider.BUILT_IN.key,
            usedAi = false
        )
    }

    private fun mergeSummary(sentences: List<ReviewSentence>, result: AiSummaryResult): List<ReviewSentence> {
        return sentences.mapIndexed { index, s ->
            val aiSentence = result.sentences.getOrNull(index)
            if (aiSentence == null || aiSentence.original.isBlank() ||
                !aiSentence.original.equals(s.original, ignoreCase = true)
            ) {
                if (s.meaningKo.isBlank()) s.copy(meaningKo = Phrasebook.meaning(s.corrected)) else s
            } else {
                val corrected = aiSentence.corrected.ifBlank { s.corrected }
                val needs = s.changed ||
                    (aiSentence.corrected.isNotBlank() && !aiSentence.corrected.equals(s.original, ignoreCase = true))
                val meaning = aiSentence.meaningKo.ifBlank { s.meaningKo.ifBlank { Phrasebook.meaning(corrected) } }
                val tip = aiSentence.tipKo.ifBlank { s.tipKo }
                s.copy(corrected = corrected, changed = needs, meaningKo = meaning, tipKo = tip)
            }
        }
    }
}
