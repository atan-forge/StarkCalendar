package com.stark.calendar.ui.settings

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ImportExport
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.core.net.toUri
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.stark.calendar.data.local.entity.HolidayEntity
import com.stark.calendar.BuildConfig
import com.stark.calendar.R
import com.stark.calendar.domain.holiday.HolidayCoverageSummary
import com.stark.calendar.ui.theme.*
import kotlinx.datetime.LocalDate
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBackClick: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val holidaySummary by viewModel.holidaySummary.collectAsState()
    val hasEvents by viewModel.hasEvents.collectAsState()
    val pendingHolidayImport by viewModel.pendingHolidayImport.collectAsState()
    val holidayImportBusy by viewModel.holidayImportBusy.collectAsState()
    val context = LocalContext.current
    val noEventsToExport = stringResource(R.string.no_events_to_export)
    val scope = rememberCoroutineScope()
    val holidayDataUrl = stringResource(R.string.holiday_data_url)
    val holidayWebsiteUnavailable = stringResource(R.string.holiday_website_unavailable)
    var showLicenses by remember { mutableStateOf(false) }
    
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
        onResult = { uri -> uri?.let { viewModel.exportData(it) } }
    )
    
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri -> uri?.let { viewModel.importData(it) } }
    )

    val holidayImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri -> uri?.let { viewModel.importHolidays(it) } }
    )

    LaunchedEffect(Unit) {
        viewModel.message.collectLatest { 
            snackbarHostState.showSnackbar(it)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings)) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = StarkBackground,
                    titleContentColor = StarkOnSurfacePrimary
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = StarkBackground
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.holidays_section),
                    style = MaterialTheme.typography.labelLarge,
                    color = StarkOnSurfaceSecondary
                )
                
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = StarkSurfaceElevated),
                    border = CardDefaults.outlinedCardBorder()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = null,
                                tint = StarkAccent,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.indonesian_holidays),
                                style = MaterialTheme.typography.titleMedium,
                                color = StarkOnSurfacePrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        HolidayCoverageContent(holidaySummary)
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { holidayImportLauncher.launch(arrayOf("application/json")) },
                            enabled = !holidayImportBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = StarkAccent, contentColor = StarkBackground),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.import_holidays))
                        }
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, holidayDataUrl.toUri())
                                    )
                                }.onFailure {
                                    scope.launch {
                                        snackbarHostState.showSnackbar(holidayWebsiteUnavailable)
                                    }
                                }
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = StarkAccent),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.get_holiday_data))
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.backup_section),
                    style = MaterialTheme.typography.labelLarge,
                    color = StarkOnSurfaceSecondary
                )
                
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = StarkSurfaceElevated),
                    border = CardDefaults.outlinedCardBorder()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.ImportExport,
                                contentDescription = null,
                                tint = StarkAccent,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.backup_and_import),
                                style = MaterialTheme.typography.titleMedium,
                                color = StarkOnSurfacePrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.backup_description),
                            style = MaterialTheme.typography.bodySmall,
                            color = StarkOnSurfaceSecondary
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    if (hasEvents) {
                                        exportLauncher.launch("stark_calendar_backup.json")
                                    } else {
                                        scope.launch {
                                            snackbarHostState.showSnackbar(noEventsToExport)
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = StarkAccent, contentColor = StarkBackground),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(stringResource(R.string.export_backup))
                            }
                            OutlinedButton(
                                onClick = { importLauncher.launch(arrayOf("application/json")) },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = StarkAccent),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(stringResource(R.string.import_backup))
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.about),
                    style = MaterialTheme.typography.labelLarge,
                    color = StarkOnSurfaceSecondary
                )
                
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = StarkSurfaceElevated),
                    border = CardDefaults.outlinedCardBorder()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = StarkAccent,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.about),
                                style = MaterialTheme.typography.titleMedium,
                                color = StarkOnSurfacePrimary
                            )
                        }

                        Divider(color = StarkDivider)

                        InfoItem(label = stringResource(R.string.version), value = BuildConfig.VERSION_NAME)
                        
                        Divider(color = StarkDivider)
                        
                        Column {
                            Text(
                                text = stringResource(R.string.privacy),
                                style = MaterialTheme.typography.bodyLarge,
                                color = StarkOnSurfacePrimary
                            )
                            Text(
                                text = stringResource(R.string.privacy_description),
                                style = MaterialTheme.typography.bodySmall,
                                color = StarkOnSurfaceSecondary
                            )
                        }

                        Divider(color = StarkDivider)

                        Column {
                            Text(
                                text = stringResource(R.string.permissions),
                                style = MaterialTheme.typography.bodyLarge,
                                color = StarkOnSurfacePrimary
                            )
                            Text(
                                text = stringResource(R.string.permissions_description),
                                style = MaterialTheme.typography.bodySmall,
                                color = StarkOnSurfaceSecondary
                            )
                        }
                        
                        Divider(color = StarkDivider)
                        
                        TextButton(
                            onClick = { showLicenses = true },
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text(stringResource(R.string.licenses), color = StarkAccent)
                        }
                    }
                }
            }
            
            Text(
                text = stringResource(R.string.app_name),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelSmall,
                color = StarkOnSurfaceDisabled
            )
        }
    }

    pendingHolidayImport?.let { preview ->
        HolidayImportConfirmationDialog(
            preview = preview,
            busy = holidayImportBusy,
            onConfirm = viewModel::confirmHolidayImport,
            onDismiss = viewModel::cancelHolidayImport
        )
    }

    if (showLicenses) {
        AlertDialog(
            onDismissRequest = { showLicenses = false },
            confirmButton = {
                TextButton(onClick = { showLicenses = false }) {
                    Text(stringResource(R.string.close), color = StarkAccent)
                }
            },
            title = { Text(stringResource(R.string.licenses), color = StarkOnSurfacePrimary) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val licenses = listOf(
                        stringResource(R.string.license_app),
                        stringResource(R.string.license_androidx),
                        stringResource(R.string.license_hilt),
                        stringResource(R.string.license_datetime),
                        stringResource(R.string.license_serialization)
                    )
                    licenses.forEach {
                        Text(it, color = StarkOnSurfaceSecondary, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            containerColor = StarkSurfaceElevated
        )
    }
}

@Composable
internal fun HolidayImportConfirmationDialog(
    preview: HolidayImportPreview,
    busy: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = {
            if (!busy) onDismiss()
        },
        title = {
            Text(
                text = if (preview.replacesExistingData) {
                    stringResource(R.string.replace_holiday_data_title, preview.year)
                } else {
                    stringResource(R.string.import_holiday_data_title, preview.year)
                }
            )
        },
        text = {
            if (preview.replacesExistingData) {
                Text(stringResource(R.string.replace_holiday_data_message))
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = !busy,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = if (preview.replacesExistingData) StarkDestructive else StarkAccent
                )
            ) {
                Text(
                    stringResource(
                        if (preview.replacesExistingData) R.string.replace else R.string.import_action
                    )
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy) {
                Text(stringResource(R.string.cancel))
            }
        },
        containerColor = StarkSurfaceElevated
    )
}

@Composable
fun HolidayCoverageContent(summary: HolidayCoverageSummary) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = when (val latestYear = summary.latestCoveredYear) {
                null -> stringResource(R.string.holiday_data_none)
                else -> stringResource(R.string.holiday_data_through, latestYear)
            },
            style = MaterialTheme.typography.bodySmall,
            color = StarkOnSurfaceSecondary
        )

        if (summary.missingNextYear != null) {
            Surface(
                color = StarkDestructive.copy(alpha = 0.12f),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.holiday_data_missing_year, summary.missingNextYear),
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = StarkDestructive
                )
            }
        }

        if (summary.upcomingHolidays.isNotEmpty()) {
            Text(
                text = stringResource(R.string.upcoming_holidays),
                style = MaterialTheme.typography.labelLarge,
                color = StarkOnSurfacePrimary
            )
            summary.upcomingHolidays.forEach { holiday ->
                UpcomingHolidayRow(holiday)
            }
        }
    }
}

@Composable
fun UpcomingHolidayRow(holiday: HolidayEntity) {
    val dateText = runCatching {
        val date = LocalDate.parse(holiday.date)
        "${date.month.name.lowercase().take(3).replaceFirstChar { it.uppercase() }} ${date.day}, ${date.year}"
    }.getOrDefault(holiday.date)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = holiday.name,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall,
            color = StarkOnSurfacePrimary
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = dateText,
            style = MaterialTheme.typography.bodySmall,
            color = StarkOnSurfaceSecondary,
            textAlign = TextAlign.End
        )
    }
}

@Composable
fun InfoItem(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = StarkOnSurfacePrimary, style = MaterialTheme.typography.bodyLarge)
        Text(text = value, color = StarkOnSurfaceSecondary, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun Divider(color: Color) {
    HorizontalDivider(modifier = Modifier.fillMaxWidth(), color = color)
}
