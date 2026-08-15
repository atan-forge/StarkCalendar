package com.stark.calendar.ui.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.RemoteViews
import androidx.core.net.toUri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.glance.*
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.*
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.layout.*
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.stark.calendar.MainActivity
import com.stark.calendar.BuildConfig
import com.stark.calendar.R
import com.stark.calendar.data.local.entity.HolidayEntity
import com.stark.calendar.domain.model.CalendarEvent
import com.stark.calendar.ui.theme.*
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import kotlinx.datetime.*
import kotlin.time.Clock

object WidgetKeys {
    val YEAR = intPreferencesKey("displayed_year")
    val MONTH = intPreferencesKey("displayed_month")
    val REFRESH_REVISION = intPreferencesKey("refresh_revision")
}

private const val WIDGET_LOG = "StarkWidget"

private fun debugWidgetLog(message: String) {
    if (BuildConfig.DEBUG) Log.d(WIDGET_LOG, message)
}

internal sealed interface WidgetRenderState {
    data object Loading : WidgetRenderState
    data class Loaded(val data: WidgetData) : WidgetRenderState
    data object Error : WidgetRenderState
}

class StarkWidget : GlanceAppWidget(errorUiLayout = R.layout.widget_error) {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override val sizeMode = SizeMode.Responsive(
        setOf(
            DpSize(250.dp, 180.dp),
            DpSize(250.dp, 240.dp)
        )
    )

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface WidgetEntryPoint {
        fun widgetDataLoader(): WidgetDataLoader
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        debugWidgetLog("composition started")
        val loader = try {
            EntryPointAccessors.fromApplication(
                context.applicationContext,
                WidgetEntryPoint::class.java
            ).widgetDataLoader().also { debugWidgetLog("data loader created") }
        } catch (error: Exception) {
            Log.w(WIDGET_LOG, "composition failed at dependency: ${error.javaClass.simpleName}")
            null
        }

        provideContent {
            if (loader == null) {
                WidgetErrorContent(context)
            } else {
                ReactiveWidgetContent(context, loader)
            }
        }
    }

    @Composable
    private fun ReactiveWidgetContent(context: Context, loader: WidgetDataLoader) {
        val preferences = currentState<Preferences>()
        debugWidgetLog("preferences read")
        val now = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
        val displayed = WidgetDisplayHelper.displayedMonth(
            preferences[WidgetKeys.YEAR],
            preferences[WidgetKeys.MONTH],
            now.date
        )
        val revision = preferences[WidgetKeys.REFRESH_REVISION] ?: 0
        val renderState by produceState<WidgetRenderState>(
            initialValue = WidgetRenderState.Loading,
            key1 = displayed,
            key2 = revision
        ) {
            value = WidgetRenderState.Loading
            value = try {
                val data = withTimeout(20_000) { loader.load(displayed) }
                debugWidgetLog("data loaded")
                WidgetRenderState.Loaded(data)
            } catch (error: TimeoutCancellationException) {
                Log.w(WIDGET_LOG, "composition timed out at data")
                WidgetRenderState.Error
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Log.w(WIDGET_LOG, "composition failed at data: ${error.javaClass.simpleName}")
                WidgetRenderState.Error
            }
        }

        when (val state = renderState) {
            WidgetRenderState.Loading -> WidgetLoadingContent(context)
            WidgetRenderState.Error -> WidgetErrorContent(context)
            is WidgetRenderState.Loaded -> {
                WidgetContent(context, displayed, state.data.events, state.data.holidays)
                debugWidgetLog("content emitted")
            }
        }
    }

    override fun onCompositionError(
        context: Context,
        glanceId: GlanceId,
        appWidgetId: Int,
        throwable: Throwable
    ) {
        Log.e(WIDGET_LOG, "composition error: ${throwable.javaClass.simpleName}")
        val retryIntent = Intent(context, StarkWidgetReceiver::class.java).apply {
            action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, intArrayOf(appWidgetId))
        }
        val retry = PendingIntent.getBroadcast(
            context,
            appWidgetId,
            retryIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val views = RemoteViews(context.packageName, R.layout.widget_error).apply {
            setOnClickPendingIntent(R.id.widget_retry, retry)
        }
        AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, views)
    }

    @Composable
    private fun WidgetContent(
        context: Context,
        displayedDate: LocalDate,
        events: List<CalendarEvent>,
        holidays: List<HolidayEntity>
    ) {
        val now = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
        val today = now.date
        val compact = LocalSize.current.height < 220.dp
        Column(
            modifier = GlanceModifier.fillMaxSize()
                .padding(if (compact) 6.dp else 8.dp)
                .background(ColorProvider(StarkBackground))
        ) {
            WidgetHeader(context, displayedDate, compact)
            WidgetDaysHeader(context, compact)
            WidgetGrid(context, displayedDate, events, holidays, today, compact)
            WidgetAgenda(context, events, holidays, now, displayedDate, compact)
        }
    }

    @Composable
    private fun WidgetLoadingContent(context: Context) {
        Box(
            modifier = GlanceModifier.fillMaxSize().background(ColorProvider(StarkBackground)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = context.getString(R.string.widget_loading),
                style = TextStyle(color = ColorProvider(StarkOnSurfaceSecondary), fontSize = 12.sp)
            )
        }
    }

    @Composable
    private fun WidgetErrorContent(context: Context) {
        Column(
            modifier = GlanceModifier.fillMaxSize().padding(16.dp).background(ColorProvider(StarkBackground)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = context.getString(R.string.widget_load_failed),
                style = TextStyle(color = ColorProvider(StarkOnSurfacePrimary), fontSize = 13.sp)
            )
            Text(
                text = context.getString(R.string.widget_retry),
                style = TextStyle(color = ColorProvider(StarkAccent), fontSize = 11.sp),
                modifier = GlanceModifier.clickable(actionRunCallback<RetryAction>())
            )
        }
    }

    @Composable
    private fun WidgetHeader(context: Context, date: LocalDate, compact: Boolean) {
        Row(
            modifier = GlanceModifier.fillMaxWidth().height(if (compact) 32.dp else 36.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = date.month.name.lowercase().replaceFirstChar { it.uppercase() } + " " + date.year,
                style = TextStyle(
                    color = ColorProvider(StarkOnSurfacePrimary),
                    fontSize = if (compact) 14.sp else 15.sp,
                    fontWeight = FontWeight.Bold
                ),
                modifier = GlanceModifier.defaultWeight().clickable(
                    actionStartActivity(
                        Intent(context, MainActivity::class.java).apply {
                            data = "starkcalendar://widget/home".toUri()
                        }
                    )
                )
            )
            Box(
                modifier = GlanceModifier.size(if (compact) 32.dp else 36.dp)
                    .clickable(actionRunCallback<RefreshAction>()),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_refresh),
                    contentDescription = context.getString(R.string.refresh_widget),
                    modifier = GlanceModifier.size(20.dp)
                )
            }
            Box(
                modifier = GlanceModifier.size(if (compact) 32.dp else 36.dp)
                    .clickable(actionRunCallback<PrevMonthAction>()),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_prev),
                    contentDescription = context.getString(R.string.previous_month),
                    modifier = GlanceModifier.size(20.dp)
                )
            }
            Box(
                modifier = GlanceModifier.size(if (compact) 32.dp else 36.dp)
                    .clickable(actionRunCallback<NextMonthAction>()),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_next),
                    contentDescription = context.getString(R.string.next_month),
                    modifier = GlanceModifier.size(20.dp)
                )
            }
        }
    }

    @Composable
    private fun WidgetDaysHeader(context: Context, compact: Boolean) {
        Row(modifier = GlanceModifier.fillMaxWidth().height(if (compact) 14.dp else 16.dp)) {
            context.resources.getStringArray(R.array.weekday_short).map { it.take(1) }.forEach { day ->
                Text(day, modifier = GlanceModifier.defaultWeight(), style = TextStyle(color = ColorProvider(StarkOnSurfaceSecondary), fontSize = 9.sp, textAlign = androidx.glance.text.TextAlign.Center))
            }
        }
    }

    @Composable
    private fun WidgetGrid(
        context: Context,
        currentDate: LocalDate,
        events: List<CalendarEvent>,
        holidays: List<HolidayEntity>,
        today: LocalDate,
        compact: Boolean
    ) {
        val days = WidgetDisplayHelper.daysInMonthGrid(currentDate)
        val rowHeight = if (compact) 15.dp else 18.dp
        Column(modifier = GlanceModifier.fillMaxWidth().height(if (compact) 90.dp else 108.dp)) {
            for (row in 0 until 6) {
                Row(modifier = GlanceModifier.fillMaxWidth().height(rowHeight)) {
                    for (column in 0 until 7) {
                        val date = days[row * 7 + column]
                        val dateEvents = WidgetDisplayHelper.eventsForDate(events, date)
                        val holiday = WidgetDisplayHelper.holidayForDate(holidays, date)
                        Box(modifier = GlanceModifier.defaultWeight().fillMaxHeight()) {
                            WidgetDayCell(
                                context = context,
                                date = date,
                                isToday = date == today,
                                isCurrentMonth = WidgetDisplayHelper.isInDisplayedMonth(date, currentDate),
                                isHoliday = holiday != null,
                                showHolidayMarker = !compact,
                                events = dateEvents
                            )
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun WidgetDayCell(
        context: Context,
        date: LocalDate,
        isToday: Boolean,
        isCurrentMonth: Boolean,
        isHoliday: Boolean,
        showHolidayMarker: Boolean,
        events: List<CalendarEvent>
    ) {
        Column(
            modifier = GlanceModifier.fillMaxSize().padding(1.dp)
                .background(if (isToday) ColorProvider(StarkSurfaceSelected) else ColorProvider(Color.Transparent))
                .clickable(
                    actionStartActivity(
                        Intent(context, MainActivity::class.java).apply {
                            data = "starkcalendar://widget/day/$date".toUri()
                            putExtra("date", date.toString())
                        }
                    )
                ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = date.day.toString(),
                style = TextStyle(
                    color = ColorProvider(
                        when {
                            isToday -> StarkAccent
                            isHoliday -> StarkHoliday
                            isCurrentMonth -> StarkOnSurfacePrimary
                            else -> StarkOnSurfaceDisabled
                        }
                    ),
                    fontSize = 9.sp,
                    fontWeight = if (isToday || isHoliday) FontWeight.Bold else FontWeight.Normal
                )
            )
            Row(horizontalAlignment = Alignment.CenterHorizontally) {
                if (showHolidayMarker && isHoliday) {
                    Box(
                        modifier = GlanceModifier.size(4.dp).padding(1.dp)
                            .background(ColorProvider(StarkHoliday))
                    ) {}
                }
                events.take(2).forEach { event ->
                    Box(modifier = GlanceModifier.size(4.dp).padding(1.dp).background(ColorProvider(getEventColor(event.colorLabel)))) {}
                }
                if (events.size > 2) {
                    Text(
                        "+" + (events.size - 2),
                        style = TextStyle(color = ColorProvider(StarkAccentMuted), fontSize = 6.sp)
                    )
                }
            }
        }
    }

    @Composable
    private fun WidgetAgenda(
        context: Context,
        events: List<CalendarEvent>,
        holidays: List<HolidayEntity>,
        now: kotlinx.datetime.LocalDateTime,
        displayedMonth: LocalDate,
        compact: Boolean
    ) {
        val limit = if (compact) 2 else 3
        val summary = WidgetDisplayHelper.agenda(events, holidays, now, displayedMonth, limit = limit)
        Column(modifier = GlanceModifier.fillMaxWidth().padding(top = if (compact) 2.dp else 3.dp)) {
            Box(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(ColorProvider(StarkDivider))
            ) {}
            if (summary.items.isEmpty()) {
                Text(
                    context.getString(R.string.nothing_upcoming),
                    style = TextStyle(color = ColorProvider(StarkOnSurfaceSecondary), fontSize = 10.sp),
                    modifier = GlanceModifier.padding(top = 4.dp)
                )
            } else {
                summary.items.take(limit).forEach { item ->
                    val dateLabel = if (item.date == now.date) "" else {
                        item.date.dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() } + " " + item.date.day
                    }
                    val timeLabel = when {
                        item.isHoliday -> context.getString(R.string.holiday)
                        item.timeLabel.isEmpty() -> context.getString(R.string.all_day_label)
                        else -> item.timeLabel
                    }
                    Row(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .height(if (compact) 15.dp else 17.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = GlanceModifier
                                .size(5.dp)
                                .background(
                                    ColorProvider(
                                        if (item.isHoliday) StarkHoliday
                                        else getEventColor(item.colorLabel.orEmpty())
                                    )
                                )
                        ) {}
                        Text(
                            text = (dateLabel + if (dateLabel.isEmpty()) "" else " ") + timeLabel + " " + item.title,
                            style = TextStyle(
                                color = ColorProvider(
                                    if (item.isHoliday) StarkHoliday else StarkOnSurfacePrimary
                                ),
                                fontSize = if (compact) 9.sp else 10.sp
                            ),
                            maxLines = 1,
                            modifier = GlanceModifier.defaultWeight().padding(start = 4.dp)
                        )
                    }
                }
                if (summary.hiddenCount > 0) {
                    Text(
                        context.resources.getQuantityString(
                            R.plurals.more_agenda_items,
                            summary.hiddenCount,
                            summary.hiddenCount
                        ),
                        style = TextStyle(color = ColorProvider(StarkAccent), fontSize = if (compact) 8.sp else 9.sp),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private fun getEventColor(label: String): Color = when (label) {
    "blue" -> EventBlue
    "green" -> EventGreen
    "orange" -> EventOrange
    "purple" -> EventPurple
    "red" -> EventRed
    "yellow" -> EventYellow
    "pink" -> EventPink
    "teal" -> EventTeal
    else -> StarkAccent
}

class RefreshAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        debugWidgetLog("refresh received")
        refreshWidgetInstance(context, glanceId, "refresh")
    }
}

class RetryAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        debugWidgetLog("retry received")
        refreshWidgetInstance(context, glanceId, "retry")
    }
}

class PrevMonthAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        updateMonth(context, glanceId, -1)
    }
}

class NextMonthAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        updateMonth(context, glanceId, 1)
    }
}

private suspend fun updateMonth(context: Context, glanceId: GlanceId, offset: Int) {
    val action = if (offset < 0) "previous month" else "next month"
    debugWidgetLog("$action received")
    try {
        updateAppWidgetState(context, glanceId) { prefs ->
            val now = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
            val current = WidgetDisplayHelper.displayedMonth(
                prefs[WidgetKeys.YEAR],
                prefs[WidgetKeys.MONTH],
                now.date
            )
            val date = WidgetDisplayHelper.shiftMonth(current, offset)
            prefs[WidgetKeys.YEAR] = date.year
            prefs[WidgetKeys.MONTH] = date.month.ordinal + 1
            prefs[WidgetKeys.REFRESH_REVISION] = WidgetStateHelper.nextRevision(
                prefs[WidgetKeys.REFRESH_REVISION]
            )
        }
        debugWidgetLog("$action state saved")
        requestWidgetUpdate(context, glanceId, action)
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        Log.w(WIDGET_LOG, "month action failed: ${error.javaClass.simpleName}")
    }
}

private suspend fun refreshWidgetInstance(context: Context, glanceId: GlanceId, action: String) {
    try {
        updateAppWidgetState(context, glanceId) { preferences ->
            preferences[WidgetKeys.REFRESH_REVISION] = WidgetStateHelper.nextRevision(
                preferences[WidgetKeys.REFRESH_REVISION]
            )
        }
        debugWidgetLog("$action state saved")
        requestWidgetUpdate(context, glanceId, action)
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        Log.w(WIDGET_LOG, "$action state failed: ${error.javaClass.simpleName}")
    }
}

private suspend fun requestWidgetUpdate(context: Context, glanceId: GlanceId, action: String) {
    try {
        StarkWidget().update(context, glanceId)
        debugWidgetLog("$action update requested")
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        Log.w(WIDGET_LOG, "$action failed: ${error.javaClass.simpleName}")
    }
}
