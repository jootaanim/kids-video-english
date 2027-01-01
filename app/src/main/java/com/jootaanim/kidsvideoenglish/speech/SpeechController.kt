package com.jootaanim.kidsvideoenglish.speech

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import java.util.Locale

/**
 * Text-to-speech (English tutor voice) and speech-to-text (child's answer) wrapper.
 * All callbacks are delivered on the main thread. No exception escapes to the UI.
 */
class SpeechController(private val appContext: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var ttsStatus = -1
    private var pendingSpeak: (() -> Unit)? = null
    private var voiceOptions: List<VoiceOption> = emptyList()
    @Volatile
    private var lastSelection: VoiceSelection? = null
    private var recognizer: SpeechRecognizer? = null
    private var listening = false

    /**
     * Speaks [text] with the tutor voice for [gender]. The actual installed English voice is chosen
     * by [VoiceSelector] (male voice for Leo, female voice for Emma) and pitch/rate follow that
     * choice, so Leo no longer uses the engine's default (usually female) voice.
     */
    fun speak(
        text: String,
        gender: TutorVoiceGender,
        preferredPitch: Float? = null,
        preferredRate: Float? = null,
        onStart: () -> Unit = {},
        onDone: () -> Unit = {},
        onUnavailable: () -> Unit = {}
    ) {
        if (text.isBlank()) {
            onDone()
            return
        }
        val engine = tts
        when {
            engine != null && ttsStatus == TextToSpeech.SUCCESS -> utter(engine, text, gender, preferredPitch, preferredRate, onStart, onDone, onUnavailable)
            engine != null && ttsStatus == TextToSpeech.ERROR -> onUnavailable()
            engine != null -> pendingSpeak = { utter(engine, text, gender, preferredPitch, preferredRate, onStart, onDone, onUnavailable) }
            else -> {
                pendingSpeak = { utter(tts, text, gender, preferredPitch, preferredRate, onStart, onDone, onUnavailable) }
                try {
                    tts = TextToSpeech(appContext) { status ->
                        mainHandler.post {
                            ttsStatus = status
                            val action = pendingSpeak
                            pendingSpeak = null
                            if (status == TextToSpeech.SUCCESS) {
                                try {
                                    tts?.language = Locale.US
                                } catch (_: Exception) {
                                }
                                refreshVoices()
                                action?.invoke()
                            } else {
                                onUnavailable()
                            }
                        }
                    }
                } catch (t: Throwable) {
                    pendingSpeak = null
                    onUnavailable()
                }
            }
        }
    }

    /**
     * Reads the installed voices from the engine. Called after init; if the engine reports voices
     * later, [utter] retries the read when its snapshot is empty.
     */
    private fun refreshVoices() {
        val engine = tts ?: return
        try {
            val installed: Collection<Voice>? = engine.voices
            if (!installed.isNullOrEmpty()) {
                voiceOptions = installed.map { voice ->
                    VoiceOption(
                        name = voice.name.orEmpty(),
                        language = voice.locale?.language.orEmpty(),
                        country = voice.locale?.country.orEmpty(),
                        features = voice.features?.map { it.lowercase() }?.toSet().orEmpty(),
                        requiresNetwork = voice.isNetworkConnectionRequired
                    )
                }
            }
        } catch (_: Throwable) {
        }
    }

    /** The last voice/pitch/rate actually applied to a [speak] call (diagnostics and tests). */
    internal fun lastVoiceSelection(): VoiceSelection? = lastSelection

    private fun utter(
        engine: TextToSpeech?,
        text: String,
        gender: TutorVoiceGender,
        preferredPitch: Float?,
        preferredRate: Float?,
        onStart: () -> Unit,
        onDone: () -> Unit,
        onUnavailable: () -> Unit
    ) {
        if (engine == null) {
            onUnavailable()
            return
        }
        try {
            if (voiceOptions.isEmpty()) refreshVoices()
            val selection = VoiceSelector.select(voiceOptions, gender, preferredPitch, preferredRate)
            lastSelection = selection
            applyVoice(engine, selection.voiceName)
            engine.setPitch(selection.pitch.coerceIn(0.5f, 2.0f))
            engine.setSpeechRate(selection.rate.coerceIn(0.5f, 2.0f))
            val utteranceId = "utt_${System.nanoTime()}"
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) {
                    if (id == utteranceId) mainHandler.post { onStart() }
                }

                override fun onDone(id: String?) {
                    if (id == utteranceId) mainHandler.post { onDone() }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(id: String?) {
                    if (id == utteranceId) mainHandler.post { onDone() }
                }
            })
            val result = engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
            if (result == TextToSpeech.ERROR) onUnavailable()
        } catch (t: Throwable) {
            onUnavailable()
        }
    }

    /** Applies the chosen voice by name when the engine still offers it; otherwise leaves the default. */
    private fun applyVoice(engine: TextToSpeech, voiceName: String?) {
        if (voiceName.isNullOrBlank()) return
        try {
            val installed: Collection<Voice>? = engine.voices
            val target = installed?.firstOrNull { it.name == voiceName }
            if (target != null) {
                engine.voice = target
            }
        } catch (_: Throwable) {
        }
    }

    fun stopSpeaking() {
        try {
            tts?.stop()
        } catch (_: Throwable) {
        }
    }

    /**
     * Starts English speech recognition with live partial results so the UI can show the recognized
     * English text immediately while the child is still speaking.
     *
     * v1.1.2: requests up to 5 candidates and picks the best one with [RecognitionCandidatePicker].
     * When [targetHint] is given (Repeat After Me), the candidate closest to the corrected sentence
     * wins; otherwise the most confident English candidate wins.
     */
    fun listen(
        onResult: (String) -> Unit,
        onError: () -> Unit,
        onReadyForSpeech: () -> Unit = {},
        onBeginningOfSpeech: () -> Unit = {},
        onRmsChanged: (Float) -> Unit = {},
        onEndOfSpeech: () -> Unit = {},
        onPartialResult: (String) -> Unit = {},
        targetHint: String? = null
    ) {
        try {
            if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
                onError()
                return
            }
            val rec = recognizer ?: SpeechRecognizer.createSpeechRecognizer(appContext).also { recognizer = it }
            rec.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    mainHandler.post { onReadyForSpeech() }
                }

                override fun onBeginningOfSpeech() {
                    mainHandler.post { onBeginningOfSpeech() }
                }

                override fun onRmsChanged(rmsdB: Float) {
                    mainHandler.post { onRmsChanged(rmsdB) }
                }

                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    mainHandler.post { onEndOfSpeech() }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val texts = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val partial = texts?.firstOrNull()?.trim().orEmpty()
                    if (partial.isNotEmpty()) {
                        mainHandler.post { onPartialResult(partial) }
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}

                override fun onResults(results: Bundle?) {
                    listening = false
                    val texts = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                    val scores = results?.getFloatArray(SpeechRecognizer.CONFIDENCE_SCORES)?.toList()
                    val picked = RecognitionCandidatePicker.pick(texts, scores, targetHint)
                    mainHandler.post {
                        if (picked.isNotEmpty()) onResult(picked) else onError()
                    }
                }

                override fun onError(error: Int) {
                    listening = false
                    mainHandler.post { onError() }
                }
            })
            rec.startListening(recognitionIntent())
            listening = true
        } catch (t: Throwable) {
            listening = false
            onError()
        }
    }

    /**
     * Recognizer intent tuned for children's English (v1.1.2): live partial results, US English
     * only, up to 5 candidates with confidence scores, cloud-quality recognition preferred, and
     * longer silence waits so a child who speaks slowly or pauses is not cut off mid-sentence.
     */
    internal fun recognitionIntent(): Intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US")
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "en-US")
        putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, true)
        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false)
        putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2500L)
        putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1800L)
        putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 1500L)
    }

    fun stopListening() {
        try {
            if (listening) recognizer?.cancel()
        } catch (_: Throwable) {
        }
        listening = false
    }

    val isListening: Boolean get() = listening

    fun destroy() {
        stopListening()
        stopSpeaking()
        try {
            tts?.shutdown()
        } catch (_: Throwable) {
        }
        tts = null
        voiceOptions = emptyList()
        try {
            recognizer?.destroy()
        } catch (_: Throwable) {
        }
        recognizer = null
    }
}
