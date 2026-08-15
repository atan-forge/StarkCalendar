package com.stark.calendar.ui.day

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.stark.calendar.R
import com.stark.calendar.data.local.entity.HolidayEntity
import com.stark.calendar.domain.holiday.HolidayCoverageHelper
import com.stark.calendar.domain.model.CalendarEvent
import com.stark.calendar.domain.model.DeleteScope
import com.stark.calendar.ui.month.getEventColor
import com.stark.calendar.ui.theme.*
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import java.text.DateFormat
import java.util.Date
import kotlin.time.Clock

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayScreen(
    viewModel: DayViewModel,
    onBackClick: () -> Unit,
    onAddEventClick: (LocalDate) -> Unit,
    onEventClick: (Long, LocalDate) -> Unit
) {
    val events by viewModel.events.collectAsState()
    val date by viewModel.currentDate.collectAsState()
    val holiday by viewModel.holiday.collectAsState()

    val initialPage = 500
    val pagerState = rememberPagerState(initialPage = initialPage) { 1000 }
    
    var eventToDelete by remember { mutableStateOf<CalendarEvent?>(null) }

    LaunchedEffect(pagerState.settledPage) {
        val dayOffset = pagerState.settledPage - initialPage
        viewModel.onPageChanged(dayOffset)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = date.dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.labelLarge,
                            color = StarkOnSurfaceSecondary
                        )
                        Text(
                            text = "${date.month.name.lowercase().replaceFirstChar { it.uppercase() }} ${date.day}, ${date.year}",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = StarkBackground,
                    titleContentColor = StarkOnSurfacePrimary
                )
            )
        },
        floatingActionButton = {
            if (events.isNotEmpty()) {
                FloatingActionButton(
                    onClick = { onAddEventClick(date) },
                    containerColor = StarkAccent,
                    contentColor = StarkBackground,
                    modifier = Modifier.size(56.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = stringResource(R.string.add_event))
                }
            }
        },
        containerColor = StarkBackground
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            if (holiday != null) {
                HolidayHeader(holiday = holiday, date = date)
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val dayOffset = page - initialPage
                val displayDate = viewModel.initialDate.plus(dayOffset, DateTimeUnit.DAY)
                val pageEvents = if (displayDate == date) events else emptyList()
                
                if (pageEvents.isEmpty()) {
                    EmptyDayView(onAddClick = { onAddEventClick(displayDate) })
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(pageEvents) { event ->
                            EventItem(
                                event = event,
                                onClick = { onEventClick(event.id, date) },
                                onDeleteClick = { eventToDelete = event }
                            )
                        }
                    }
                }
            }
        }
    }

    if (eventToDelete != null) {
        DeleteRecurrenceDialog(
            isRecurring = eventToDelete?.recurrenceRule != null || eventToDelete?.recurrenceId != null,
            onConfirm = { scope ->
                eventToDelete?.let { viewModel.deleteEvent(it, scope) }
                eventToDelete = null
            },
            onDismiss = { eventToDelete = null }
        )
    }
}

@Composable
fun HolidayHeader(
    holiday: HolidayEntity?,
    date: LocalDate
) {
    if (holiday == null) return
    val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
    val relativeLabel = HolidayCoverageHelper.relativeFutureLabel(today, date)

    Surface(
        color = StarkHoliday.copy(alpha = 0.10f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(StarkHoliday, androidx.compose.foundation.shape.CircleShape)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = holiday.name,
                    color = StarkHoliday,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                if (relativeLabel != null) {
                    Text(
                        text = relativeLabel,
                        color = StarkHoliday.copy(alpha = 0.82f),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyDayView(onAddClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier.size(56.dp),
            shape = androidx.compose.foundation.shape.CircleShape,
            color = StarkSurfaceElevated
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.EventAvailable,
                    contentDescription = null,
                    tint = StarkAccent,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.nothing_scheduled),
            color = StarkOnSurfacePrimary,
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = onAddClick,
            colors = ButtonDefaults.buttonColors(containerColor = StarkAccent, contentColor = StarkBackground),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.add_event))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventItem(
    event: CalendarEvent,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    val context = LocalContext.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, StarkDivider.copy(alpha = 0.75f), MaterialTheme.shapes.medium)
            .combinedClickable(
                onClick = onClick,
                onLongClick = { showMenu = true }
            ),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = StarkSurfaceElevated
        )
    ) {
        Box {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = event.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = StarkOnSurfacePrimary,
                        maxLines = 2,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (event.recurrenceRule != null) {
                            Icon(
                                imageVector = Icons.Default.Repeat,
                                contentDescription = stringResource(R.string.recurring),
                                tint = StarkOnSurfaceSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (event.reminderOffset != null) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = stringResource(R.string.reminder_icon_description),
                                tint = StarkOnSurfaceSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = { showMenu = true },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = stringResource(R.string.event_options),
                                tint = StarkOnSurfaceSecondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(getEventColor(event.colorLabel), androidx.compose.foundation.shape.CircleShape)
                    )
                    Text(
                        text = event.timeLabel(context),
                        style = MaterialTheme.typography.bodyMedium,
                        color = StarkOnSurfaceSecondary
                    )
                }
            }
            
            DropdownMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false },
                modifier = Modifier.background(StarkSurfaceElevated)
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.edit), color = StarkOnSurfacePrimary) },
                    onClick = {
                        showMenu = false
                        onClick()
                    }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.delete), color = StarkDestructive) },
                    onClick = {
                        showMenu = false
                        onDeleteClick()
                    }
                )
            }
        }
    }
}

@Composable
fun DeleteRecurrenceDialog(
    isRecurring: Boolean,
    onConfirm: (DeleteScope) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.delete_event), color = StarkOnSurfacePrimary) },
        text = { 
            Text(
                if (isRecurring) stringResource(R.string.delete_series_warning)
                else stringResource(R.string.delete_event_warning),
                color = StarkOnSurfaceSecondary
            ) 
        },
        confirmButton = {
            if (isRecurring) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    TextButton(
                        onClick = { onConfirm(DeleteScope.THIS_ONLY) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.this_event_only), color = StarkAccent)
                    }
                    TextButton(
                        onClick = { onConfirm(DeleteScope.THIS_AND_FOLLOWING) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.this_and_following), color = StarkAccent)
                    }
                    TextButton(
                        onClick = { onConfirm(DeleteScope.ALL) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.all_events_in_series), color = StarkDestructive)
                    }
                }
            } else {
                TextButton(onClick = { onConfirm(DeleteScope.ALL) }) {
                    Text(stringResource(R.string.delete), color = StarkDestructive)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel), color = StarkOnSurfacePrimary)
            }
        },
        containerColor = StarkSurfaceElevated
    )
}

private fun CalendarEvent.timeLabel(context: android.content.Context): String {
    val startDate = DateFormat.getDateInstance(DateFormat.MEDIUM).format(
        Date(startDateTime.date.atStartOfDayIn(TimeZone.currentSystemDefault()).toEpochMilliseconds())
    )
    val endDate = DateFormat.getDateInstance(DateFormat.MEDIUM).format(
        Date(endDateTime.date.atStartOfDayIn(TimeZone.currentSystemDefault()).toEpochMilliseconds())
    )
    val startTime = startDateTime.time.toString().take(5)
    val endTime = endDateTime.time.toString().take(5)
    return if (isAllDay) {
        if (startDateTime.date == endDateTime.date) context.getString(R.string.all_day_label)
        else context.getString(R.string.all_day_range, startDate, endDate)
    } else if (startDateTime.date == endDateTime.date) {
        context.getString(R.string.timed_same_day, startTime, endTime)
    } else {
        context.getString(R.string.timed_range, startDate, startTime, endDate, endTime)
    }
}
