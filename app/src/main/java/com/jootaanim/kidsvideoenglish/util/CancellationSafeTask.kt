package com.jootaanim.kidsvideoenglish.util

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Launches a task where coroutine cancellation is never reported as an error.
 * CancellationException is always rethrown; only real failures reach [onError].
 */
object CancellationSafeTask {

    fun launch(scope: CoroutineScope, onError: (Throwable) -> Unit, block: suspend () -> Unit): Job {
        return scope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                onError(e)
            }
        }
    }
}
