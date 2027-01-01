package com.jootaanim.kidsvideoenglish

import android.content.Context
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.test.core.app.ApplicationProvider
import com.jootaanim.kidsvideoenglish.speech.SpeechController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * v1.1.2: speech recognition asks for several English candidates and waits longer for a child who
 * speaks slowly or pauses, instead of cutting off after the first guess.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SpeechRecognitionIntentTest {

    @Test
    fun recognitionIntentRequestsMultipleCandidatesAndLongerSilence() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val controller = SpeechController(context)
        try {
            val intent: Intent = controller.recognitionIntent()
            assertEquals(RecognizerIntent.ACTION_RECOGNIZE_SPEECH, intent.action)
            assertEquals("en-US", intent.getStringExtra(RecognizerIntent.EXTRA_LANGUAGE))
            assertEquals("en-US", intent.getStringExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE))
            assertTrue(intent.getBooleanExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false))
            assertEquals(5, intent.getIntExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 0))
            assertTrue(intent.getBooleanExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false))
            assertFalse("Cloud-quality recognition should be preferred", intent.getBooleanExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true))
            assertEquals(
                2500L,
                intent.getLongExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 0L)
            )
            assertEquals(
                1800L,
                intent.getLongExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 0L)
            )
            assertEquals(
                1500L,
                intent.getLongExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 0L)
            )
        } finally {
            controller.destroy()
        }
    }
}
