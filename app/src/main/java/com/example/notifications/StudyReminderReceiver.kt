package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class StudyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(StudySyncNotificationHelper.EXTRA_NOTIF_TITLE)
            ?: "Time to Study!"
        val body = intent.getStringExtra(StudySyncNotificationHelper.EXTRA_NOTIF_BODY)
            ?: "Open StudySync to start your scheduled focus session."
        val channel = intent.getStringExtra(StudySyncNotificationHelper.EXTRA_NOTIF_CHANNEL)
            ?: StudySyncNotificationHelper.CHANNEL_STUDY_REMINDERS
        val notifId = intent.getIntExtra(StudySyncNotificationHelper.EXTRA_NOTIF_ID, 3001)

        StudySyncNotificationHelper.showHeadsUpNotification(
            context = context,
            title = title,
            body = body,
            channelId = channel,
            notificationId = notifId
        )
    }
}
