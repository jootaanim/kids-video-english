package com.jootaanim.kidsvideoenglish.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.time.ZoneId

/**
 * Schedules the class time reminder with AlarmManager.
 * Uses an exact alarm only when the system already allows it (canScheduleExactAlarms); otherwise
 * falls back to an inexact doze-safe alarm so the app never crashes and never needs the
 * restricted exact-alarm permission.
 */
object ReminderScheduler {

    const val ACTION_CLASS_REMINDER = "com.jootaanim.kidsvideoenglish.action.CLASS_REMINDER"
    const val REQUEST_CODE = 4201

    fun schedule(
        context: Context,
        settings: ReminderSettings,
        now: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault()
    ): Long? {
        if (!settings.enabled) {
            cancel(context)
            return null
        }
        val trigger = ReminderSchedule.nextTrigger(now, zone, settings.hour, settings.minute, settings.daysMask)
            ?: return null
        val alarmManager = try {
            context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        } catch (t: Throwable) {
            null
        } ?: return trigger
        val pending = pendingIntent(context)
        try {
            val exactAllowed = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && alarmManager.canScheduleExactAlarms()
            if (exactAllowed) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
            }
        } catch (t: Throwable) {
            try {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
            } catch (_: Throwable) {
                // Never crash because of alarm scheduling.
            }
        }
        return trigger
    }

    fun cancel(context: Context) {
        try {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            alarmManager.cancel(pendingIntent(context))
        } catch (_: Throwable) {
        }
    }

    private fun pendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, ClassReminderReceiver::class.java).apply {
            action = ACTION_CLASS_REMINDER
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
