package com.jootaanim.kidsvideoenglish

import com.jootaanim.kidsvideoenglish.engine.RepeatPracticeTracker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.1.1: Repeat After Me practice — 65% word similarity counts as a success, two successes finish,
 * a less accurate attempt retries the same round, and Skip ends practice immediately.
 */
class RepeatPracticeTrackerTest {

    @Test
    fun normalizationIgnoresCaseAndPunctuation() {
        assertEquals(1.0, RepeatPracticeTracker.similarity("I went to school yesterday.", " i went to school yesterday "), 0.0001)
        assertEquals(
            listOf("i", "went", "to", "school", "yesterday"),
            RepeatPracticeTracker.words("I went, to school — yesterday!")
        )
    }

    @Test
    fun sixtyFivePercentIsTheExactSuccessBoundary() {
        val target = "one two three four five six seven eight nine ten eleven twelve thirteen fourteen fifteen sixteen seventeen eighteen nineteen twenty"
        val thirteen = "one two three four five six seven eight nine ten eleven twelve thirteen"
        val twelve = "one two three four five six seven eight nine ten eleven twelve"
        assertEquals(0.65, RepeatPracticeTracker.similarity(target, thirteen), 0.0001)
        assertEquals(0.60, RepeatPracticeTracker.similarity(target, twelve), 0.0001)

        val successTracker = RepeatPracticeTracker()
        successTracker.start(target)
        val ok = successTracker.submit(thirteen)
        assertEquals(RepeatPracticeTracker.Outcome.SUCCESS, ok.outcome)
        assertEquals(1, ok.counted)
        assertEquals(2, ok.total)

        val retryTracker = RepeatPracticeTracker()
        retryTracker.start(target)
        val low = retryTracker.submit(twelve)
        assertEquals(RepeatPracticeTracker.Outcome.RETRY, low.outcome)
        assertEquals(0, low.counted)
    }

    @Test
    fun guideMessageAsksChildToRepeat() {
        val tracker = RepeatPracticeTracker()
        val guide = tracker.start("I went to school yesterday.")
        assertEquals("Almost! Try saying: \"I went to school yesterday.\". Repeat after me!", guide)
        assertTrue(guide.contains("Repeat after me!"))
        assertTrue(tracker.isActive)
        assertEquals(0, tracker.successes)
        assertEquals(2, tracker.total)
    }

    @Test
    fun oneSuccessThenSecondSuccessCompletesPractice() {
        val tracker = RepeatPracticeTracker()
        tracker.start("I went to school yesterday.")

        val first = tracker.submit("I went to school yesterday")
        assertEquals(RepeatPracticeTracker.Outcome.SUCCESS, first.outcome)
        assertEquals(1, first.counted)
        assertEquals("Great job! One more time: \"I went to school yesterday.\"", first.message)
        assertTrue(tracker.isActive)

        val second = tracker.submit("I went to school yesterday.")
        assertEquals(RepeatPracticeTracker.Outcome.COMPLETED, second.outcome)
        assertEquals(2, second.counted)
        assertEquals("Awesome! You said it twice perfectly!", second.message)
        assertFalse("Practice ends after 2 successes", tracker.isActive)

        // Sending again after completion is not scored as practice.
        val after = tracker.submit("I went to school yesterday.")
        assertEquals(RepeatPracticeTracker.Outcome.INACTIVE, after.outcome)
    }

    @Test
    fun wrongAttemptKeepsSameRoundAndRetryMessage() {
        val tracker = RepeatPracticeTracker()
        tracker.start("I went to school yesterday.")
        tracker.submit("I went to school yesterday")
        assertEquals(1, tracker.successes)

        val wrong = tracker.submit("banana")
        assertEquals(RepeatPracticeTracker.Outcome.RETRY, wrong.outcome)
        assertEquals(1, wrong.counted)
        assertEquals("Nice try! Listen once more: \"I went to school yesterday.\"", wrong.message)
        assertTrue(tracker.isActive)

        val wrongAgain = tracker.submit("I goed to school")
        assertEquals(RepeatPracticeTracker.Outcome.RETRY, wrongAgain.outcome)
        assertEquals(1, tracker.successes)

        val done = tracker.submit("I went to school yesterday")
        assertEquals(RepeatPracticeTracker.Outcome.COMPLETED, done.outcome)
        assertFalse(tracker.isActive)
    }

    @Test
    fun skipEndsPracticeImmediately() {
        val tracker = RepeatPracticeTracker()
        tracker.start("I have a dog.")
        tracker.submit("I have a dog")
        assertTrue(tracker.isActive)

        tracker.skip()
        assertFalse(tracker.isActive)
        assertEquals(0, tracker.successes)
        assertEquals(RepeatPracticeTracker.Outcome.INACTIVE, tracker.submit("I have a dog.").outcome)
    }

    @Test
    fun emptyTargetOrSpeechIsNeverASuccess() {
        assertEquals(0.0, RepeatPracticeTracker.similarity("", "hello"), 0.0001)
        assertEquals(0.0, RepeatPracticeTracker.similarity("hello", ""), 0.0001)
    }
}
