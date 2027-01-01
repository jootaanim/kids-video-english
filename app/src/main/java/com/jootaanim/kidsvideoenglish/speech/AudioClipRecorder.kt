package com.jootaanim.kidsvideoenglish.speech

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import java.io.File
import kotlin.math.sqrt

/**
 * v1.1.2: records the child's voice for API high-precision speech recognition.
 *
 * - Reuses the existing RECORD_AUDIO permission (no new permission needed).
 * - Records AAC in MPEG_4 at 16 kHz mono / 32 kbps to `cacheDir/stt_clip.m4a`.
 * - [stop] returns the clip bytes and immediately deletes the temporary file; the clip is only
 *   held in memory long enough to upload it to OpenAI/Gemini.
 * - Guards against runaway recordings with [maxDurationMs] (default 20 s) and cleans up safely on
 *   any error.
 * - Polls [MediaRecorder.getMaxAmplitude] and reports a recognizer-like dB value so the red mic
 *   button and the voice level bars keep moving during recording.
 */
class AudioClipRecorder(
    private val context: Context,
    private val maxDurationMs: Long = DEFAULT_MAX_DURATION_MS,
    private val amplitudePollMs: Long = DEFAULT_AMPLITUDE_POLL_MS
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startedAtMs = 0L
    private var pollRunnable: Runnable? = null
    private var amplitudeCallback: (Float) -> Unit = {}

    var isRecording: Boolean = false
        private set

    /**
     * Starts recording into `cacheDir/stt_clip.m4a`. Returns false (and cleans up) when the
     * recorder cannot start, so the caller can fall back to the device recognizer.
     */
    fun start(
        onAmplitude: (Float) -> Unit = {},
        onMaxDuration: () -> Unit = {}
    ): Boolean {
        releaseRecorder()
        deleteTempFile()
        amplitudeCallback = onAmplitude
        return try {
            val file = File(context.cacheDir, TEMP_FILE_NAME)
            if (file.exists()) file.delete()
            @Suppress("DEPRECATION")
            val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else MediaRecorder()
            rec.setAudioSource(MediaRecorder.AudioSource.MIC)
            rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            rec.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            rec.setAudioChannels(1)
            rec.setAudioSamplingRate(SAMPLE_RATE_HZ)
            rec.setAudioEncodingBitRate(BIT_RATE_BPS)
            rec.setOutputFile(file.absolutePath)
            rec.prepare()
            rec.start()
            recorder = rec
            outputFile = file
            startedAtMs = SystemClock.elapsedRealtime()
            isRecording = true
            scheduleAmplitudePoll(onMaxDuration)
            true
        } catch (t: Throwable) {
            cancel()
            false
        }
    }

    /**
     * Stops recording, releases the recorder and returns the recorded bytes. The temporary cache
     * file is deleted immediately. Returns null when nothing usable was recorded.
     */
    fun stop(): ByteArray? {
        val rec = recorder
        if (rec == null && !isRecording) {
            cancel()
            return null
        }
        var ok = true
        try {
            rec?.stop()
        } catch (t: Throwable) {
            ok = false
        }
        try {
            rec?.reset()
        } catch (_: Throwable) {
        }
        try {
            rec?.release()
        } catch (_: Throwable) {
        }
        recorder = null
        isRecording = false
        stopPolling()
        val file = outputFile
        outputFile = null
        val bytes = try {
            if (ok && file != null && file.isFile) file.readBytes() else null
        } catch (t: Throwable) {
            null
        } finally {
            try {
                file?.delete()
            } catch (_: Throwable) {
            }
        }
        return bytes?.takeIf { it.isNotEmpty() }
    }

    /** Stops and discards the current recording, deleting the temporary file. */
    fun cancel() {
        try {
            if (isRecording) recorder?.stop()
        } catch (_: Throwable) {
        }
        releaseRecorder()
        deleteTempFile()
        isRecording = false
    }

    /** Releases the MediaRecorder without touching the temp file (used on destroy). */
    fun release() {
        releaseRecorder()
        deleteTempFile()
        isRecording = false
    }

    private fun releaseRecorder() {
        stopPolling()
        try {
            recorder?.reset()
        } catch (_: Throwable) {
        }
        try {
            recorder?.release()
        } catch (_: Throwable) {
        }
        recorder = null
    }

    private fun deleteTempFile() {
        val file = outputFile ?: File(context.cacheDir, TEMP_FILE_NAME)
        try {
            if (file.exists()) file.delete()
        } catch (_: Throwable) {
        }
        outputFile = null
    }

    private fun scheduleAmplitudePoll(onMaxDuration: () -> Unit) {
        val runnable = object : Runnable {
            override fun run() {
                if (!isRecording) return
                try {
                    val amplitude = recorder?.maxAmplitude ?: 0
                    amplitudeCallback(amplitudeToRmsDb(amplitude))
                    if (SystemClock.elapsedRealtime() - startedAtMs >= maxDurationMs) {
                        pollRunnable = null
                        onMaxDuration()
                        return
                    }
                } catch (_: Throwable) {
                }
                if (isRecording) mainHandler.postDelayed(this, amplitudePollMs)
            }
        }
        pollRunnable = runnable
        mainHandler.postDelayed(runnable, amplitudePollMs)
    }

    private fun stopPolling() {
        pollRunnable?.let { mainHandler.removeCallbacks(it) }
        pollRunnable = null
        amplitudeCallback = {}
    }

    companion object {
        const val TEMP_FILE_NAME = "stt_clip.m4a"
        const val SAMPLE_RATE_HZ = 16_000
        const val BIT_RATE_BPS = 32_000
        const val DEFAULT_MAX_DURATION_MS = 20_000L
        const val DEFAULT_AMPLITUDE_POLL_MS = 100L
        private const val MAX_AMPLITUDE = 32_767f

        /**
         * Converts MediaRecorder's linear max amplitude (0..32767) to the recognizer-style dB
         * scale (-2..10) that [com.jootaanim.kidsvideoenglish.ui.MicStateController.onRmsChanged]
         * expects, with a square root curve so quiet voices still move the level bars.
         */
        fun amplitudeToRmsDb(maxAmplitude: Int): Float {
            if (maxAmplitude <= 0) return -2f
            val normalized = sqrt((maxAmplitude.toFloat() / MAX_AMPLITUDE).coerceIn(0f, 1f))
            return normalized * 12f - 2f
        }
    }
}
