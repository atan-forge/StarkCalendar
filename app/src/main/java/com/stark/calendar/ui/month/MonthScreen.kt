package com.stark.calendar.ui.month

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.core.content.ContextCompat
import com.stark.calendar.R
import com.stark.calendar.data.local.entity.HolidayEntity
import com.stark.calendar.domain.holiday.HolidayCoverageHelper
import com.stark.calendar.domain.model.CalendarEvent
import com.stark.calendar.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.datetime.*
import kotlin.time.Clock

private const val MONTH_INITIAL_PAGE = 500
private const val MONTH_PAGE_COUNT = 1000

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonthScreen(
    viewModel: MonthViewModel,
    onDateClick: (LocalDate) -> Unit,
    onAddEventClick: (LocalDate) -> Unit,
    onSettingsClick: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val holidays by viewModel.holidays.collectAsState()
    val today = rememberCurrentDate()
    var showPicker by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    val baseMonthText = rememberSaveable { MonthPagerHelper.monthStart(today).toString() }
    val baseMonth = remember(baseMonthText) { LocalDate.parse(baseMonthText) }
    val pagerState = rememberPagerState(initialPage = MONTH_INITIAL_PAGE) { MONTH_PAGE_COUNT }
    val displayedMonth = MonthPagerHelper.monthForPage(
        baseMonth = baseMonth,
        page = pagerState.settledPage,
        initialPage = MONTH_INITIAL_PAGE
    )

    LaunchedEffect(pagerState, baseMonth) {
        snapshotFlow { pagerState.settledPage }
            .map { page -> MonthPagerHelper.monthForPage(baseMonth, page, MONTH_INITIAL_PAGE) }
            .distinctUntilChanged()
            .collect(viewModel::onDisplayedMonthChanged)
    }

    val isCurrentMonth = displayedMonth.year == today.year && displayedMonth.month == today.month

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    val monthTitle = "${displayedMonth.month.name.lowercase().replaceFirstChar { it.uppercase() }} ${displayedMonth.year}"
                    val pickerDescription = stringResource(R.string.month_picker_description, monthTitle)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clickable(role = Role.Button) { showPicker = true }
                            .semantics { contentDescription = pickerDescription }
                    ) {
                        Text(
                            text = monthTitle,
                            style = MaterialTheme.typography.titleLarge
                        )
                        Icon(
                            imageVector = Icons.Default.ExpandMore,
                            contentDescription = null,
                            tint = StarkOnSurfaceSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = {
                        MonthPagerHelper.pageForMonth(
                            baseMonth,
                            today,
                            MONTH_INITIAL_PAGE,
                            MONTH_PAGE_COUNT
                        )?.let { page ->
                            coroutineScope.launch { pagerState.animateScrollToPage(page) }
                        }
                    }, enabled = !isCurrentMonth) {
                        Icon(
                            Icons.Default.Today,
                            contentDescription = stringResource(
                                if (isCurrentMonth) R.string.current_month else R.string.go_to_current_month
                            ),
                            tint = if (isCurrentMonth) StarkOnSurfaceDisabled else StarkAccent
                        )
                    }
                    IconButton(onClick = {
                        onAddEventClick(if (isCurrentMonth) today else displayedMonth)
                    }) {
                        Icon(Icons.Default.Add, contentDescription = stringResource(R.string.add_event), tint = StarkAccent)
                    }
                    IconButton(onClick = onSettingsClick) {
                        Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.settings), tint = StarkOnSurfaceSecondary)
                    }
                },
                colors = getTopAppBarAppBarColors(
                    containerColor = StarkBackground,
                    scrolledContainerColor = StarkBackground,
                    navigationIconContentColor = StarkOnSurfacePrimary,
                    titleContentColor = StarkOnSurfacePrimary,
                    actionIconContentColor = StarkOnSurfacePrimary
                )
            )
        },
        containerColor = StarkBackground
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            if (!HolidayCoverageHelper.hasCoverageForYear(holidays, displayedMonth.year)) {
                MissingHolidayDataBanner(displayedMonth.year, onSettingsClick)
            }
            DaysOfWeekHeader()
            
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                userScrollEnabled = true
            ) { page ->
                val pageMonth = MonthPagerHelper.monthForPage(baseMonth, page, MONTH_INITIAL_PAGE)
                
                MonthGrid(
                    currentDate = pageMonth,
                    today = today,
                    events = if (pageMonth == uiState.displayedMonth) uiState.events else emptyList(),
                    holidays = holidays,
                    onDateClick = onDateClick
                )
            }
        }
    }

    if (showPicker) {
        MonthYearPickerBottomSheet(
            currentYear = displayedMonth.year,
            currentMonth = displayedMonth.month,
            onMonthYearSelected = { year, month ->
                val target = LocalDate(year, month, 1)
                MonthPagerHelper.pageForMonth(
                    baseMonth,
                    target,
                    MONTH_INITIAL_PAGE,
                    MONTH_PAGE_COUNT
                )?.let { page ->
                    showPicker = false
                    coroutineScope.launch { pagerState.animateScrollToPage(page) }
                }
            },
            onDismiss = { showPicker = false }
        )
    }
}

@Composable
fun MissingHolidayDataBanner(year: Int, onClick: () -> Unit) {
    Surface(
        color = StarkHoliday.copy(alpha = 0.10f),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.WarningAmber,
                contentDescription = null,
                tint = StarkHoliday,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = stringResource(R.string.month_missing_holidays, year),
                modifier = Modifier
                    .padding(horizontal = 10.dp)
                    .weight(1f),
                color = StarkHoliday,
                style = MaterialTheme.typography.bodySmall
            )
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = StarkHoliday,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun DaysOfWeekHeader() {
    Column {
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            val days = stringArrayResource(R.array.weekday_short)
            days.forEach { day ->
                Text(
                    text = day,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    color = StarkOnSurfaceSecondary,
                    fontWeight = FontWeight.Medium
                )
            }
        }
        HorizontalDivider(color = StarkDivider.copy(alpha = 0.7f))
    }
}

@Composable
fun MonthGrid(
    currentDate: LocalDate,
    today: LocalDate,
    events: List<CalendarEvent>,
    holidays: List<HolidayEntity>,
    onDateClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val days = remember(currentDate) { getDaysInMonthGrid(currentDate) }
    val eventsByDate = remember(events, days) {
        MonthDisplayHelper.indexEvents(events, days.first(), days.last())
    }
    val holidaysByDate = remember(holidays) { MonthDisplayHelper.indexHolidays(holidays) }

    BoxWithConstraints(modifier = modifier.fillMaxSize().padding(top = 4.dp)) {
        val compact = maxHeight < 480.dp
        Column(modifier = Modifier.fillMaxSize()) {
            days.chunked(7).forEach { week ->
                Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    week.forEach { date ->
                        DayCell(
                            date = date,
                            isCurrentMonth = date.year == currentDate.year && date.month == currentDate.month,
                            isToday = date == today,
                            holiday = holidaysByDate[date]?.firstOrNull(),
                            events = eventsByDate[date].orEmpty(),
                            compact = compact,
                            onClick = { onDateClick(date) },
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DayCell(
    date: LocalDate,
    isCurrentMonth: Boolean,
    isToday: Boolean,
    holiday: HolidayEntity?,
    events: List<CalendarEvent>,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val eventDescription = when (events.size) {
        0 -> stringResource(R.string.no_events_accessibility)
        1 -> stringResource(R.string.one_event_accessibility, events.first().title)
        else -> pluralStringResource(R.plurals.many_events_accessibility, events.size, events.size, events.first().title)
    }
    val dayDescription = date.toString() + ". " + eventDescription +
        if (holiday != null) " " + stringResource(R.string.holiday) else ""

    Box(
        modifier = modifier
            .padding(1.5.dp)
            .testTag("month_day_$date")
            .background(
                color = if (isToday) StarkSurfaceSelected else Color.Transparent,
                shape = RoundedCornerShape(6.dp)
            )
            .border(
                width = 0.5.dp,
                color = if (isToday) StarkAccent.copy(alpha = 0.45f) else StarkDivider.copy(alpha = 0.45f),
                shape = RoundedCornerShape(6.dp)
            )
            .clickable(onClick = onClick)
            .semantics { contentDescription = dayDescription }
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(if (compact) 2.dp else 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(if (compact) 24.dp else 28.dp)
                    .background(
                        color = if (isToday) StarkAccent else Color.Transparent,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = date.day.toString(),
                    color = when {
                        isToday -> StarkBackground
                        holiday != null -> StarkHoliday
                        isCurrentMonth -> StarkOnSurfacePrimary
                        else -> StarkOnSurfaceDisabled
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isToday || holiday != null) FontWeight.Bold else FontWeight.Normal
                )
            }

            if (holiday != null && !isToday) {
                Box(
                    modifier = Modifier
                        .padding(top = 1.dp)
                        .size(3.dp)
                        .background(StarkHoliday, CircleShape)
                )
            } else {
                Spacer(modifier = Modifier.height(4.dp))
            }

            if (isCurrentMonth) {
                events.firstOrNull()?.let { EventLabel(it, events.size - 1, compact) }
            }
        }
    }
}

@Composable
fun EventLabel(event: CalendarEvent, hiddenCount: Int, compact: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(
            modifier = Modifier
                .size(if (compact) 4.dp else 5.dp)
                .background(getEventColor(event.colorLabel), CircleShape)
        )
        Text(
            text = event.title,
            color = StarkOnSurfaceSecondary,
            fontSize = if (compact) 7.sp else 8.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
            fontWeight = FontWeight.Medium
        )
        if (hiddenCount > 0) {
            Text(
                text = stringResource(R.string.more_events, hiddenCount),
                color = StarkOnSurfaceSecondary,
                fontSize = 8.sp,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonthYearPickerBottomSheet(
    currentYear: Int,
    currentMonth: Month,
    onMonthYearSelected: (Int, Month) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedYear by rememberSaveable(currentYear, currentMonth) { mutableIntStateOf(currentYear) }
    var selectedMonthNumber by rememberSaveable(currentYear, currentMonth) {
        mutableIntStateOf(currentMonth.ordinal + 1)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = StarkSurfaceElevated,
        contentColor = StarkOnSurfacePrimary
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth()
                .padding(bottom = 32.dp)
        ) {
            Text(
                text = stringResource(R.string.select_month_year),
                style = MaterialTheme.typography.titleLarge,
                color = StarkOnSurfacePrimary,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            
            Row(modifier = Modifier.height(200.dp)) {
                val years = (currentYear - 10..currentYear + 10).toList()
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.weight(1f)
                ) {
                    items(years) { year ->
                        val isSelected = year == selectedYear
                        TextButton(
                            onClick = { selectedYear = year },
                            modifier = Modifier.semantics { selected = isSelected },
                            shape = MaterialTheme.shapes.small,
                            colors = ButtonDefaults.textButtonColors(
                                containerColor = if (isSelected) StarkSurfaceSelected else Color.Transparent,
                                contentColor = if (isSelected) StarkAccent else StarkOnSurfacePrimary
                            )
                        ) {
                            Text(year.toString())
                        }
                    }
                }
                
                val months = Month.entries
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.weight(1f)
                ) {
                    items(months) { month ->
                        val isSelected = month.ordinal + 1 == selectedMonthNumber
                        TextButton(
                            onClick = { selectedMonthNumber = month.ordinal + 1 },
                            modifier = Modifier.semantics { selected = isSelected },
                            shape = MaterialTheme.shapes.small,
                            colors = ButtonDefaults.textButtonColors(
                                containerColor = if (isSelected) StarkSurfaceSelected else Color.Transparent,
                                contentColor = if (isSelected) StarkAccent else StarkOnSurfacePrimary
                            )
                        ) {
                            Text(
                                text = month.name.lowercase().take(3).replaceFirstChar { it.uppercase() }
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.cancel), color = StarkOnSurfacePrimary)
                }
                Button(
                    onClick = {
                        onMonthYearSelected(selectedYear, Month.entries[selectedMonthNumber - 1])
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StarkAccent,
                        contentColor = StarkBackground
                    )
                ) {
                    Text(stringResource(R.string.apply))
                }
            }
        }
    }
}

@Composable
private fun rememberCurrentDate(): LocalDate {
    val context = LocalContext.current
    var currentDate by remember { mutableStateOf(currentLocalDate()) }
    var timeRevision by remember { mutableIntStateOf(0) }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(receiverContext: Context?, intent: Intent?) {
                currentDate = currentLocalDate()
                timeRevision++
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose { context.unregisterReceiver(receiver) }
    }

    LaunchedEffect(currentDate, timeRevision) {
        val now = Clock.System.now()
        val timeZone = TimeZone.currentSystemDefault()
        val nextDay = currentDate.plus(1, DateTimeUnit.DAY).atStartOfDayIn(timeZone)
        delay((nextDay - now).inWholeMilliseconds.coerceAtLeast(1_000L))
        currentDate = currentLocalDate()
    }

    return currentDate
}

private fun currentLocalDate(): LocalDate {
    return Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
}

fun getEventColor(label: String): Color {
    return when (label) {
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
}

fun getDaysInMonthGrid(date: LocalDate): List<LocalDate> {
    val firstDayOfMonth = LocalDate(date.year, date.month, 1)
    val offset = firstDayOfMonth.dayOfWeek.ordinal 
    val startDate = firstDayOfMonth.minus(offset, DateTimeUnit.DAY)
    val days = mutableListOf<LocalDate>()
    repeat(42) { 
        days.add(startDate.plus(it, DateTimeUnit.DAY))
    }
    return days
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun getTopAppBarAppBarColors(
    containerColor: Color,
    scrolledContainerColor: Color,
    navigationIconContentColor: Color,
    titleContentColor: Color,
    actionIconContentColor: Color
): TopAppBarColors = TopAppBarDefaults.topAppBarColors(
    containerColor = containerColor,
    scrolledContainerColor = scrolledContainerColor,
    navigationIconContentColor = navigationIconContentColor,
    titleContentColor = titleContentColor,
    actionIconContentColor = actionIconContentColor
)
