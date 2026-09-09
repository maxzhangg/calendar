package com.localfirst.calendar.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.localfirst.calendar.CalendarApp
import com.localfirst.calendar.data.EventEntity
import com.localfirst.calendar.data.RestoreMode
import com.localfirst.calendar.data.SettingsEntity
import com.localfirst.calendar.data.defaultSettings
import com.localfirst.calendar.util.DraftValidationResult
import com.localfirst.calendar.util.EventDraft
import com.localfirst.calendar.util.buildEventFromDraft
import com.localfirst.calendar.util.currentWeekDays
import com.localfirst.calendar.util.enforceReadableText
import com.localfirst.calendar.util.formatLocalDateTime
import com.localfirst.calendar.util.normalizeHex
import com.localfirst.calendar.util.parseHexColor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

enum class MainTab {
    WEEK,
    DAY,
    MONTH,
    SETTINGS,
}

data class EventEditorState(
    val id: String? = null,
    val title: String = "",
    val description: String = "",
    val color: String = "#3A7AFE",
    val isAllDay: Boolean = false,
    val startLocalRaw: String = "",
    val endLocalRaw: String = "",
    val sourceTzid: String = ZoneId.systemDefault().id,
    val preferLateStartOffset: Boolean = false,
    val preferLateEndOffset: Boolean = false,
)

data class AppUiState(
    val tab: MainTab = MainTab.WEEK,
    val anchorDate: LocalDate = LocalDate.now(),
    val selectedDate: LocalDate = LocalDate.now(),
    val events: List<EventEntity> = emptyList(),
    val settings: SettingsEntity = defaultSettings(System.currentTimeMillis()),
    val isEditorVisible: Boolean = false,
    val editorState: EventEditorState = EventEditorState(),
    val infoMessage: String? = null,
    val isBusy: Boolean = false,
    val zoneIds: List<String> = ZoneId.getAvailableZoneIds().toList().sorted(),
    val restoreMode: RestoreMode = RestoreMode.MERGE,
) {
    val weekDays: List<LocalDate>
        get() = currentWeekDays(anchorDate)

    val viewerZoneId: ZoneId
        get() = ZoneId.systemDefault()
}

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as CalendarApp).repository

    private val _uiState = MutableStateFlow(AppUiState())
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureDefaultSettings()
        }

        viewModelScope.launch {
            repository.observeEvents().collect { events ->
                _uiState.update { it.copy(events = events) }
            }
        }

        viewModelScope.launch {
            repository.observeSettings().collect { settings ->
                _uiState.update { it.copy(settings = settings) }
            }
        }
    }

    fun switchTab(tab: MainTab) {
        _uiState.update { it.copy(tab = tab) }
    }

    fun nextWeek() {
        _uiState.update { it.copy(anchorDate = it.anchorDate.plusWeeks(1)) }
    }

    fun previousWeek() {
        _uiState.update { it.copy(anchorDate = it.anchorDate.minusWeeks(1)) }
    }

    fun goToToday() {
        val today = LocalDate.now()
        _uiState.update { it.copy(anchorDate = today, selectedDate = today) }
    }

    fun selectDate(date: LocalDate) {
        _uiState.update { it.copy(selectedDate = date) }
    }

    fun openCreateEditor(selectedHour: Int? = null) {
        val state = _uiState.value
        val start = LocalDateTime.of(state.selectedDate, java.time.LocalTime.of(selectedHour ?: 9, 0))
        val end = start.plusHours(1)

        _uiState.update {
            it.copy(
                isEditorVisible = true,
                editorState = EventEditorState(
                    startLocalRaw = formatLocalDateTime(start),
                    endLocalRaw = formatLocalDateTime(end),
                    sourceTzid = it.settings.defaultEventTzid,
                ),
            )
        }
    }

    fun openEditEditor(event: EventEntity) {
        _uiState.update {
            it.copy(
                isEditorVisible = true,
                editorState = EventEditorState(
                    id = event.id,
                    title = event.title,
                    description = event.description,
                    color = event.color,
                    isAllDay = event.isAllDay,
                    startLocalRaw = event.sourceLocalStart,
                    endLocalRaw = event.sourceLocalEnd,
                    sourceTzid = event.sourceTzid,
                    preferLateStartOffset = event.dstFoldStart == 1,
                    preferLateEndOffset = event.dstFoldEnd == 1,
                ),
            )
        }
    }

    fun closeEditor() {
        _uiState.update { it.copy(isEditorVisible = false) }
    }

    fun updateEditor(transform: (EventEditorState) -> EventEditorState) {
        _uiState.update { it.copy(editorState = transform(it.editorState)) }
    }

    fun saveEditor() {
        val ui = _uiState.value
        val existing = ui.events.firstOrNull { it.id == ui.editorState.id }
        val draft = EventDraft(
            title = ui.editorState.title,
            description = ui.editorState.description,
            color = normalizeHex(ui.editorState.color, "#3A7AFE"),
            isAllDay = ui.editorState.isAllDay,
            startLocalRaw = ui.editorState.startLocalRaw,
            endLocalRaw = ui.editorState.endLocalRaw,
            sourceTzid = ui.editorState.sourceTzid,
            preferLateStartOffset = ui.editorState.preferLateStartOffset,
            preferLateEndOffset = ui.editorState.preferLateEndOffset,
        )

        when (val result = buildEventFromDraft(draft, existing = existing)) {
            is DraftValidationResult.Error -> {
                showMessage(result.message)
            }

            is DraftValidationResult.Success -> {
                viewModelScope.launch {
                    repository.upsertEvent(result.event)
                    _uiState.update { it.copy(isEditorVisible = false) }
                    showMessage("Event saved")
                }
            }
        }
    }

    fun deleteEvent(eventId: String) {
        viewModelScope.launch {
            repository.softDeleteEvent(eventId)
            showMessage("Event deleted")
        }
    }

    fun saveTheme(bgRaw: String, textRaw: String) {
        val current = _uiState.value.settings
        val bgHex = normalizeHex(bgRaw, current.themeBgColor)
        val requestedTextHex = normalizeHex(textRaw, current.themeTextColor)
        val bgColor = parseHexColor(bgHex, androidx.compose.ui.graphics.Color(0xFFF4F7FB))
        val requestedTextColor = parseHexColor(requestedTextHex, androidx.compose.ui.graphics.Color(0xFF1B1F24))
        val correctedText = if (current.autoContrastGuard) enforceReadableText(bgColor, requestedTextColor) else requestedTextColor
        val correctedHex = "#%02X%02X%02X".format(
            (correctedText.red * 255).toInt(),
            (correctedText.green * 255).toInt(),
            (correctedText.blue * 255).toInt(),
        )

        val updated = current.copy(
            themeBgColor = bgHex,
            themeTextColor = correctedHex,
            updatedAtUtcMillis = System.currentTimeMillis(),
        )

        viewModelScope.launch {
            repository.upsertSettings(updated)
            if (correctedHex != requestedTextHex) {
                showMessage("Text color adjusted for readability")
            } else {
                showMessage("Theme updated")
            }
        }
    }

    fun setDefaultTimezone(tzid: String) {
        val current = _uiState.value.settings
        val updated = current.copy(defaultEventTzid = tzid, updatedAtUtcMillis = System.currentTimeMillis())
        viewModelScope.launch {
            repository.upsertSettings(updated)
            showMessage("Default timezone updated")
        }
    }

    fun setRestoreMode(mode: RestoreMode) {
        _uiState.update { it.copy(restoreMode = mode) }
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            runCatching {
                val json = repository.exportBackupJson()
                val resolver = getApplication<Application>().contentResolver
                resolver.openOutputStream(uri)?.use { stream ->
                    stream.write(json.toByteArray(Charsets.UTF_8))
                } ?: error("Cannot open destination")
            }.onSuccess {
                showMessage("Backup exported")
            }.onFailure {
                showMessage("Backup failed: ${it.message}")
            }
            _uiState.update { it.copy(isBusy = false) }
        }
    }

    fun importBackup(uri: Uri) {
        val mode = _uiState.value.restoreMode
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            runCatching {
                val resolver = getApplication<Application>().contentResolver
                val content = resolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                    ?: error("Cannot read backup file")
                repository.restoreFromBackupJson(content, mode)
            }.onSuccess { summary ->
                showMessage("Restore success: imported ${summary.imported}, skipped ${summary.skipped}")
            }.onFailure {
                showMessage("Restore failed: ${it.message}")
            }
            _uiState.update { it.copy(isBusy = false) }
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(infoMessage = null) }
    }

    private fun showMessage(message: String) {
        _uiState.update { it.copy(infoMessage = message) }
    }

    fun eventById(id: String): EventEntity? = _uiState.value.events.firstOrNull { it.id == id }

    fun localEventTimeRange(event: EventEntity): String {
        val zone = ZoneId.systemDefault()
        val start = Instant.ofEpochMilli(event.startUtcMillis).atZone(zone)
        val end = Instant.ofEpochMilli(event.endUtcMillis).atZone(zone)
        return "${start.toLocalDateTime()} -> ${end.toLocalDateTime()} (${zone.id})"
    }
}
