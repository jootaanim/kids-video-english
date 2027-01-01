package com.jootaanim.kidsvideoenglish.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Fires at the scheduled class time, posts the reminder notification, and immediately books the
 * next selected weekday so the reminder repeats without opening the app.
 */
class ClassReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        try {
            val settings = ReminderSettingsRepository(context).load()
            if (!settings.enabled) return
            ReminderNotifier.show(context)
            ReminderScheduler.schedule(context, settings)
        } catch (_: Throwable) {
            // A receiver must never crash the app.
        }
    }
}

/** Re-registers the reminder after the phone restarts or the app is updated. */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        try {
            val settings = ReminderSettingsRepository(context).load()
            if (settings.enabled) {
                ReminderNotifier.ensureChannel(context)
                ReminderScheduler.schedule(context, settings)
            }
        } catch (_: Throwable) {
        }
    }
}
