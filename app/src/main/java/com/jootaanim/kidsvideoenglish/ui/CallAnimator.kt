package com.jootaanim.kidsvideoenglish.ui

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Context
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import com.jootaanim.kidsvideoenglish.R

/**
 * Smooth 3D-tutor feeling during the call:
 * - gentle breathing scale on the portrait and pulsing ring
 * - equalizer bars that bounce while the tutor is speaking
 */
class CallAnimator(
    private val tutorView: View,
    private val ringView: View,
    private val eqRow: LinearLayout
) {

    private val context: Context = tutorView.context
    private val breatheScale: ObjectAnimator
    private val ringPulse: ObjectAnimator
    private val ringYAnimator: ObjectAnimator
    private var barAnimators: List<ObjectAnimator> = emptyList()
    private var speaking = false

    init {
        val density = context.resources.displayMetrics.density
        val bars = mutableListOf<ObjectAnimator>()
        val barViews = mutableListOf<View>()
        for (i in 0 until 5) {
            val bar = View(context).apply {
                background = context.getDrawable(R.drawable.bg_eq_bar)
                alpha = 0.35f
            }
            val params = LinearLayout.LayoutParams(
                (3 * density).toInt(),
                (12 * density).toInt()
            ).apply {
                marginStart = (1.6f * density).toInt()
                marginEnd = (1.6f * density).toInt()
                gravity = Gravity.BOTTOM
            }
            bar.layoutParams = params
            eqRow.addView(bar)
            barViews += bar
        }

        breatheScale = ObjectAnimator.ofFloat(tutorView, View.SCALE_X, 1f, 1.04f, 1f).apply {
            duration = 2600L
            repeatCount = ValueAnimator.INFINITE
        }
        // Scale Y with the same animator is easier via one animator on scaleX and one on scaleY:
        ringPulse = ObjectAnimator.ofFloat(ringView, View.SCALE_X, 0.96f, 1.04f).apply {
            duration = 2200L
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
        }
        breatheScale.addUpdateListener { anim ->
            val value = anim.animatedValue as Float
            tutorView.scaleY = value
        }
        val ringPulseY = ObjectAnimator.ofFloat(ringView, View.SCALE_Y, 0.96f, 1.04f).apply {
            duration = 2200L
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
        }
        ringYAnimator = ringPulseY

        for (i in 0 until 5) {
            val bar = barViews[i]
            val anim = ObjectAnimator.ofFloat(bar, View.SCALE_Y, 0.25f, 1f).apply {
                duration = 320L + i * 70L
                startDelay = i * 45L
                repeatCount = ValueAnimator.INFINITE
                repeatMode = ValueAnimator.REVERSE
            }
            bars += anim
        }
        barAnimators = bars
        barViews.forEach { it.pivotY = it.layoutParams.height.toFloat() }
    }

    fun startBreathing() {
        try {
            if (!breatheScale.isStarted) breatheScale.start()
            if (!ringPulse.isStarted) ringPulse.start()
            if (!ringYAnimator.isStarted) ringYAnimator.start()
        } catch (_: Throwable) {
        }
    }

    fun setSpeaking(isSpeaking: Boolean) {
        if (speaking == isSpeaking) return
        speaking = isSpeaking
        try {
            if (isSpeaking) {
                eqRow.visibility = View.VISIBLE
                barAnimators.forEach { if (!it.isStarted) it.start() }
            } else {
                barAnimators.forEach { it.cancel() }
                eqRow.visibility = View.VISIBLE
            }
        } catch (_: Throwable) {
        }
    }

    fun stop() {
        try {
            breatheScale.cancel()
            ringPulse.cancel()
            ringYAnimator.cancel()
            barAnimators.forEach { it.cancel() }
        } catch (_: Throwable) {
        }
        speaking = false
    }
}
