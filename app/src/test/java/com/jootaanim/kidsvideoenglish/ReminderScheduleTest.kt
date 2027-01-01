package com.jootaanim.kidsvideoenglish

import com.jootaanim.kidsvideoenglish.reminder.ReminderSchedule
import com.jootaanim.kidsvideoenglish.reminder.ReminderSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

/** Pure next-reminder calculation tests (no Android). */
class ReminderScheduleTest {

    private val zone = ZoneId.of("Asia/Seoul")

    private fun at(year: Int, month: Int, day: Int, hour: Int, minute: Int, second: Int = 0): Long =
        ZonedDateTime.of(year, month, day, hour, minute, second, 0, zone).toInstant().toEpochMilli()

    private fun local(millis: Long): ZonedDateTime =
        java.time.Instant.ofEpochMilli(millis).atZone(zone)

    @Test
    fun sanity20270101IsFriday() {
        assertEquals(5, local(at(2027, 1, 1, 12, 0)).dayOfWeek.value)
    }

    @Test
    fun sameDayWhenTimeHasNotPassed() {
        val now = at(2027, 1, 1, 18, 0) // Friday 18:00
        val next = ReminderSchedule.nextTrigger(now, zone, 19, 0, ReminderSettings.WEEKDAYS_MASK)!!
        assertEquals(at(2027, 1, 1, 19, 0), next)
    }

    @Test
    fun pastTimeSkipsToNextSelectedWeekdayOverTheWeekend() {
        val now = at(2027, 1, 1, 20, 0) // Friday 20:00, already past 19:00
        val next = ReminderSchedule.nextTrigger(now, zone, 19, 0, ReminderSettings.WEEKDAYS_MASK)!!
        val z = local(next)
        assertEquals(1, z.monthValue)
        assertEquals(4, z.dayOfMonth) // Monday
        assertEquals(19, z.hour)
        assertEquals(0, z.minute)
    }

    @Test
    fun saturdayDoesNotTriggerWeekdayMask() {
        val now = at(2027, 1, 2, 9, 0) // Saturday
        val next = ReminderSchedule.nextTrigger(now, zone, 19, 0, ReminderSettings.WEEKDAYS_MASK)!!
        assertEquals(4, local(next).dayOfMonth) // Monday
    }

    @Test
    fun weekendMaskFiresOnWeekend() {
        val now = at(2027, 1, 2, 10, 15) // Saturday 10:15
        val next = ReminderSchedule.nextTrigger(now, zone, 10, 30, ReminderSettings.WEEKEND_MASK)!!
        assertEquals(at(2027, 1, 2, 10, 30), next)
    }

    @Test
    fun exactTimeIsSkippedToNextOccurrence() {
        val now = at(2027, 1, 1, 19, 0) // equals Friday 19:00
        val next = ReminderSchedule.nextTrigger(now, zone, 19, 0, ReminderSettings.WEEKDAYS_MASK)!!
        assertTrue(next > now)
        assertEquals(4, local(next).dayOfMonth) // next Monday
    }

    @Test
    fun oneSecondBeforeFiresToday() {
        val now = at(2027, 1, 1, 18, 59, 59)
        val next = ReminderSchedule.nextTrigger(now, zone, 19, 0, ReminderSettings.WEEKDAYS_MASK)!!
        assertEquals(at(2027, 1, 1, 19, 0), next)
    }

    @Test
    fun singleDayMaskFindsThatDayOnly() {
        val wednesdayBit = ReminderSettings.dayBit(3)
        val now = at(2027, 1, 1, 12, 0) // Friday
        val next = ReminderSchedule.nextTrigger(now, zone, 7, 30, wednesdayBit)!!
        val z = local(next)
        assertEquals(3, z.dayOfWeek.value)
        assertEquals(6, z.dayOfMonth) // Wed Jan 6
        assertEquals(7, z.hour)
        assertEquals(30, z.minute)
    }

    @Test
    fun allDaysMaskFiresTomorrowAfterTodaysTime() {
        val now = at(2027, 1, 1, 20, 0) // Friday
        val next = ReminderSchedule.nextTrigger(now, zone, 19, 0, ReminderSettings.ALL_DAYS_MASK)!!
        assertEquals(at(2027, 1, 2, 19, 0), next)
    }

    @Test
    fun zeroDaysOrInvalidTimeReturnsNull() {
        val now = at(2027, 1, 1, 12, 0)
        assertNull(ReminderSchedule.nextTrigger(now, zone, 19, 0, 0))
        assertNull(ReminderSchedule.nextTrigger(now, zone, 24, 0, ReminderSettings.ALL_DAYS_MASK))
        assertNull(ReminderSchedule.nextTrigger(now, zone, 19, 60, ReminderSettings.ALL_DAYS_MASK))
        assertNull(ReminderSchedule.nextTrigger(now, zone, -1, 0, ReminderSettings.ALL_DAYS_MASK))
    }

    @Test
    fun daysMaskHelpers() {
        val defaults = ReminderSettings()
        assertEquals(19, defaults.hour)
        assertEquals(0, defaults.minute)
        assertEquals(listOf(1, 2, 3, 4, 5), defaults.selectedDays)
        assertEquals(listOf(6, 7), ReminderSettings(daysMask = ReminderSettings.WEEKEND_MASK).selectedDays)
        assertEquals(7, ReminderSettings(daysMask = ReminderSettings.ALL_DAYS_MASK).selectedDays.size)
    }
}
