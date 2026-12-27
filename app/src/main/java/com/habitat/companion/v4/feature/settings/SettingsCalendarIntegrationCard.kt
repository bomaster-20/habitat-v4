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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.components.HabitatSurfaceCard
import com.habitat.companion.v4.core.domain.calendar.CalendarAccountInfo
import com.habitat.companion.v4.core.domain.model.AppSettings

/**
 * Aggregated Calendar Integration settings card (lives strictly inside Settings -> Integrations).
 * Houses R/W permission, sync toggle, default write calendar, focus-log auto-log, horizon, all-day, home agenda,
 * and a button to launch the adaptive Manage Visible Calendars picker.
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
                Text("Default Write Calendar", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                val chosenId = settings.defaultWriteCalendarId ?: writable.first().id
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    writable.forEach { cal ->
                        FilterChip(selected = cal.id == chosenId, onClick = { onSelectWriteCalendar(cal.id) }, label = { Text(cal.displayName, maxLines = 1, softWrap = false) })
                    }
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
