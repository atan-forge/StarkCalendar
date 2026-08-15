package com.stark.calendar.notification

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.stark.calendar.domain.repository.EventRepository
import com.stark.calendar.util.WidgetUpdater
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import javax.inject.Inject

@AndroidEntryPoint
class SystemReceiver : BroadcastReceiver() {
    @Inject lateinit var repository: EventRepository
    @Inject lateinit var reminderScheduler: ReminderScheduler
    @Inject lateinit var widgetUpdater: WidgetUpdater

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                withTimeout(20_000) {
                    when (intent.action) {
                        Intent.ACTION_BOOT_COMPLETED,
                        Intent.ACTION_DATE_CHANGED,
                        Intent.ACTION_TIMEZONE_CHANGED,
                        Intent.ACTION_TIME_CHANGED,
                        AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED -> {
                            reminderScheduler.rescheduleAll(repository.getAllEvents().first())
                            widgetUpdater.update()
                        }
                    }
                }
            } catch (error: TimeoutCancellationException) {
                Log.w("SystemReceiver", "local rescheduling timed out")
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Log.w("SystemReceiver", "local rescheduling failed: ${error.javaClass.simpleName}")
            } finally {
                pendingResult.finish()
            }
        }
    }
}
