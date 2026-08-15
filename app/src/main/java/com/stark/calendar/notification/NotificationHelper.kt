package com.stark.calendar.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import com.stark.calendar.R

object NotificationHelper {
    const val CHANNEL_ID = "reminders"

    fun createNotificationChannel(context: Context) {
        val name = context.getString(R.string.event_reminders)
        val descriptionText = context.getString(R.string.event_reminder_channel_description)
        val channel = NotificationChannel(CHANNEL_ID, name, NotificationManager.IMPORTANCE_HIGH).apply {
            description = descriptionText
            enableLights(true)
            enableVibration(true)
        }
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.createNotificationChannel(channel)
    }
}
