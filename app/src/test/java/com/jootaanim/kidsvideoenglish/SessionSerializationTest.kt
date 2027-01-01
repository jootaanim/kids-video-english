package com.jootaanim.kidsvideoenglish

import com.jootaanim.kidsvideoenglish.data.ReviewSentence
import com.jootaanim.kidsvideoenglish.data.SessionJson
import com.jootaanim.kidsvideoenglish.data.SessionRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionSerializationTest {

    private fun sample(id: String = "s1") = SessionRecord(
        id = id,
        tutorId = "emma",
        topicId = "school",
        startedAt = 1_700_000_000_000L,
        endedAt = 1_700_000_600_000L,
        overview = "오늘은 2문장을 이야기했어요.",
        engine = "builtin",
        sentences = listOf(
            ReviewSentence(
                original = "I go to school yesterday",
                corrected = "I went to school yesterday.",
                meaningKo = "나는 어제 학교에 갔어요.",
                tipKo = "yesterday가 있으면 과거형을 써요.",
                changed = true,
                tutorLine = "Good try! We can say \"I went to school yesterday.\" instead.",
                tutorLineKo = "좋은 시도야!",
                atMillis = 1_700_000_100_000L
            ),
            ReviewSentence(
                original = "I like apples.",
                corrected = "I like apples.",
                meaningKo = "나는 사과를 좋아해요.",
                changed = false,
                tutorLine = "Great job! What is your favorite food?",
                atMillis = 1_700_000_200_000L
            )
        )
    )

    @Test
    fun roundTripPreservesAllFields() {
        val original = listOf(sample("s1"), sample("s2"))
        val encoded = SessionJson.encode(original)
        val decoded = SessionJson.decode(encoded)
        assertEquals(original, decoded)
        assertEquals(2, decoded[0].sentences.size)
        assertEquals(1, decoded[0].correctedCount)
        assertTrue(decoded[0].sentences[0].changed)
        assertFalse(decoded[0].sentences[1].changed)
    }

    @Test
    fun sessionWithAgeAndLevelRoundTrips() {
        val session = sample("v11").copy(ageGroup = "age_8_9", level = "intermediate")
        val decoded = SessionJson.decode(SessionJson.encode(listOf(session)))
        assertEquals(1, decoded.size)
        assertEquals(session, decoded[0])
        assertEquals("age_8_9", decoded[0].ageGroup)
        assertEquals("intermediate", decoded[0].level)
    }

    @Test
    fun legacyV100SessionJsonWithoutAgeLevelStillDecodes() {
        // Exact shape written by v1.0.0: no ageGroup / level keys at all.
        val legacy = "[" +
            "{\"id\":\"old1\",\"tutorId\":\"leo\",\"topicId\":\"food\",\"startedAt\":1700000000000,\"endedAt\":1700000300000," +
            "\"overview\":\"오늘은 1문장을 이야기했어요.\",\"engine\":\"builtin\"," +
            "\"sentences\":[{\"original\":\"I like pizza\",\"corrected\":\"I like pizza.\",\"meaningKo\":\"나는 피자를 좋아해요.\"," +
            "\"tipKo\":\"\",\"changed\":true,\"tutorLine\":\"Great job!\",\"tutorLineKo\":\"잘했어!\",\"atMillis\":1700000100000}]}" +
            "]"
        val decoded = SessionJson.decode(legacy)
        assertEquals(1, decoded.size)
        val s = decoded[0]
        assertEquals("old1", s.id)
        assertEquals("leo", s.tutorId)
        assertEquals("food", s.topicId)
        assertEquals(1, s.sentences.size)
        assertEquals("I like pizza.", s.sentences[0].corrected)
        assertEquals("", s.ageGroup)
        assertEquals("", s.level)
        assertEquals(1, s.correctedCount)
    }

    @Test
    fun malformedJsonReturnsEmptyListInsteadOfCrashing() {
        assertTrue(SessionJson.decode(null).isEmpty())
        assertTrue(SessionJson.decode("").isEmpty())
        assertTrue(SessionJson.decode("not json at all").isEmpty())
        assertTrue(SessionJson.decode("{\"id\":\"x\"}").isEmpty())
        assertTrue(SessionJson.decode("[1,2,3]").isEmpty())
    }

    @Test
    fun malformedEntriesAreSkipped() {
        val raw = "[" +
            "{\"id\":\"good\",\"tutorId\":\"leo\",\"topicId\":\"food\",\"startedAt\":1,\"endedAt\":2,\"sentences\":[{\"original\":\"Hi\",\"corrected\":\"Hi.\"}]}," +
            "{\"tutorId\":\"leo\"}," +
            "42" +
            "]"
        val decoded = SessionJson.decode(raw)
        assertEquals(1, decoded.size)
        assertEquals("good", decoded[0].id)
        assertEquals("Hi.", decoded[0].sentences[0].corrected)
    }
}
