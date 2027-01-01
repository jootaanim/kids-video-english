package com.jootaanim.kidsvideoenglish

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.jootaanim.kidsvideoenglish.reminder.BootReceiver
import com.jootaanim.kidsvideoenglish.reminder.ClassReminderReceiver
import com.jootaanim.kidsvideoenglish.reminder.ReminderNotifier
import com.jootaanim.kidsvideoenglish.reminder.ReminderSchedule
import com.jootaanim.kidsvideoenglish.reminder.ReminderScheduler
import com.jootaanim.kidsvideoenglish.reminder.ReminderSettings
import com.jootaanim.kidsvideoenglish.reminder.ReminderSettingsRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ReminderAndroidTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        ReminderScheduler.cancel(context)
    }

    @Test
    fun repositoryStoresDefaultsAndRoundTrips() {
        val repo = ReminderSettingsRepository(context)
        val defaults = repo.load()
        assertEquals(ReminderSettings(), defaults)
        assertFalse(defaults.enabled)

        val custom = ReminderSettings(
            enabled = true,
            hour = 7,
            minute = 30,
            daysMask = ReminderSettings.WEEKEND_MASK or ReminderSettings.dayBit(1)
        )
        repo.save(custom)
        assertEquals(custom, repo.load())
    }

    @Test
    fun scheduleSetsAlarmForNextSelectedTimeAndCancelRemovesIt() {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val zone = ZoneId.of("Asia/Seoul")
        val friday18 = java.time.ZonedDateTime.of(2027, 1, 1, 18, 0, 0, 0, zone).toInstant().toEpochMilli()
        val settings = ReminderSettings(enabled = true, hour = 19, minute = 0, daysMask = ReminderSettings.WEEKDAYS_MASK)

        val trigger = ReminderScheduler.schedule(context, settings, now = friday18, zone = zone)
        val expected = ReminderSchedule.nextTrigger(friday18, zone, 19, 0, ReminderSettings.WEEKDAYS_MASK)
        assertEquals(expected, trigger)
        assertNotNull(trigger)
        assertTrue(trigger!! > friday18)

        val shadowAlarm = shadowOf(alarmManager)
        assertEquals(1, shadowAlarm.scheduledAlarms.size)
        assertEquals(trigger, shadowAlarm.scheduledAlarms[0].triggerAtTime)

        ReminderScheduler.cancel(context)
        assertEquals(0, shadowAlarm.scheduledAlarms.size)
    }

    @Test
    fun disabledSettingsCancelsExistingAlarm() {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val on = ReminderSettings(enabled = true, hour = 19, minute = 0)
        ReminderScheduler.schedule(context, on)
        assertEquals(1, shadowOf(alarmManager).scheduledAlarms.size)

        val result = ReminderScheduler.schedule(context, on.copy(enabled = false))
        assertEquals(null, result)
        assertEquals(0, shadowOf(alarmManager).scheduledAlarms.size)
    }

    @Test
    fun receiverPostsNotificationAndRechedulesNextAlarm() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val repo = ReminderSettingsRepository(context)
        repo.save(ReminderSettings(enabled = true, hour = 19, minute = 0))

        ClassReminderReceiver().onReceive(context, Intent(ReminderScheduler.ACTION_CLASS_REMINDER))

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val shadowNm = shadowOf(nm)
        assertEquals(1, shadowNm.allNotifications.size)
        val notification: Notification = shadowNm.allNotifications[0]
        assertEquals(ReminderNotifier.CHANNEL_ID, notification.channelId)
        assertEquals(context.getString(R.string.reminder_notification_title), notification.extras.getString(Notification.EXTRA_TITLE))
        assertNotNull(nm.getNotificationChannel(ReminderNotifier.CHANNEL_ID))
        assertNotNull(notification.contentIntent)

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        assertEquals(1, shadowOf(alarmManager).scheduledAlarms.size)
    }

    @Test
    fun receiverDoesNothingWhenReminderIsOff() {
        val repo = ReminderSettingsRepository(context)
        repo.save(ReminderSettings(enabled = false))
        ClassReminderReceiver().onReceive(context, Intent(ReminderScheduler.ACTION_CLASS_REMINDER))
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        assertEquals(0, shadowOf(alarmManager).scheduledAlarms.size)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        assertEquals(0, shadowOf(nm).allNotifications.size)
    }

    @Test
    fun bootReceiverReRegistersEnabledReminder() {
        val repo = ReminderSettingsRepository(context)
        repo.save(ReminderSettings(enabled = true, hour = 19, minute = 0))
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        assertEquals(0, shadowOf(alarmManager).scheduledAlarms.size)

        BootReceiver().onReceive(context, Intent(Intent.ACTION_BOOT_COMPLETED))
        assertEquals(1, shadowOf(alarmManager).scheduledAlarms.size)

        // Disabled reminders stay off after boot.
        ReminderScheduler.cancel(context)
        repo.save(ReminderSettings(enabled = false))
        BootReceiver().onReceive(context, Intent(Intent.ACTION_BOOT_COMPLETED))
        assertEquals(0, shadowOf(alarmManager).scheduledAlarms.size)
    }

    @Test
    fun notifierWithoutPermissionDoesNotCrashOrPost() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        assertFalse(ReminderNotifier.show(context))
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        assertEquals(0, shadowOf(nm).allNotifications.size)
        // Channel is still created safely.
        assertNotNull(nm.getNotificationChannel(ReminderNotifier.CHANNEL_ID))
    }
}
