package com.jootaanim.kidsvideoenglish

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.jootaanim.kidsvideoenglish.data.ReviewSentence
import com.jootaanim.kidsvideoenglish.data.SessionRecord
import com.jootaanim.kidsvideoenglish.data.SessionStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SessionStoreTest {

    private fun session(id: String, endedAt: Long) = SessionRecord(
        id = id,
        tutorId = "emma",
        topicId = "food",
        startedAt = endedAt - 1000,
        endedAt = endedAt,
        sentences = listOf(ReviewSentence(original = "I like pizza", corrected = "I like pizza."))
    )

    @Test
    fun savesLoadsOrdersAndReplacesWithoutDuplicating() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = SessionStore(context)
        assertTrue(store.loadAll().isEmpty())

        assertTrue(store.save(session("a", 1000L)))
        assertTrue(store.save(session("b", 2000L)))
        val all = store.loadAll()
        assertEquals(2, all.size)
        assertEquals("b", all[0].id)
        assertEquals("a", all[1].id)

        // Saving the same id again must replace, not duplicate.
        assertTrue(store.save(session("a", 3000L)))
        val replaced = store.loadAll()
        assertEquals(2, replaced.size)
        assertEquals("a", replaced[0].id)
        assertEquals(3000L, replaced[0].endedAt)

        assertTrue(store.delete("a"))
        assertEquals(1, store.loadAll().size)
        assertEquals("b", store.loadAll()[0].id)
    }
}
