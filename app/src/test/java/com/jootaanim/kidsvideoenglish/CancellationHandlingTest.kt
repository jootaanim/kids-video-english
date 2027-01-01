package com.jootaanim.kidsvideoenglish

import com.jootaanim.kidsvideoenglish.util.CancellationSafeTask
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CancellationHandlingTest {

    @Test
    fun cancellingATaskDoesNotReportAnError() = runTest {
        val errors = mutableListOf<Throwable>()
        var started = false
        val job = CancellationSafeTask.launch(this, onError = { errors += it }) {
            started = true
            delay(60_000)
        }
        runCurrent()
        assertTrue(started)
        job.cancel()
        runCurrent()
        assertTrue(job.isCancelled)
        assertTrue("Cancellation must not reach onError: $errors", errors.isEmpty())
    }

    @Test
    fun cancellationExceptionIsRethrownToCaller() = runTest {
        var reported: Throwable? = null
        val job = CancellationSafeTask.launch(this, onError = { reported = it }) {
            throw CancellationException("user cancelled")
        }
        runCurrent()
        assertTrue(job.isCancelled)
        assertEquals(null, reported)
    }

    @Test
    fun realFailureIsReported() = runTest {
        val errors = mutableListOf<Throwable>()
        val job = CancellationSafeTask.launch(this, onError = { errors += it }) {
            throw IllegalStateException("boom")
        }
        job.join()
        assertEquals(1, errors.size)
        assertEquals("boom", errors[0].message)
    }
}
