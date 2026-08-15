package com.stark.calendar.notification

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.net.toUri
import com.stark.calendar.MainActivity
import com.stark.calendar.R
import kotlinx.datetime.LocalDate
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra("title") ?: context.getString(R.string.event_reminder_title)
        val message = intent.getStringExtra("message") ?: context.getString(R.string.event_starting_soon)
        val eventId = intent.getLongExtra("eventId", 0L)
        val date = intent.getStringExtra("date")
        val occurrenceDate = intent.getStringExtra("occurrenceDate")
            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

        val contentIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (eventId != 0L) putExtra("eventId", eventId)
            if (date != null) putExtra("date", date)
            occurrenceDate?.let { data = ReminderOccurrenceKey.uri(eventId, it).toUri() }
        }
        val requestCode = if (occurrenceDate != null) {
            ReminderOccurrenceKey.requestCode(eventId, occurrenceDate)
        } else {
            eventId.toInt()
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            requestCode,
            contentIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, "reminders")
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(contentPendingIntent)
            .setAutoCancel(true)

        with(NotificationManagerCompat.from(context)) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
                notify(requestCode, builder.build())
            }
        }
    }
}
