package com.habitat.companion.v4.feature.settings

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.components.HabitatSurfaceCard
import com.habitat.companion.v4.core.domain.calendar.CalendarAccountInfo
import com.habitat.companion.v4.core.domain.model.AppSettings

/**
 * Aggregated Calendar Integration settings card (lives strictly inside Settings -> Integrations).
 * Houses R/W permission, sync toggle, default write calendar (searchable modal), focus-log auto-log,
 * horizon, all-day, home agenda, and a button to launch the adaptive Manage Visible Calendars picker.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsCalendarIntegrationCard(
    settings: AppSettings,
    calendars: List<CalendarAccountInfo>,
    hasReadPermission: Boolean,
    hasWritePermission: Boolean,
    onToggleEnabled: (Boolean) -> Unit,
    onToggleAllDay: (Boolean) -> Unit,
    onToggleShowOnHome: (Boolean) -> Unit,
    onToggleAutoLogFocus: (Boolean) -> Unit,
    onSetHorizonDays: (Int) -> Unit,
    onSelectWriteCalendar: (Long) -> Unit,
    onOpenVisiblePicker: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { onRefresh() }
    val writable = calendars.filter { it.isWritable }

    HabitatSurfaceCard(modifier = modifier.fillMaxWidth().testTag("settings_calendar_integration_card")) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Calendar Integration", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                    Text(
                        when {
                            hasReadPermission && hasWritePermission -> "Read & Write granted · ${calendars.size} calendars"
                            hasReadPermission -> "Read-only granted · grant Write to create events"
                            else -> "Permission required to read device calendars"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                }
                OutlinedButton(
                    onClick = { permLauncher.launch(arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)) },
                    shape = CircleShape,
                    modifier = Modifier.testTag("settings_calendar_perm_btn"),
                ) { Text(if (hasReadPermission && hasWritePermission) "Refresh" else "Grant", maxLines = 1, softWrap = false) }
            }

            CalToggle("Enable Calendar Sync", settings.calendarEnabled, onToggleEnabled)
            CalToggle("Show All-Day Events", settings.showAllDayEvents, onToggleAllDay)
            CalToggle("Show Today's Agenda on Home", settings.showCalendarOnHome, onToggleShowOnHome)
            CalToggle("Auto-Log Focus Sessions", settings.autoLogFocusSessionsToCalendar, onToggleAutoLogFocus)

            Text("Agenda Horizon", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppSettings.SUPPORTED_CALENDAR_HORIZONS.forEach { d ->
                    FilterChip(selected = settings.calendarHorizonDays == d, onClick = { onSetHorizonDays(d) }, label = { Text("${d}d", maxLines = 1, softWrap = false) })
                }
            }

            if (writable.isNotEmpty()) {
                val chosenId = settings.defaultWriteCalendarId ?: writable.first().id
                val chosen = writable.firstOrNull { it.id == chosenId } ?: writable.first()
                var pickerOpen by remember { mutableStateOf(false) }
                var query by remember { mutableStateOf("") }
                Text("Default Write Calendar", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                OutlinedButton(
                    onClick = { pickerOpen = true },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth().testTag("settings_calendar_default_write_btn"),
                ) {
                    Text("${chosen.displayName} (${writable.size} writable)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (pickerOpen) {
                    val filtered = writable.filter {
                        query.isBlank() || it.displayName.contains(query, ignoreCase = true) || it.accountName.contains(query, ignoreCase = true)
                    }
                    AlertDialog(
                        onDismissRequest = { pickerOpen = false },
                        title = { Text("Select Default Write Calendar") },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = query,
                                    onValueChange = { query = it },
                                    label = { Text("Filter calendars") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                LazyColumn(
                                    modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    items(filtered.size) { i ->
                                        val cal = filtered[i]
                                        TextButton(
                                            onClick = { onSelectWriteCalendar(cal.id); pickerOpen = false },
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Text(
                                                text = if (cal.id == chosenId) "✓ ${cal.displayName}" else cal.displayName,
                                                color = if (cal.id == chosenId) cs.primary else cs.onSurface,
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                        }
                                    }
                                }
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = { pickerOpen = false }) { Text("Done") }
                        },
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onOpenVisiblePicker, shape = CircleShape, modifier = Modifier.weight(1f).testTag("settings_calendar_manage_visible_btn")) {
                    Text("Manage Visible (${if (settings.selectedReadCalendarIds.isEmpty()) calendars.size else settings.selectedReadCalendarIds.size})", maxLines = 1, softWrap = false)
                }
                OutlinedButton(onClick = onRefresh, shape = CircleShape, modifier = Modifier.testTag("settings_calendar_refresh_btn")) {
                    Text("Sync", maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

@Composable
private fun CalToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
