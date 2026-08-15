package com.stark.calendar.ui.event

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import com.stark.calendar.R
import com.stark.calendar.domain.model.DeleteScope
import com.stark.calendar.domain.model.RecurrenceEditScope
import com.stark.calendar.ui.month.getEventColor
import com.stark.calendar.ui.theme.*
import java.text.DateFormat
import java.util.Date
import kotlinx.datetime.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventScreen(
    viewModel: EventViewModel,
    onBackClick: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    
    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }
    var showStartTimePicker by remember { mutableStateOf(false) }
    var showEndTimePicker by remember { mutableStateOf(false) }
    var showPermissionRationale by remember { mutableStateOf(false) }
    var showExactAlarmRationale by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showEditRecurrenceDialog by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { isGranted ->
            if (isGranted) viewModel.onReminderToggle(true)
        }
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (uiState.id == 0L) R.string.new_event else R.string.edit_event)) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.cancel))
                    }
                },
                actions = {
                    if (uiState.id != 0L) {
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = stringResource(R.string.delete_event),
                                tint = StarkDestructive
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            if (uiState.occurrenceDate != null &&
                                (uiState.recurrence != RecurrenceType.NONE || uiState.recurrenceId != null)
                            ) {
                                showEditRecurrenceDialog = true
                            } else {
                                viewModel.onSave(onBackClick)
                            }
                        },
                        enabled = uiState.validation.isValid
                    ) {
                        Icon(Icons.Default.Check, contentDescription = stringResource(R.string.save))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = StarkBackground,
                    titleContentColor = StarkOnSurfacePrimary
                )
            )
        },
        containerColor = StarkBackground
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            OutlinedTextField(
                value = uiState.title,
                onValueChange = viewModel::onTitleChange,
                label = { Text(stringResource(R.string.event_title)) },
                isError = uiState.validation.titleError != null,
                modifier = Modifier.fillMaxWidth(),
                textStyle = MaterialTheme.typography.titleLarge,
                singleLine = true,
                supportingText = uiState.validation.titleError?.let { error ->
                    {
                        Text(
                            text = stringResource(
                                when (error) {
                                    EventValidationError.TITLE_REQUIRED -> R.string.title_required
                                    EventValidationError.TITLE_TOO_LONG -> R.string.title_too_long
                                    else -> R.string.title_required
                                }
                            )
                        )
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = StarkSurface,
                    unfocusedContainerColor = StarkSurface,
                    focusedTextColor = StarkOnSurfacePrimary,
                    unfocusedTextColor = StarkOnSurfacePrimary,
                    focusedBorderColor = StarkAccent,
                    unfocusedBorderColor = StarkDivider,
                    focusedLabelColor = StarkAccent,
                    unfocusedLabelColor = StarkOnSurfaceSecondary,
                    cursorColor = StarkAccent,
                    errorBorderColor = StarkDestructive,
                    errorLabelColor = StarkDestructive,
                    errorSupportingTextColor = StarkDestructive
                )
            )

            EventSection(title = stringResource(R.string.schedule)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.all_day), color = StarkOnSurfacePrimary, style = MaterialTheme.typography.bodyLarge)
                    Switch(
                        checked = uiState.isAllDay,
                        onCheckedChange = viewModel::onAllDayToggle,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = StarkAccent,
                            checkedTrackColor = StarkAccent.copy(alpha = 0.5f)
                        )
                    )
                }

                HorizontalDivider(color = StarkDivider)

                DateTimeRow(
                    label = stringResource(R.string.starts),
                    date = uiState.startDate,
                    time = if (uiState.isAllDay) null else uiState.startTime,
                    onDateClick = { showStartDatePicker = true },
                    onTimeClick = { showStartTimePicker = true }
                )

                DateTimeRow(
                    label = stringResource(R.string.ends),
                    date = uiState.endDate,
                    time = if (uiState.isAllDay) null else uiState.endTime,
                    onDateClick = { showEndDatePicker = true },
                    onTimeClick = { showEndTimePicker = true }
                )
                uiState.validation.dateTimeError?.let { error ->
                    Text(
                        text = stringResource(
                            when (error) {
                                EventValidationError.END_DATE_BEFORE_START -> R.string.end_date_before_start
                                EventValidationError.END_TIME_NOT_AFTER_START -> R.string.end_time_not_after_start
                                else -> R.string.end_date_before_start
                            }
                        ),
                        color = StarkDestructive,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            EventControlSurface {
                RecurrenceSelector(
                    selected = uiState.recurrence,
                    onSelect = viewModel::onRecurrenceChange
                )
            }

            EventControlSurface {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.reminder), color = StarkOnSurfacePrimary, style = MaterialTheme.typography.bodyLarge)
                    Switch(
                        checked = uiState.reminderEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                val hasPermission = ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.POST_NOTIFICATIONS
                                ) == PackageManager.PERMISSION_GRANTED
                                
                                if (!hasPermission) {
                                    showPermissionRationale = true
                                    return@Switch
                                }
                            }
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                                if (!alarmManager.canScheduleExactAlarms()) {
                                    showExactAlarmRationale = true
                                }
                            }
                            viewModel.onReminderToggle(enabled)
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = StarkAccent,
                            checkedTrackColor = StarkAccent.copy(alpha = 0.5f)
                        )
                    )
                }
                
                if (uiState.reminderEnabled) {
                    ReminderOffsetSelector(
                        selectedOffset = uiState.reminderOffset,
                        onSelect = viewModel::onReminderOffsetChange
                    )
                }
            }

            EventControlSurface {
                Text(stringResource(R.string.color_label), color = StarkOnSurfaceSecondary, style = MaterialTheme.typography.bodyMedium)
                ColorPicker(
                    selectedColor = uiState.colorLabel,
                    onColorSelect = viewModel::onColorChange
                )
            }
        }
    }

    if (showPermissionRationale) {
        AlertDialog(
            onDismissRequest = { showPermissionRationale = false },
            title = { Text(stringResource(R.string.enable_notifications), color = StarkOnSurfacePrimary) },
            text = { Text(stringResource(R.string.notification_permission_message), color = StarkOnSurfaceSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    showPermissionRationale = false
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }) {
                    Text(stringResource(R.string.allow), color = StarkAccent)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPermissionRationale = false }) {
                    Text(stringResource(R.string.not_now), color = StarkOnSurfacePrimary)
                }
            },
            containerColor = StarkSurfaceElevated
        )
    }

    if (showExactAlarmRationale) {
        AlertDialog(
            onDismissRequest = { showExactAlarmRationale = false },
            title = { Text(stringResource(R.string.improve_reminder_accuracy), color = StarkOnSurfacePrimary) },
            text = {
                Text(
                    stringResource(R.string.exact_alarm_message),
                    color = StarkOnSurfaceSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showExactAlarmRationale = false
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
                        }
                    }
                }) {
                    Text(stringResource(R.string.open_settings), color = StarkAccent)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExactAlarmRationale = false }) {
                    Text(stringResource(R.string.not_now), color = StarkOnSurfacePrimary)
                }
            },
            containerColor = StarkSurfaceElevated
        )
    }

    if (showStartDatePicker) {
        StarkDatePickerDialog(
            initialDate = uiState.startDate,
            onDateSelected = { 
                viewModel.onStartDateChange(it)
                showStartDatePicker = false 
            },
            onDismiss = { showStartDatePicker = false }
        )
    }

    if (showEndDatePicker) {
        StarkDatePickerDialog(
            initialDate = uiState.endDate,
            onDateSelected = { 
                viewModel.onEndDateChange(it)
                showEndDatePicker = false 
            },
            onDismiss = { showEndDatePicker = false }
        )
    }

    if (showStartTimePicker) {
        StarkTimePickerDialog(
            initialTime = uiState.startTime,
            onTimeSelected = {
                viewModel.onStartTimeChange(it)
                showStartTimePicker = false
            },
            onDismiss = { showStartTimePicker = false }
        )
    }

    if (showEndTimePicker) {
        StarkTimePickerDialog(
            initialTime = uiState.endTime,
            onTimeSelected = {
                viewModel.onEndTimeChange(it)
                showEndTimePicker = false
            },
            onDismiss = { showEndTimePicker = false }
        )
    }

    if (showDeleteDialog) {
        EventDeleteDialog(
            isRecurring = uiState.recurrence != RecurrenceType.NONE || uiState.recurrenceId != null,
            onConfirm = { scope ->
                showDeleteDialog = false
                viewModel.onDelete(scope, onBackClick)
            },
            onDismiss = { showDeleteDialog = false }
        )
    }

    if (showEditRecurrenceDialog) {
        EditRecurringEventDialog(
            onConfirm = { scope ->
                showEditRecurrenceDialog = false
                viewModel.onSave(scope, onBackClick)
            },
            onDismiss = { showEditRecurrenceDialog = false }
        )
    }
}

@Composable
private fun EventSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = StarkOnSurfaceSecondary
        )
        EventControlSurface(content)
    }
}

@Composable
private fun EventControlSurface(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = StarkSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, StarkDivider.copy(alpha = 0.8f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

@Composable
fun EditRecurringEventDialog(
    onConfirm: (RecurrenceEditScope) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.edit_recurring_event), color = StarkOnSurfacePrimary) },
        text = { Text(stringResource(R.string.choose_events_to_change), color = StarkOnSurfaceSecondary) },
        confirmButton = {
            Column(modifier = Modifier.fillMaxWidth()) {
                RecurringScopeButton(
                    title = stringResource(R.string.this_event_only),
                    hint = stringResource(R.string.this_event_only_hint),
                    tint = StarkAccent,
                    onClick = { onConfirm(RecurrenceEditScope.THIS_ONLY) }
                )
                RecurringScopeButton(
                    title = stringResource(R.string.this_and_following),
                    hint = stringResource(R.string.this_and_following_hint),
                    tint = StarkAccent,
                    onClick = { onConfirm(RecurrenceEditScope.THIS_AND_FOLLOWING) }
                )
                RecurringScopeButton(
                    title = stringResource(R.string.all_events),
                    hint = stringResource(R.string.all_events_in_series_hint),
                    tint = StarkAccent,
                    onClick = { onConfirm(RecurrenceEditScope.ALL) }
                )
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

@Composable
fun EventDeleteDialog(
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
                    RecurringScopeButton(
                        title = stringResource(R.string.this_event_only),
                        hint = stringResource(R.string.delete_this_event_only_hint),
                        tint = StarkAccent,
                        onClick = { onConfirm(DeleteScope.THIS_ONLY) }
                    )
                    RecurringScopeButton(
                        title = stringResource(R.string.this_and_following),
                        hint = stringResource(R.string.delete_this_and_following_hint),
                        tint = StarkAccent,
                        onClick = { onConfirm(DeleteScope.THIS_AND_FOLLOWING) }
                    )
                    RecurringScopeButton(
                        title = stringResource(R.string.all_events_in_series),
                        hint = stringResource(R.string.delete_all_events_hint),
                        tint = StarkDestructive,
                        onClick = { onConfirm(DeleteScope.ALL) }
                    )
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

@Composable
private fun RecurringScopeButton(
    title: String,
    hint: String,
    tint: Color,
    onClick: () -> Unit
) {
    TextButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(title, color = tint)
            Text(hint, color = StarkOnSurfaceSecondary, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun ReminderOffsetSelector(
    selectedOffset: Int,
    onSelect: (Int) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val offsets = listOf(
        0 to stringResource(R.string.at_event_time),
        5 to pluralStringResource(R.plurals.minutes_before, 5, 5),
        10 to pluralStringResource(R.plurals.minutes_before, 10, 10),
        15 to pluralStringResource(R.plurals.minutes_before, 15, 15),
        30 to pluralStringResource(R.plurals.minutes_before, 30, 30),
        60 to stringResource(R.string.hour_before),
        1440 to stringResource(R.string.day_before)
    )
    
    Box {
        Surface(
            onClick = { expanded = true },
            color = StarkSurfaceElevated,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.alert), color = StarkOnSurfacePrimary, style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = offsets.find { it.first == selectedOffset }?.second
                        ?: pluralStringResource(R.plurals.minutes_before, selectedOffset, selectedOffset),
                    color = StarkAccent,
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }
        
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(StarkSurfaceElevated)
        ) {
            offsets.forEach { (offset, label) ->
                DropdownMenuItem(
                    text = { Text(label, color = StarkOnSurfacePrimary) },
                    onClick = {
                        onSelect(offset)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun DateTimeRow(
    label: String,
    date: LocalDate,
    time: LocalTime?,
    onDateClick: () -> Unit,
    onTimeClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = StarkOnSurfacePrimary, style = MaterialTheme.typography.bodyLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(
                onClick = onDateClick,
                color = StarkSurfaceElevated,
                shape = MaterialTheme.shapes.small
            ) {
                Text(
                    text = DateFormat.getDateInstance(DateFormat.MEDIUM).format(
                        Date(date.atStartOfDayIn(TimeZone.currentSystemDefault()).toEpochMilliseconds())
                    ),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    color = StarkAccent,
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            if (time != null) {
                Surface(
                    onClick = onTimeClick,
                    color = StarkSurfaceElevated,
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = time.toString().take(5),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        color = StarkAccent,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        }
    }
}

@Composable
fun RecurrenceSelector(
    selected: RecurrenceType,
    onSelect: (RecurrenceType) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    
    Box {
        Surface(
            onClick = { expanded = true },
            color = StarkSurfaceElevated,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.repeat), color = StarkOnSurfacePrimary, style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = recurrenceLabel(selected),
                    color = StarkAccent,
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }
        
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(StarkSurfaceElevated)
        ) {
            RecurrenceType.entries.forEach { type ->
                DropdownMenuItem(
                    text = { Text(recurrenceLabel(type), color = StarkOnSurfacePrimary) },
                    onClick = {
                        onSelect(type)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun recurrenceLabel(type: RecurrenceType): String = when (type) {
    RecurrenceType.NONE -> stringResource(R.string.repeat_none)
    RecurrenceType.DAILY -> stringResource(R.string.repeat_daily)
    RecurrenceType.WEEKLY -> stringResource(R.string.repeat_weekly)
    RecurrenceType.MONTHLY -> stringResource(R.string.repeat_monthly)
    RecurrenceType.YEARLY -> stringResource(R.string.repeat_yearly)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StarkDatePickerDialog(
    initialDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialDate.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                datePickerState.selectedDateMillis?.let {
                    val date = kotlin.time.Instant.fromEpochMilliseconds(it).toLocalDateTime(TimeZone.UTC).date
                    onDateSelected(date)
                }
            }) {
                Text(stringResource(R.string.ok), color = StarkAccent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel), color = StarkOnSurfaceSecondary)
            }
        },
        colors = DatePickerDefaults.colors(
            containerColor = StarkSurfaceElevated
        )
    ) {
        DatePicker(
            state = datePickerState,
            colors = DatePickerDefaults.colors(
                containerColor = StarkSurfaceElevated,
                titleContentColor = StarkOnSurfacePrimary,
                headlineContentColor = StarkOnSurfacePrimary,
                weekdayContentColor = StarkOnSurfaceSecondary,
                subheadContentColor = StarkOnSurfaceSecondary,
                yearContentColor = StarkOnSurfacePrimary,
                currentYearContentColor = StarkAccent,
                selectedYearContentColor = StarkBackground,
                selectedYearContainerColor = StarkAccent,
                dayContentColor = StarkOnSurfacePrimary,
                selectedDayContentColor = StarkBackground,
                selectedDayContainerColor = StarkAccent,
                todayContentColor = StarkAccent,
                todayDateBorderColor = StarkAccent
            )
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StarkTimePickerDialog(
    initialTime: LocalTime,
    onTimeSelected: (LocalTime) -> Unit,
    onDismiss: () -> Unit
) {
    val timePickerState = rememberTimePickerState(
        initialHour = initialTime.hour,
        initialMinute = initialTime.minute,
        is24Hour = true
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = StarkSurfaceElevated,
            modifier = Modifier.wrapContentSize().padding(24.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.select_time),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = StarkOnSurfaceSecondary
                )
                TimePicker(
                    state = timePickerState,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = StarkSurface,
                        clockDialSelectedContentColor = StarkBackground,
                        clockDialUnselectedContentColor = StarkOnSurfacePrimary,
                        selectorColor = StarkAccent,
                        periodSelectorBorderColor = StarkDivider,
                        periodSelectorSelectedContainerColor = StarkAccent,
                        periodSelectorUnselectedContainerColor = StarkSurface,
                        periodSelectorSelectedContentColor = StarkBackground,
                        periodSelectorUnselectedContentColor = StarkOnSurfacePrimary,
                        timeSelectorSelectedContainerColor = StarkAccent,
                        timeSelectorUnselectedContainerColor = StarkSurface,
                        timeSelectorSelectedContentColor = StarkBackground,
                        timeSelectorUnselectedContentColor = StarkOnSurfacePrimary
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.cancel), color = StarkOnSurfaceSecondary)
                    }
                    TextButton(onClick = {
                        onTimeSelected(LocalTime(timePickerState.hour, timePickerState.minute))
                    }) {
                        Text(stringResource(R.string.ok), color = StarkAccent)
                    }
                }
            }
        }
    }
}

@Composable
fun ColorPicker(
    selectedColor: String,
    onColorSelect: (String) -> Unit
) {
    val colors = listOf("blue", "green", "orange", "purple", "red", "yellow", "pink", "teal")
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(vertical = 4.dp)
    ) {
        items(colors) { colorLabel ->
            val isSelected = selectedColor == colorLabel
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .border(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) StarkOnSurfacePrimary else Color.Transparent,
                        shape = CircleShape
                    )
                    .padding(4.dp)
                    .background(getEventColor(colorLabel), CircleShape)
                    .clickable { onColorSelect(colorLabel) }
                    .semantics {
                        contentDescription = colorLabel
                        selected = isSelected
                    },
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(StarkBackground, CircleShape)
                    )
                }
            }
        }
    }
}
