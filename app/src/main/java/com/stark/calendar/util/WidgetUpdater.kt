package com.stark.calendar.util

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import com.stark.calendar.ui.widget.StarkWidget
import com.stark.calendar.ui.widget.StarkWidgetReceiver
import com.stark.calendar.ui.widget.WidgetKeys
import com.stark.calendar.ui.widget.WidgetStateHelper
import com.stark.calendar.BuildConfig
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "WidgetUpdater"

@Singleton
class WidgetUpdater @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    suspend fun update() {
        val updatedDirectly = try {
            val widget = StarkWidget()
            GlanceAppWidgetManager(context)
                .getGlanceIds(StarkWidget::class.java)
                .forEach { glanceId ->
                    updateAppWidgetState(context, glanceId) { preferences ->
                        preferences[WidgetKeys.REFRESH_REVISION] = WidgetStateHelper.nextRevision(
                            preferences[WidgetKeys.REFRESH_REVISION]
                        )
                    }
                    widget.update(context, glanceId)
                }
            if (BuildConfig.DEBUG) Log.d(TAG, "Glance update requested")
            true
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.w(TAG, "Glance update failed: ${error.javaClass.simpleName}")
            false
        }
        if (updatedDirectly) return

        val appWidgetManager = AppWidgetManager.getInstance(context)
        val componentName = ComponentName(context, StarkWidgetReceiver::class.java)
        val appWidgetIds = appWidgetManager.getAppWidgetIds(componentName)

        if (appWidgetIds.isEmpty()) return
        
        val intent = Intent(context, StarkWidgetReceiver::class.java).apply {
            action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, appWidgetIds)
        }
        context.sendBroadcast(intent)
    }
}
