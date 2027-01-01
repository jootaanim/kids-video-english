package com.jootaanim.kidsvideoenglish.ui

import android.view.View
import android.view.Window
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding

/**
 * Edge-to-edge safe-area handling for Android 15+.
 *
 * The whole 3-tier root (content / banner slot / bottom tab bar) is padded once:
 * - top: status bar + display cutout
 * - bottom: max(navigation bar, IME keyboard)
 * The system bar areas show the root background, so nothing is drawn behind the clock,
 * camera cutout, task bar or keyboard, and the insets are consumed exactly once.
 */
object InsetsHelper {

    fun apply(root: View) {
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val top = insets.getInsets(
                WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.displayCutout()
            ).top
            val navBottom = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
            val imeBottom = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
            val bottom = maxOf(navBottom, imeBottom)
            view.updatePadding(top = top, bottom = bottom)
            WindowInsetsCompat.CONSUMED
        }
        ViewCompat.requestApplyInsets(root)
    }

    /** Dark icons on light surfaces, light icons on dark surfaces. */
    fun applySystemBarIcons(window: Window, light: Boolean) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.isAppearanceLightStatusBars = light
        controller.isAppearanceLightNavigationBars = light
    }
}
