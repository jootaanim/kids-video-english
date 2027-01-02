package com.jootaanim.kidsvideoenglish

import android.content.Context
import android.os.Looper
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.google.android.material.button.MaterialButton
import com.jootaanim.kidsvideoenglish.data.AppPrefs
import com.jootaanim.kidsvideoenglish.engine.RepeatPracticeTracker
import com.jootaanim.kidsvideoenglish.security.SettingsRepository
import com.jootaanim.kidsvideoenglish.ui.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.concurrent.TimeUnit

/**
 * v1.2.2 fix for the v1.2.1 finding: the offline correction reply printed the corrected sentence
 * twice ("Good try! We can say \"…\" instead. … Almost! Try saying: \"…\". Repeat after me!").
 * Now the guide line does not quote the sentence again when the reply already did.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-rKR-w411dp-h914dp-xxhdpi")
class CorrectionDisplayTest {

    @Before
    fun clearPrefs() {
        val context: Context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences(AppPrefs.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private fun settle() = shadowOf(Looper.getMainLooper()).idleFor(1500, TimeUnit.MILLISECONDS)

    private fun occurrences(text: String, part: String): Int {
        var count = 0
        var from = 0
        while (true) {
            val i = text.indexOf(part, from, ignoreCase = true)
            if (i < 0) break
            count++
            from = i + part.length
        }
        return count
    }

    @Test
    fun correctionLineNeverQuotesTheCorrectedSentenceTwice() {
        val natural = "I went to school yesterday."
        val offlineReply = "Good try! We can say \"$natural\" instead. Awesome! Where do you live?"
        val line = RepeatPracticeTracker.correctionLine(offlineReply, natural)
        assertEquals(1, occurrences(line, natural))
        assertEquals(1, occurrences(line, "Good try"))
        assertFalse("no second 'Almost! Try saying' quote: $line", line.contains("Almost! Try saying"))
        assertTrue("still asks the child to repeat: $line", line.contains("Repeat after me"))

        // AI reply that does not quote the sentence keeps the full guide line.
        val aiReply = "Nice try! Let's say it together."
        val aiLine = RepeatPracticeTracker.correctionLine(aiReply, natural)
        assertEquals(1, occurrences(aiLine, natural))
        assertTrue(aiLine.contains("Almost! Try saying"))
        assertTrue(aiLine.contains("Repeat after me"))

        // A blank reply is just the guide line.
        assertEquals(RepeatPracticeTracker.guideMessage(natural), RepeatPracticeTracker.correctionLine("", natural))
        // A reply that already asks to repeat is kept as is.
        val done = "Good try! We can say \"$natural\" instead. Repeat after me!"
        assertEquals(done, RepeatPracticeTracker.correctionLine(done, natural))
    }

    @Test
    fun offlineCorrectionReplyOnScreenShowsTheSentenceOnce() {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        activity.findViewById<View>(R.id.btnStart).performClick()
        idle()
        activity.findViewById<EditText>(R.id.etInput).setText("I go to school yesterday")
        activity.findViewById<MaterialButton>(R.id.btnSend).performClick()
        settle()

        val line = activity.findViewById<TextView>(R.id.tvTutorLine).text.toString()
        assertEquals("corrected sentence appears once: $line", 1, occurrences(line, "I went to school yesterday."))
        assertEquals("Good try appears once: $line", 1, occurrences(line, "Good try"))
        assertFalse("no duplicate 'Almost! Try saying': $line", line.contains("Almost! Try saying"))
        assertTrue("practice still starts: $line", line.contains("Repeat after me"))
        // The correction card is still shown with the corrected sentence.
        assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.cardCorrection).visibility)
        assertEquals("I went to school yesterday.", activity.findViewById<TextView>(R.id.tvCorrected).text.toString())
        activity.finish()
    }
}
