package com.jootaanim.kidsvideoenglish.ui

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Context
import android.content.res.ColorStateList
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import com.jootaanim.kidsvideoenglish.R
import kotlin.math.abs
import kotlin.math.roundToInt

/** Visual state of the microphone / call in the video English screen. */
enum class MicState { IDLE, LISTENING, THINKING, SPEAKING }

/**
 * Keeps the mic button, pulse ring, voice level meter and top status badge in sync with the real
 * microphone state so it is always obvious whether the mic is off, listening, thinking or the
 * tutor is speaking.
 */
class MicStateController(
    private val context: Context,
    private val btnMic: MaterialButton,
    private val micPulse: View,
    private val micLevelRow: LinearLayout,
    private val badgeWrap: View,
    private val badgeDot: View,
    private val badgeText: TextView
) {
    var state: MicState = MicState.IDLE
        private set

    var tutorName: String = ""
        private set

    var lastVoiceLevel: Float = 0f
        private set

    private val bars = mutableListOf<View>()
    private val pulseScaleX: ObjectAnimator
    private val pulseScaleY: ObjectAnimator
    private val pulseAlpha: ObjectAnimator
    private val dotBlink: ObjectAnimator

    val isListeningAnimationRunning: Boolean
        get() = pulseScaleX.isStarted || pulseScaleY.isStarted

    val isDotBlinking: Boolean
        get() = dotBlink.isStarted

    init {
        val density = context.resources.displayMetrics.density
        val red = ContextCompat.getColor(context, R.color.mic_listening)
        val barHeight = (20 * density).roundToInt()
        for (i in 0 until BAR_COUNT) {
            val bar = View(context).apply {
                background = ContextCompat.getDrawable(context, R.drawable.bg_eq_bar)
                backgroundTintList = ColorStateList.valueOf(red)
                layoutParams = LinearLayout.LayoutParams(
                    (4 * density).roundToInt(),
                    barHeight
                ).apply {
                    marginStart = (2.5f * density).roundToInt()
                    marginEnd = (2.5f * density).roundToInt()
                    gravity = Gravity.BOTTOM
                }
                pivotY = barHeight.toFloat()
                scaleY = MIN_BAR_SCALE
            }
            micLevelRow.addView(bar)
            bars += bar
        }

        pulseScaleX = ObjectAnimator.ofFloat(micPulse, View.SCALE_X, 1f, 1.32f).apply {
            duration = 900L
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.RESTART
        }
        pulseScaleY = ObjectAnimator.ofFloat(micPulse, View.SCALE_Y, 1f, 1.32f).apply {
            duration = 900L
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.RESTART
        }
        pulseAlpha = ObjectAnimator.ofFloat(micPulse, View.ALPHA, 0.9f, 0f).apply {
            duration = 900L
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.RESTART
        }
        dotBlink = ObjectAnimator.ofFloat(badgeDot, View.ALPHA, 1f, 0.2f).apply {
            duration = 520L
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
        }
    }

    /**
     * Applies [newState] to every mic-related view immediately.
     * [statusOverride] shows a custom one-line message in the badge with the state's colors.
     */
    fun render(newState: MicState, statusOverride: String? = null, tutorName: String? = null) {
        if (tutorName != null) this.tutorName = tutorName
        state = newState

        val primary = color(R.color.primary)
        val onPrimary = color(R.color.on_primary)
        val primarySoft = color(R.color.primary_soft)
        val primarySoftText = color(R.color.primary_soft_text)
        val warning = color(R.color.warning)
        val warningSoft = color(R.color.warning_soft)
        val warningText = darkenForText(warning)
        val red = color(R.color.mic_listening)
        val redSoft = color(R.color.mic_listening_soft)
        val redText = color(R.color.mic_listening_text)

        val buttonBg: Int
        val buttonFg: Int
        val badgeBg: Int
        val badgeFg: Int
        val dotColor: Int
        val iconRes: Int
        val buttonLabel: Int

        when (newState) {
            MicState.IDLE -> {
                buttonBg = primary
                buttonFg = onPrimary
                badgeBg = primarySoft
                badgeFg = primarySoftText
                dotColor = primarySoftText
                iconRes = R.drawable.ic_mic
                buttonLabel = R.string.call_mic
            }
            MicState.LISTENING -> {
                buttonBg = red
                buttonFg = context.getColor(R.color.on_primary)
                badgeBg = redSoft
                badgeFg = redText
                dotColor = red
                iconRes = R.drawable.ic_stop
                buttonLabel = R.string.call_mic_stop
            }
            MicState.THINKING -> {
                buttonBg = warningSoft
                buttonFg = warningText
                badgeBg = warningSoft
                badgeFg = warningText
                dotColor = warning
                iconRes = R.drawable.ic_mic
                buttonLabel = R.string.call_mic
            }
            MicState.SPEAKING -> {
                buttonBg = primarySoft
                buttonFg = primarySoftText
                badgeBg = primarySoft
                badgeFg = primarySoftText
                dotColor = primary
                iconRes = R.drawable.ic_mic
                buttonLabel = R.string.call_mic
            }
        }

        btnMic.backgroundTintList = ColorStateList.valueOf(buttonBg)
        btnMic.setTextColor(buttonFg)
        btnMic.setIconTint(ColorStateList.valueOf(buttonFg))
        btnMic.setIconResource(iconRes)
        btnMic.setText(buttonLabel)
        btnMic.isEnabled = newState != MicState.THINKING
        btnMic.alpha = if (newState == MicState.THINKING) 0.6f else 1f

        badgeWrap.backgroundTintList = ColorStateList.valueOf(badgeBg)
        badgeText.setTextColor(badgeFg)
        badgeDot.backgroundTintList = ColorStateList.valueOf(dotColor)

        badgeText.text = when {
            statusOverride != null -> statusOverride
            newState == MicState.IDLE -> context.getString(R.string.call_mic_idle_badge)
            newState == MicState.LISTENING -> context.getString(R.string.call_mic_listening_badge)
            newState == MicState.THINKING -> context.getString(R.string.call_mic_thinking_badge)
            else -> context.getString(R.string.call_mic_speaking_badge, this.tutorName)
        }

        val listening = newState == MicState.LISTENING
        micPulse.visibility = if (listening) View.VISIBLE else View.INVISIBLE
        micLevelRow.visibility = if (listening) View.VISIBLE else View.GONE
        if (listening) {
            startListeningAnimations()
        } else {
            stopListeningAnimations()
        }
    }

    /** Feeds the recognizer RMS (dB) into the moving voice level bars. */
    fun onRmsChanged(rmsDb: Float) {
        if (state != MicState.LISTENING) return
        val level = ((rmsDb + 2f) / 12f).coerceIn(0f, 1f)
        lastVoiceLevel = level
        val center = (bars.size - 1) / 2f
        bars.forEachIndexed { index, bar ->
            val distance = abs(index - center) / center
            val weight = 1f - distance * 0.65f
            bar.scaleY = MIN_BAR_SCALE + level * weight * (1f - MIN_BAR_SCALE)
        }
    }

    fun barScaleY(index: Int): Float = bars.getOrNull(index)?.scaleY ?: 0f

    fun stop() {
        stopListeningAnimations()
    }

    private fun startListeningAnimations() {
        try {
            if (!pulseScaleX.isStarted) pulseScaleX.start()
            if (!pulseScaleY.isStarted) pulseScaleY.start()
            if (!pulseAlpha.isStarted) pulseAlpha.start()
            if (!dotBlink.isStarted) dotBlink.start()
        } catch (_: Throwable) {
        }
    }

    private fun stopListeningAnimations() {
        try {
            pulseScaleX.cancel()
            pulseScaleY.cancel()
            pulseAlpha.cancel()
            dotBlink.cancel()
            micPulse.scaleX = 1f
            micPulse.scaleY = 1f
            micPulse.alpha = 0.9f
            badgeDot.alpha = 1f
            lastVoiceLevel = 0f
            bars.forEach { it.scaleY = MIN_BAR_SCALE }
        } catch (_: Throwable) {
        }
    }

    private fun color(res: Int): Int = ContextCompat.getColor(context, res)

    /** Warning amber is too bright on the soft amber background; darken slightly for text. */
    private fun darkenForText(color: Int): Int {
        val r = ((android.graphics.Color.red(color)) * 0.78f).roundToInt().coerceIn(0, 255)
        val g = ((android.graphics.Color.green(color)) * 0.62f).roundToInt().coerceIn(0, 255)
        val b = ((android.graphics.Color.blue(color)) * 0.25f).roundToInt().coerceIn(0, 255)
        return android.graphics.Color.rgb(r, g, b)
    }

    companion object {
        const val BAR_COUNT = 13
        const val MIN_BAR_SCALE = 0.15f
    }
}
