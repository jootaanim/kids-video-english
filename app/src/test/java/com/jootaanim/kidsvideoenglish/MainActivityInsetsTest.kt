package com.jootaanim.kidsvideoenglish

import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.core.graphics.Insets as CoreInsets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.jootaanim.kidsvideoenglish.ui.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Android 15+ edge-to-edge verification:
 * status bar (36dp) + display cutout (8dp) on top, navigation bar (48dp) at the bottom,
 * with a loaded 50dp banner. Content, banner slot, bottom tab bar and system bars must not overlap.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h914dp-xxhdpi")
class MainActivityInsetsTest {

    private fun topRelativeTo(view: View, ancestor: View): Int {
        var top = 0
        var current: View? = view
        while (current != null && current !== ancestor) {
            top += current.top
            current = current.parent as? View
        }
        return top
    }

    @Test
    fun statusBarCutoutNavBarBannerAndTabBarDoNotOverlap() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        val density = activity.resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()

        val root = activity.findViewById<View>(R.id.root)
        val contentContainer = activity.findViewById<View>(R.id.contentContainer)
        val bannerSlot = activity.findViewById<FrameLayout>(R.id.bannerSlot)
        val bottomNav = activity.findViewById<View>(R.id.bottomNav)
        val appTitle = activity.findViewById<View>(R.id.tvAppTitle)
        val screenHome = activity.findViewById<View>(R.id.screenHome)

        // Simulate a loaded 50dp AdMob banner in the dedicated slot.
        bannerSlot.visibility = View.VISIBLE
        bannerSlot.addView(View(activity), FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(50)))

        val insets = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.statusBars(), CoreInsets.of(0, dp(36), 0, 0))
            .setInsets(WindowInsetsCompat.Type.displayCutout(), CoreInsets.of(0, dp(8), 0, 0))
            .setInsets(WindowInsetsCompat.Type.navigationBars(), CoreInsets.of(0, 0, 0, dp(48)))
            .build()
        ViewCompat.dispatchApplyWindowInsets(root, insets)

        val width = 1080
        val height = 2400
        root.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, width, height)

        // 1. Safe-area padding is applied once on the root: top covers the status bar (36dp, max with 8dp cutout),
        // bottom covers the 48dp navigation bar.
        assertTrue("top padding ${root.paddingTop} < ${dp(36)}", root.paddingTop >= dp(36))
        assertTrue("bottom padding ${root.paddingBottom} < ${dp(48)}", root.paddingBottom >= dp(48))

        // 2. Header content starts below the status bar + cutout.
        assertTrue("App title sits under the system bars", topRelativeTo(appTitle, root) >= dp(36))
        assertTrue("Home screen starts inside safe area", topRelativeTo(screenHome, root) >= dp(36))

        // 3. Three vertical tiers stack without overlap.
        assertTrue("Banner height should be measured", bannerSlot.height >= dp(50))
        assertTrue(
            "Content (bottom=${contentContainer.bottom}) overlaps banner (top=${bannerSlot.top})",
            contentContainer.bottom <= bannerSlot.top
        )
        assertTrue(
            "Banner (bottom=${bannerSlot.bottom}) overlaps tab bar (top=${bottomNav.top})",
            bannerSlot.bottom <= bottomNav.top
        )

        // 4. Bottom tab bar stays above the navigation bar / task bar.
        assertTrue("Tab bar too short", bottomNav.height >= dp(60))
        assertTrue(
            "Tab bar (bottom=${bottomNav.bottom}) is under the navigation bar (limit=${height - dp(48)})",
            bottomNav.bottom <= height - dp(48)
        )
        assertTrue(bottomNav.bottom <= root.height - root.paddingBottom)

        // 5. Content area + banner + tab bar fill the padded root exactly (no clipped or lost space).
        val available = height - root.paddingTop - root.paddingBottom
        val used = contentContainer.height + bannerSlot.height + bottomNav.height
        assertEquals(available.toDouble(), used.toDouble(), dp(1).toDouble())
        assertEquals(width, bottomNav.width)

        // 6. Light system bar icons on the light surface.
        val insetsController = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
        assertTrue(insetsController.isAppearanceLightStatusBars)
        assertTrue(insetsController.isAppearanceLightNavigationBars)

        controller.pause().stop().destroy()
    }

    @Test
    fun largeDisplayCutoutIsRespected() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        val density = activity.resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()
        val root = activity.findViewById<View>(R.id.root)
        val insets = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.statusBars(), CoreInsets.of(0, dp(36), 0, 0))
            .setInsets(WindowInsetsCompat.Type.displayCutout(), CoreInsets.of(0, dp(44), 0, 0))
            .setInsets(WindowInsetsCompat.Type.navigationBars(), CoreInsets.of(0, 0, 0, dp(48)))
            .build()
        ViewCompat.dispatchApplyWindowInsets(root, insets)
        assertTrue(root.paddingTop >= dp(44))
        assertTrue(root.paddingBottom >= dp(48))
        controller.pause().stop().destroy()
    }

    @Test
    fun bannerGoneStillKeepsTabBarAboveNavigationBar() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        val density = activity.resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()

        val root = activity.findViewById<View>(R.id.root)
        val contentContainer = activity.findViewById<View>(R.id.contentContainer)
        val bannerSlot = activity.findViewById<View>(R.id.bannerSlot)
        val bottomNav = activity.findViewById<View>(R.id.bottomNav)

        bannerSlot.visibility = View.GONE

        val insets = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.statusBars(), CoreInsets.of(0, dp(36), 0, 0))
            .setInsets(WindowInsetsCompat.Type.displayCutout(), CoreInsets.of(0, dp(8), 0, 0))
            .setInsets(WindowInsetsCompat.Type.navigationBars(), CoreInsets.of(0, 0, 0, dp(48)))
            .setInsets(WindowInsetsCompat.Type.ime(), CoreInsets.of(0, 0, 0, dp(300)))
            .build()
        ViewCompat.dispatchApplyWindowInsets(root, insets)

        val width = 1080
        val height = 2400
        root.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, width, height)

        // With the keyboard open the root pads for the IME (300dp), which is larger than the 48dp nav bar.
        assertTrue(root.paddingBottom >= dp(300))
        assertEquals(0, bannerSlot.height)
        assertTrue(contentContainer.bottom <= bottomNav.top)
        assertTrue(bottomNav.bottom <= root.height - root.paddingBottom)

        controller.pause().stop().destroy()
    }
}
