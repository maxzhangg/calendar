package com.localfirst.calendar.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.localfirst.calendar.ui.EventEditorState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventEditorDialog(
    editorState: EventEditorState,
    zoneIds: List<String>,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    onChange: (transform: (EventEditorState) -> EventEditorState) -> Unit,
) {
    var tzExpanded by remember { mutableStateOf(false) }
    var tzQuery by remember(editorState.sourceTzid) { mutableStateOf(editorState.sourceTzid) }

    val filteredZones = remember(zoneIds, tzQuery) {
        val q = tzQuery.trim()
        if (q.isEmpty()) zoneIds.take(120)
        else zoneIds.filter { it.contains(q, ignoreCase = true) }.take(120)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (editorState.id == null) "Create Event" else "Edit Event") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 540.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = editorState.title,
                    onValueChange = { value -> onChange { it.copy(title = value) } },
                    label = { Text("Title") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = editorState.description,
                    onValueChange = { value -> onChange { it.copy(description = value) } },
                    label = { Text("Description") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = editorState.color,
                    onValueChange = { value -> onChange { it.copy(color = value) } },
                    label = { Text("Color (hex #RRGGBB)") },
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editorState.startLocalRaw,
                        onValueChange = { value -> onChange { it.copy(startLocalRaw = value) } },
                        label = { Text("Start (yyyy-MM-dd HH:mm)") },
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = editorState.endLocalRaw,
                        onValueChange = { value -> onChange { it.copy(endLocalRaw = value) } },
                        label = { Text("End (yyyy-MM-dd HH:mm)") },
                        modifier = Modifier.weight(1f),
                    )
                }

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
                        label = { Text("Event timezone (IANA)") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = tzExpanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth(),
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
                                    onChange { it.copy(sourceTzid = tzid) }
                                    tzExpanded = false
                                },
                            )
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("All day")
                    Switch(
                        checked = editorState.isAllDay,
                        onCheckedChange = { value -> onChange { it.copy(isAllDay = value) } },
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Start uses late offset in DST overlap")
                    Checkbox(
                        checked = editorState.preferLateStartOffset,
                        onCheckedChange = { value -> onChange { it.copy(preferLateStartOffset = value) } },
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("End uses late offset in DST overlap")
                    Checkbox(
                        checked = editorState.preferLateEndOffset,
                        onCheckedChange = { value -> onChange { it.copy(preferLateEndOffset = value) } },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onChange { it.copy(sourceTzid = tzQuery.trim()) }
                onSave()
            }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
