package com.localfirst.calendar.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.localfirst.calendar.data.RestoreMode
import com.localfirst.calendar.data.SettingsEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: SettingsEntity,
    zoneIds: List<String>,
    restoreMode: RestoreMode,
    textColor: Color,
    onSaveTheme: (bgHex: String, textHex: String) -> Unit,
    onDefaultTimezoneChanged: (String) -> Unit,
    onRestoreModeChanged: (RestoreMode) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
) {
    var bgText by remember(settings.themeBgColor) { mutableStateOf(settings.themeBgColor) }
    var fgText by remember(settings.themeTextColor) { mutableStateOf(settings.themeTextColor) }
    var tzExpanded by remember { mutableStateOf(false) }
    var tzQuery by remember(settings.defaultEventTzid) { mutableStateOf(settings.defaultEventTzid) }

    val filteredZones = remember(zoneIds, tzQuery) {
        val q = tzQuery.trim()
        if (q.isBlank()) zoneIds.take(100) else zoneIds.filter { it.contains(q, true) }.take(100)
    }

    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(text = "Theme", color = textColor)
        OutlinedTextField(
            value = bgText,
            onValueChange = { bgText = it },
            label = { Text("Background #RRGGBB") },
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = fgText,
            onValueChange = { fgText = it },
            label = { Text("Text #RRGGBB") },
            modifier = Modifier.fillMaxWidth(),
        )
        Button(onClick = { onSaveTheme(bgText, fgText) }) {
            Text("Save Theme")
        }

        Text(text = "Default Event Timezone", color = textColor)
        ExposedDropdownMenuBox(
            expanded = tzExpanded,
            onExpandedChange = { tzExpanded = !tzExpanded },
        ) {
            OutlinedTextField(
                value = tzQuery,
                onValueChange = {
                    tzQuery = it
                    tzExpanded = true
                },
                label = { Text("IANA Timezone") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = tzExpanded) },
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(),
            )
            ExposedDropdownMenu(
                expanded = tzExpanded,
                onDismissRequest = { tzExpanded = false },
            ) {
                filteredZones.forEach { tzid ->
                    DropdownMenuItem(
                        text = { Text(tzid) },
                        onClick = {
                            tzQuery = tzid
                            tzExpanded = false
                            onDefaultTimezoneChanged(tzid)
                        },
                    )
                }
            }
        }

        Text(text = "Restore Mode", color = textColor)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RadioButton(
                selected = restoreMode == RestoreMode.MERGE,
                onClick = { onRestoreModeChanged(RestoreMode.MERGE) },
            )
            Text(text = "Merge", color = textColor, modifier = Modifier.padding(top = 12.dp))
            RadioButton(
                selected = restoreMode == RestoreMode.OVERWRITE,
                onClick = { onRestoreModeChanged(RestoreMode.OVERWRITE) },
            )
            Text(text = "Overwrite", color = textColor, modifier = Modifier.padding(top = 12.dp))
        }

        Text(text = "Backup", color = textColor)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = onExportBackup) {
                Text("Export JSON")
            }
            Button(onClick = onImportBackup) {
                Text("Import JSON")
            }
        }
    }
}
