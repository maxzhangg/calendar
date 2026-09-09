package com.localfirst.calendar.ui

import android.annotation.SuppressLint
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.ViewWeek
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.localfirst.calendar.data.EventEntity
import com.localfirst.calendar.ui.components.EventEditorDialog
import com.localfirst.calendar.ui.screens.DayScreen
import com.localfirst.calendar.ui.screens.MonthScreen
import com.localfirst.calendar.ui.screens.SettingsScreen
import com.localfirst.calendar.ui.screens.WeekScreen
import com.localfirst.calendar.util.parseHexColor
import com.localfirst.calendar.util.projectWeekEvents

@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarRoot(viewModel: AppViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackBarHostState = remember { SnackbarHostState() }
    var selectedEventId by rememberSaveable { mutableStateOf<String?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) viewModel.exportBackup(uri)
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) viewModel.importBackup(uri)
    }

    val bgColor = parseHexColor(state.settings.themeBgColor, Color(0xFFF4F7FB))
    val textColor = parseHexColor(state.settings.themeTextColor, Color(0xFF1B1F24))

    LaunchedEffect(state.infoMessage) {
        state.infoMessage?.let { message ->
            snackBarHostState.showSnackbar(message)
            viewModel.clearMessage()
        }
    }

    val weekProjection = remember(state.events, state.weekDays, state.viewerZoneId) {
        projectWeekEvents(
            events = state.events,
            weekDays = state.weekDays,
            viewerZoneId = state.viewerZoneId,
        )
    }

    MaterialTheme {
        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackBarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = when (state.tab) {
                                MainTab.WEEK -> "Week View"
                                MainTab.DAY -> "Day View"
                                MainTab.MONTH -> "Month View"
                                MainTab.SETTINGS -> "Settings"
                            },
                            color = textColor,
                        )
                    },
                    actions = {
                        if (state.tab != MainTab.SETTINGS) {
                            TextButton(onClick = { viewModel.previousWeek() }) { Text("<", color = textColor) }
                            TextButton(onClick = { viewModel.goToToday() }) { Text("Today", color = textColor) }
                            TextButton(onClick = { viewModel.nextWeek() }) { Text(">", color = textColor) }
                        }
                    },
                )
            },
            floatingActionButton = {
                if (state.tab != MainTab.SETTINGS) {
                    FloatingActionButton(onClick = { viewModel.openCreateEditor() }) {
                        Text("+")
                    }
                }
            },
            bottomBar = {
                NavigationBar {
                    NavigationBarItem(
                        selected = state.tab == MainTab.WEEK,
                        onClick = { viewModel.switchTab(MainTab.WEEK) },
                        icon = { Icon(Icons.Default.ViewWeek, contentDescription = "Week") },
                        label = { Text("Week") },
                    )
                    NavigationBarItem(
                        selected = state.tab == MainTab.DAY,
                        onClick = { viewModel.switchTab(MainTab.DAY) },
                        icon = { Icon(Icons.Default.Today, contentDescription = "Day") },
                        label = { Text("Day") },
                    )
                    NavigationBarItem(
                        selected = state.tab == MainTab.MONTH,
                        onClick = { viewModel.switchTab(MainTab.MONTH) },
                        icon = { Icon(Icons.Default.CalendarMonth, contentDescription = "Month") },
                        label = { Text("Month") },
                    )
                    NavigationBarItem(
                        selected = state.tab == MainTab.SETTINGS,
                        onClick = { viewModel.switchTab(MainTab.SETTINGS) },
                        icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
                        label = { Text("Settings") },
                    )
                }
            },
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(bgColor)
                    .padding(padding),
            ) {
                when (state.tab) {
                    MainTab.WEEK -> WeekScreen(
                        weekDays = state.weekDays,
                        projection = weekProjection,
                        textColor = textColor,
                        onDateTap = viewModel::selectDate,
                        onHourTap = { hour -> viewModel.openCreateEditor(hour) },
                        onEventTap = { eventId -> selectedEventId = eventId },
                    )

                    MainTab.DAY -> DayScreen(
                        date = state.selectedDate,
                        projection = weekProjection,
                        textColor = textColor,
                        onEventTap = { eventId -> selectedEventId = eventId },
                    )

                    MainTab.MONTH -> MonthScreen(
                        anchorDate = state.anchorDate,
                        events = state.events,
                        viewerZoneId = state.viewerZoneId,
                        textColor = textColor,
                        onDateTap = {
                            viewModel.selectDate(it)
                            viewModel.switchTab(MainTab.DAY)
                        },
                    )

                    MainTab.SETTINGS -> SettingsScreen(
                        settings = state.settings,
                        zoneIds = state.zoneIds,
                        restoreMode = state.restoreMode,
                        textColor = textColor,
                        onSaveTheme = viewModel::saveTheme,
                        onDefaultTimezoneChanged = viewModel::setDefaultTimezone,
                        onRestoreModeChanged = viewModel::setRestoreMode,
                        onExportBackup = {
                            exportLauncher.launch("calendar-backup-${System.currentTimeMillis()}.json")
                        },
                        onImportBackup = {
                            importLauncher.launch(arrayOf("application/json", "text/plain"))
                        },
                    )
                }

                if (state.isBusy) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0x66000000)),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }
        }
    }

    if (state.isEditorVisible) {
        EventEditorDialog(
            editorState = state.editorState,
            zoneIds = state.zoneIds,
            onDismiss = viewModel::closeEditor,
            onSave = viewModel::saveEditor,
            onChange = viewModel::updateEditor,
        )
    }

    selectedEventId?.let { eventId ->
        val event = viewModel.eventById(eventId)
        if (event != null) {
            EventDetailDialog(
                event = event,
                localRange = viewModel.localEventTimeRange(event),
                onDismiss = { selectedEventId = null },
                onEdit = {
                    selectedEventId = null
                    viewModel.openEditEditor(event)
                },
                onDelete = {
                    selectedEventId = null
                    viewModel.deleteEvent(event.id)
                },
            )
        }
    }
}

@Composable
private fun EventDetailDialog(
    event: EventEntity,
    localRange: String,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(event.title) },
        text = {
            Text(
                text = "Local: $localRange\nSource: ${event.sourceLocalStart} -> ${event.sourceLocalEnd} (${event.sourceTzid})",
            )
        },
        confirmButton = {
            TextButton(onClick = onEdit) {
                Text("Edit")
            }
        },
        dismissButton = {
            TextButton(onClick = onDelete) {
                Text("Delete")
            }
        },
    )
}
