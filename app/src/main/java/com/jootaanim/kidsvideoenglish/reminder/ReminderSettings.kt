package com.jootaanim.kidsvideoenglish.reminder

import android.content.Context
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Class time reminder settings. [daysMask] uses ISO weekday numbers: Monday = bit 0 ... Sunday = bit 6.
 */
data class ReminderSettings(
    val enabled: Boolean = false,
    val hour: Int = DEFAULT_HOUR,
    val minute: Int = DEFAULT_MINUTE,
    val daysMask: Int = WEEKDAYS_MASK
) {
    fun isDaySelected(isoDay: Int): Boolean = (daysMask and dayBit(isoDay)) != 0

    /** Selected ISO days (1 = Monday .. 7 = Sunday) in week order. */
    val selectedDays: List<Int> get() = (1..7).filter { isDaySelected(it) }

    companion object {
        const val DEFAULT_HOUR = 19
        const val DEFAULT_MINUTE = 0

        /** Monday(1) .. Friday(5). */
        const val WEEKDAYS_MASK = 0b0011111

        /** Saturday(6), Sunday(7). */
        const val WEEKEND_MASK = 0b1100000

        const val ALL_DAYS_MASK = 0b1111111

        fun dayBit(isoDay: Int): Int = 1 shl (isoDay - 1)

        fun isoDayOf(day: DayOfWeek): Int = day.value // java.time: Monday = 1 ... Sunday = 7
    }
}

/** Pure next-alarm calculation so it can be unit tested without Android. */
object ReminderSchedule {

    /**
     * Returns the next epoch millis strictly after [now] that falls on a selected weekday at
     * [hour]:[minute] in [zone], or null when no day is selected / the time is invalid.
     */
    fun nextTrigger(
        now: Long,
        zone: ZoneId,
        hour: Int,
        minute: Int,
        daysMask: Int
    ): Long? {
        if (daysMask and ReminderSettings.ALL_DAYS_MASK == 0) return null
        if (hour !in 0..23 || minute !in 0..59) return null
        val nowZdt = Instant.ofEpochMilli(now).atZone(zone)
        val time = LocalTime.of(hour, minute)
        for (offset in 0..7L) {
            val date = nowZdt.toLocalDate().plusDays(offset)
            val isoDay = date.dayOfWeek.value
            if ((daysMask and ReminderSettings.dayBit(isoDay)) == 0) continue
            val candidate = ZonedDateTime.of(date, time, zone).toInstant().toEpochMilli()
            if (candidate > now) return candidate
        }
        return null
    }
}

/** Stores the class reminder in its own SharedPreferences file so the AI/settings prefs stay untouched. */
class ReminderSettingsRepository(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): ReminderSettings = ReminderSettings(
        enabled = prefs.getBoolean(KEY_ENABLED, false),
        hour = prefs.getInt(KEY_HOUR, ReminderSettings.DEFAULT_HOUR).coerceIn(0, 23),
        minute = prefs.getInt(KEY_MINUTE, ReminderSettings.DEFAULT_MINUTE).coerceIn(0, 59),
        daysMask = prefs.getInt(KEY_DAYS, ReminderSettings.WEEKDAYS_MASK) and ReminderSettings.ALL_DAYS_MASK
    )

    fun save(settings: ReminderSettings) {
        prefs.edit()
            .putBoolean(KEY_ENABLED, settings.enabled)
            .putInt(KEY_HOUR, settings.hour.coerceIn(0, 23))
            .putInt(KEY_MINUTE, settings.minute.coerceIn(0, 59))
            .putInt(KEY_DAYS, settings.daysMask and ReminderSettings.ALL_DAYS_MASK)
            .apply()
    }

    companion object {
        const val PREFS_NAME = "class_reminder"
        private const val KEY_ENABLED = "enabled"
        private const val KEY_HOUR = "hour"
        private const val KEY_MINUTE = "minute"
        private const val KEY_DAYS = "days_mask"
    }
}
