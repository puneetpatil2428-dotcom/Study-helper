package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.RingtoneManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object StudySyncNotificationHelper {

    const val CHANNEL_FOCUS_ALERTS = "studysync_focus_alerts_high"
    const val CHANNEL_STUDY_REMINDERS = "studysync_study_reminders_high"

    const val EXTRA_NOTIF_TITLE = "extra_notif_title"
    const val EXTRA_NOTIF_BODY = "extra_notif_body"
    const val EXTRA_NOTIF_CHANNEL = "extra_notif_channel"
    const val EXTRA_NOTIF_ID = "extra_notif_id"

    private const val ID_FOCUS_SESSION = 2001
    private const val ID_REFRESH_PERIOD = 2002
    private const val ID_EMERGENCY_PAUSE = 2003
    private const val ID_BLOCKED_APP = 2004
    private const val ID_TEST_POPUP = 2005
    private const val ID_REMINDER_BASE = 3000

    fun createNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val focusChannel = NotificationChannel(
            CHANNEL_FOCUS_ALERTS,
            "Focus & Refresh Pop-Up Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Heads-up pop-up alerts for focus completions, 10-minute hourly refresh periods, breaks, and app blocker events."
            enableVibration(true)
            enableLights(true)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setShowBadge(true)
        }

        val reminderChannel = NotificationChannel(
            CHANNEL_STUDY_REMINDERS,
            "Study & Deadline Reminders",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Heads-up reminders on your main screen for scheduled study sessions, deadlines, and daily study levels."
            enableVibration(true)
            enableLights(true)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setShowBadge(true)
        }

        manager.createNotificationChannel(focusChannel)
        manager.createNotificationChannel(reminderChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        val systemEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        if (!systemEnabled) return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun openNotificationSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = android.net.Uri.parse("package:${context.packageName}")
            }
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun showHeadsUpNotification(
        context: Context,
        title: String,
        body: String,
        channelId: String = CHANNEL_FOCUS_ALERTS,
        notificationId: Int = ID_FOCUS_SESSION
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        createNotificationChannels(context)

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val defaultSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification_studysync)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setSound(defaultSound)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            true
        }.getOrDefault(false)
    }

    fun notifyHourlyRefreshStarted(context: Context, refreshNumber: Int, remainingFocusLabel: String) {
        showHeadsUpNotification(
            context = context,
            title = "10-Min Hourly Refresh Period (#$refreshNumber)",
            body = "You've studied for a full hour! Step away and recharge for 10 minutes. Remaining focus ($remainingFocusLabel) resumes automatically.",
            channelId = CHANNEL_FOCUS_ALERTS,
            notificationId = ID_REFRESH_PERIOD
        )
    }

    fun notifyScheduledBreakStarted(context: Context, breakMinutes: Int, intervalMinutes: Int) {
        showHeadsUpNotification(
            context = context,
            title = "${breakMinutes}-Min Recharge Break Started",
            body = "Triggered after $intervalMinutes minutes of focus. Take a quick breather — your remaining study time is saved.",
            channelId = CHANNEL_FOCUS_ALERTS,
            notificationId = ID_REFRESH_PERIOD
        )
    }

    fun notifyFocusResumed(context: Context, remainingFocusLabel: String) {
        showHeadsUpNotification(
            context = context,
            title = "Refresh Complete — Back to Focus!",
            body = "Your refresh break is finished. Resuming your remaining $remainingFocusLabel study session.",
            channelId = CHANNEL_FOCUS_ALERTS,
            notificationId = ID_FOCUS_SESSION
        )
    }

    fun notifyFocusCompleted(
        context: Context,
        completedMinutes: Int,
        newLevel: Int,
        xpEarned: Int,
        nextTargetMinutes: Int
    ) {
        showHeadsUpNotification(
            context = context,
            title = "Focus Session Complete! Level $newLevel Reached",
            body = "Awesome work finishing ${completedMinutes}m of focus (+$xpEarned XP). Next leveled study target: ${nextTargetMinutes}m.",
            channelId = CHANNEL_FOCUS_ALERTS,
            notificationId = ID_FOCUS_SESSION
        )
    }

    fun notifyEmergencyPauseEnded(context: Context) {
        showHeadsUpNotification(
            context = context,
            title = "Emergency Pause Ended",
            body = "Your emergency pause window finished. Focus session and app blocker have resumed.",
            channelId = CHANNEL_FOCUS_ALERTS,
            notificationId = ID_EMERGENCY_PAUSE
        )
    }

    fun notifyBlockedAppIntercepted(context: Context, appName: String) {
        showHeadsUpNotification(
            context = context,
            title = "$appName Blocked During Focus",
            body = "Stay on track! $appName is blocked until your active StudySync focus session finishes.",
            channelId = CHANNEL_FOCUS_ALERTS,
            notificationId = ID_BLOCKED_APP
        )
    }

    fun notifyTestPopup(context: Context): Boolean {
        return showHeadsUpNotification(
            context = context,
            title = "StudySync Pop-Up Alerts Active",
            body = "Heads-up notifications are working! You'll get pop-up alerts on your phone screen for focus sessions, 10-min hourly refreshes, and study reminders.",
            channelId = CHANNEL_STUDY_REMINDERS,
            notificationId = ID_TEST_POPUP
        )
    }

    /**
     * Schedules an inexact/idle-friendly reminder via AlarmManager (Play-policy compliant;
     * does not require restricted SCHEDULE_EXACT_ALARM permission).
     */
    fun scheduleReminderNotification(
        context: Context,
        delayMillis: Long,
        title: String,
        body: String,
        requestCode: Int = (System.currentTimeMillis() % 100_000L).toInt() + ID_REMINDER_BASE
    ): Boolean {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        val triggerAtMillis = System.currentTimeMillis() + delayMillis.coerceAtLeast(3_000L)
        val intent = Intent(context, StudyReminderReceiver::class.java).apply {
            putExtra(EXTRA_NOTIF_TITLE, title)
            putExtra(EXTRA_NOTIF_BODY, body)
            putExtra(EXTRA_NOTIF_CHANNEL, CHANNEL_STUDY_REMINDERS)
            putExtra(EXTRA_NOTIF_ID, requestCode)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            } else {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
            true
        }.getOrDefault(false)
    }
}
