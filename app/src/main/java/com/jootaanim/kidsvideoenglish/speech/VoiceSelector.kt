package com.jootaanim.kidsvideoenglish.speech

/**
 * Which tutor voice to use. [FEMALE] is the bright English voice used by Emma, Mia and all four
 * animal friends (Coco, Bori, Ruby, Momo — v1.1.2 gives the animals a young, cute kid pitch on top
 * of the female voice); [MALE] is used by Leo and Max.
 */
enum class TutorVoiceGender { FEMALE, MALE }

/**
 * Plain, Android-free snapshot of an installed TTS voice (`android.speech.tts.Voice`), so the
 * selection rules in [VoiceSelector] can be unit tested on the JVM.
 */
data class VoiceOption(
    val name: String,
    val language: String,
    val country: String = "",
    val features: Set<String> = emptySet(),
    val requiresNetwork: Boolean = false
)

/** How the voice for a tutor was chosen. */
enum class VoiceMatch {
    /** A voice whose name/features clearly say male/female was found. */
    GENDER_KEYWORD,
    /** No gender hint, but the device offers another English voice: use a voice different from the other tutor. */
    DISTINCT_FALLBACK,
    /** The device has only one English voice, so both tutors share it and rely on pitch/rate. */
    SINGLE_VOICE_FALLBACK,
    /** No English voice at all: the engine default is used with the tutor's fallback pitch/rate. */
    NO_VOICES
}

data class VoiceSelection(
    val voiceName: String?,
    val pitch: Float,
    val rate: Float,
    val match: VoiceMatch,
    val isMaleVoice: Boolean
)

/**
 * v1.1.1: picks an actual installed English TTS voice for each tutor instead of only changing pitch.
 *
 * Before this, Leo (male tutor) kept the engine's default English voice, which is usually a female
 * voice on Android, so "he" sounded like a woman. Now a male voice is preferred for Leo/Max and, when
 * no male voice can be identified, they are guaranteed to pick a different voice from the female
 * tutors where the device offers more than one English voice, with a lower pitch as a last resort.
 *
 * v1.1.2: the four animal friends (Coco, Bori, Ruby, Momo) all select the FEMALE branch, so they
 * get the bright female English voice and their own higher kid pitch/rate (1.24f..1.46f) via
 * [preferredPitch]/[preferredRate]. For a FEMALE selection the preferred values are always
 * honoured, including the no-voice fallback.
 */
object VoiceSelector {

    // Natural pitch/rate when a voice that already matches the tutor's gender is selected.
    const val EMMA_PITCH = 1.05f
    const val EMMA_RATE = 0.98f
    const val LEO_MATCHED_PITCH = 0.96f
    const val LEO_MATCHED_RATE = 0.90f

    // Fallbacks when no gender-specific voice is available.
    const val LEO_DISTINCT_PITCH = 0.70f
    const val LEO_DISTINCT_RATE = 0.90f
    const val LEO_SINGLE_VOICE_PITCH = 0.68f
    const val LEO_SINGLE_VOICE_RATE = 0.90f

    private val FEMALE_WORDS = setOf("female", "woman")
    private val MALE_WORDS = setOf("male", "man", "guy")

    /** Known Google/Samsung TTS English female voice codes. */
    private val FEMALE_CODES = listOf("sfg", "tpf", "tpc", "iob", "iol", "gba", "gbc", "fis")
    private const val SAMSUNG_FEMALE_CODE = "smtf"

    /** Known Google/Samsung TTS English male voice codes (tpd, iom, iog, gbd, rjs, aub, aud). */
    private val MALE_CODES = listOf("tpd", "iom", "iog", "gbd", "rjs", "aub", "aud")
    private const val SAMSUNG_MALE_CODE = "smtm"

    /**
     * Chooses the voice, pitch and speech rate for [gender] from the device's installed [voices].
     * [preferredPitch]/[preferredRate] give each character its own personality when a matching
     * voice is found (e.g. bright Mia vs calm Leo); the low-pitch fallbacks for an unmatched male
     * voice ignore them so a male-sounding fallback is always guaranteed.
     */
    fun select(
        voices: List<VoiceOption>,
        gender: TutorVoiceGender,
        preferredPitch: Float? = null,
        preferredRate: Float? = null
    ): VoiceSelection {
        val candidates = englishCandidates(voices)
        if (candidates.isEmpty()) {
            return if (gender == TutorVoiceGender.FEMALE) {
                VoiceSelection(null, preferredPitch ?: EMMA_PITCH, preferredRate ?: EMMA_RATE, VoiceMatch.NO_VOICES, isMaleVoice = false)
            } else {
                VoiceSelection(null, LEO_SINGLE_VOICE_PITCH, LEO_SINGLE_VOICE_RATE, VoiceMatch.NO_VOICES, isMaleVoice = false)
            }
        }
        return if (gender == TutorVoiceGender.FEMALE) {
            selectFemale(candidates, preferredPitch, preferredRate)
        } else {
            selectMale(candidates, preferredPitch, preferredRate)
        }
    }

    private fun selectFemale(
        candidates: List<VoiceOption>,
        preferredPitch: Float?,
        preferredRate: Float?
    ): VoiceSelection {
        val female = candidates.firstOrNull { hintOf(it) == TutorVoiceGender.FEMALE }
        val picked = female ?: candidates.first()
        return VoiceSelection(
            voiceName = picked.name,
            pitch = preferredPitch ?: EMMA_PITCH,
            rate = preferredRate ?: EMMA_RATE,
            match = if (female != null) VoiceMatch.GENDER_KEYWORD else VoiceMatch.DISTINCT_FALLBACK,
            isMaleVoice = false
        )
    }

    private fun selectMale(
        candidates: List<VoiceOption>,
        preferredPitch: Float?,
        preferredRate: Float?
    ): VoiceSelection {
        val male = candidates.firstOrNull { hintOf(it) == TutorVoiceGender.MALE }
        if (male != null) {
            return VoiceSelection(
                voiceName = male.name,
                pitch = preferredPitch ?: LEO_MATCHED_PITCH,
                rate = preferredRate ?: LEO_MATCHED_RATE,
                match = VoiceMatch.GENDER_KEYWORD,
                isMaleVoice = true
            )
        }
        if (candidates.size >= 2) {
            // Guarantee a distinct voice from the female tutors: skip the voice they would take.
            val femalePick = selectFemale(candidates, preferredPitch, preferredRate).voiceName
            val distinct = candidates.firstOrNull { it.name != femalePick && hintOf(it) != TutorVoiceGender.FEMALE }
                ?: candidates.firstOrNull { it.name != femalePick }
                ?: candidates.last()
            return VoiceSelection(
                voiceName = distinct.name,
                pitch = LEO_DISTINCT_PITCH,
                rate = LEO_DISTINCT_RATE,
                match = VoiceMatch.DISTINCT_FALLBACK,
                isMaleVoice = false
            )
        }
        return VoiceSelection(
            voiceName = candidates.first().name,
            pitch = LEO_SINGLE_VOICE_PITCH,
            rate = LEO_SINGLE_VOICE_RATE,
            match = VoiceMatch.SINGLE_VOICE_FALLBACK,
            isMaleVoice = false
        )
    }

    /**
     * English voices only. On-device (offline) voices are preferred as a pool; a network voice is
     * considered only when the device has no offline English voice at all. Within the pool,
     * en-US comes first, then en-GB, then any other English locale.
     */
    internal fun englishCandidates(voices: List<VoiceOption>): List<VoiceOption> {
        val english = voices
            .filter { it.language.equals("en", ignoreCase = true) }
            .distinctBy { it.name.lowercase() }
        val offline = english.filter { !it.requiresNetwork }
        val pool = if (offline.isNotEmpty()) offline else english
        return pool.sortedBy { localeRank(it.country) }
    }

    private fun localeRank(country: String): Int = when (country.uppercase()) {
        "US" -> 0
        "GB", "UK" -> 1
        else -> 2
    }

    /**
     * Reads a gender hint from the voice's features or name. Female is checked first because the
     * word "female" contains "male" and "woman" contains "man".
     */
    internal fun hintOf(voice: VoiceOption): TutorVoiceGender? {
        val features = voice.features.map { it.lowercase() }
        val featureText = features.joinToString(" ")
        // Features such as "gender=male", "male", "gender=female", "female".
        if (featureText.contains("female") || featureText.contains("woman")) return TutorVoiceGender.FEMALE
        if (featureText.contains("male") || featureText.contains("man")) return TutorVoiceGender.MALE

        val lowerName = voice.name.lowercase()
        val tokens = lowerName.split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }
        if (tokens.any { it in FEMALE_WORDS } || lowerName.contains(SAMSUNG_FEMALE_CODE)) return TutorVoiceGender.FEMALE
        if (tokens.any { it in FEMALE_CODES }) return TutorVoiceGender.FEMALE

        if (tokens.any { it in MALE_WORDS } || lowerName.contains(SAMSUNG_MALE_CODE)) return TutorVoiceGender.MALE
        if (tokens.any { it in MALE_CODES }) return TutorVoiceGender.MALE
        return null
    }
}
