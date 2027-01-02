package com.jootaanim.kidsvideoenglish

import android.content.Context
import android.graphics.Paint
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import androidx.test.core.app.ApplicationProvider
import com.google.android.material.button.MaterialButton
import com.jootaanim.kidsvideoenglish.data.AppPrefs
import com.jootaanim.kidsvideoenglish.security.SettingsRepository
import com.jootaanim.kidsvideoenglish.ui.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * v1.2.2 feedback (screenshot): the call screen bottom buttons were clipped
 * ("이어 말하기" / "직접 입력해도" / "지우기"). The row now keeps every button on one line, uses
 * short labels and lets the input keep enough width on a 411dp phone.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-rKR-w411dp-h914dp-xxhdpi")
class CallInputRowLayoutTest {

    @Before
    fun clearPrefs() {
        val context: Context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences(AppPrefs.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private fun textWidthPx(view: MaterialButton): Float {
        val paint = Paint(view.paint).apply {
            textSize = view.textSize
            typeface = view.typeface
        }
        return paint.measureText(view.text.toString())
    }

    @Test
    fun bottomButtonsKeepTheirLabelOnOneLineInsideTheButton() {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        AppPrefs(activity).childName = "Ella"
        activity.findViewById<View>(R.id.btnStart).performClick()
        idle()
        val root = activity.findViewById<View>(R.id.root)
        root.measure(
            View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, 1080, 1920)

        val row = activity.findViewById<LinearLayout>(R.id.inputRow)
        val mic = activity.findViewById<MaterialButton>(R.id.btnMic)
        val input = activity.findViewById<EditText>(R.id.etInput)
        val clear = activity.findViewById<MaterialButton>(R.id.btnClear)
        val send = activity.findViewById<MaterialButton>(R.id.btnSend)

        for (button in listOf(mic, clear, send)) {
            assertEquals("one line label: ${button.text}", 1, button.maxLines)
            assertTrue("button is visible", button.visibility == View.VISIBLE)
            val available = button.width - button.paddingLeft - button.paddingRight
            val needed = textWidthPx(button)
            assertTrue(
                "\"${button.text}\" fits inside its button ($needed <= $available)",
                needed <= available
            )
            // Single-line layout height stays inside the button.
            assertTrue("button has a usable size", button.width > 0 && button.height > 0)
        }
        // The input keeps enough room for its short Korean hint.
        assertTrue("input width: ${input.width}", input.width >= 130)
        // Nothing spills outside the row width.
        val rowWidth = row.width
        var used = 0
        for (i in 0 until row.childCount) {
            val child = row.getChildAt(i)
            val margins = (child.layoutParams as? LinearLayout.LayoutParams)?.let {
                it.leftMargin + it.rightMargin
            } ?: 0
            used += child.width + margins
        }
        assertTrue("row children fit ($used <= $rowWidth)", used <= rowWidth + 2)
        assertEquals("대화 시작 직후 버튼은 종료가 아니라 말하기", "말하기", mic.text.toString())
        activity.finish()
    }

    @Test
    fun longContinueLabelIsShortenedInKorean() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("직접 입력", context.getString(R.string.call_input_hint))
        assertEquals("더 말하기", context.getString(R.string.call_continue_speaking))
        assertEquals("말하기", context.getString(R.string.call_mic))
    }
}
