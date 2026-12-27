package com.habitat.companion.v4.feature.calendar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphChip
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphChipRow
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphIconButton
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphSheetHandle
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphSwitch
import com.habitat.companion.v4.core.design.motion.HabitatActionId
import com.habitat.companion.v4.core.domain.calendar.CalendarAccountInfo
import com.habitat.companion.v4.core.domain.model.AppSettings

/** Dedicated Calendar Settings modal using HabitatMorph* controls exclusively. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsCalendarScreen(
    settings: AppSettings,
    calendars: List<CalendarAccountInfo>,
    onToggleCalendarEnabled: (Boolean) -> Unit,
    onToggleReadCalendar: (Long) -> Unit,
    onSelectWriteCalendar: (Long) -> Unit,
    onSetHorizonDays: (Int) -> Unit,
    onToggleAllDay: (Boolean) -> Unit,
    onToggleShowOnHome: (Boolean) -> Unit,
    onToggleAutoLogFocus: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        dragHandle = { HabitatMorphSheetHandle() },
        containerColor = cs.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Calendar Settings", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                HabitatMorphIconButton(actionId = HabitatActionId.CLOSE_SHEET, onClick = onDismiss)
            }

            ToggleRow("Enable Calendar Sync", settings.calendarEnabled, onToggleCalendarEnabled)
            ToggleRow("Show All-Day Events", settings.showAllDayEvents, onToggleAllDay)
            ToggleRow("Show Today's Events on Home", settings.showCalendarOnHome, onToggleShowOnHome)
            ToggleRow("Auto-Log Focus Sessions", settings.autoLogFocusSessionsToCalendar, onToggleAutoLogFocus)

            Text("Agenda Horizon", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
            HabitatMorphChipRow(
                items = AppSettings.SUPPORTED_CALENDAR_HORIZONS,
                selectedItem = settings.calendarHorizonDays,
                labelOf = { "${it}d" },
                onSelect = onSetHorizonDays,
            )

            if (calendars.isNotEmpty()) {
                Text("Read Calendars", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                calendars.forEach { cal ->
                    val selected = cal.id in settings.selectedReadCalendarIds || settings.selectedReadCalendarIds.isEmpty()
                    HabitatMorphChip(
                        label = "${cal.displayName} ${if (cal.isWritable) "(R/W)" else "(RO)"}",
                        selected = selected,
                        onClick = { onToggleReadCalendar(cal.id) },
                    )
                }

                val writable = calendars.filter { it.isWritable }
                if (writable.isNotEmpty()) {
                    Text("Default Write Calendar", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                    val chosen = writable.firstOrNull { it.id == settings.defaultWriteCalendarId } ?: writable.first()
                    HabitatMorphChipRow(
                        items = writable,
                        selectedItem = chosen,
                        labelOf = { it.displayName },
                        onSelect = { onSelectWriteCalendar(it.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        HabitatMorphSwitch(checked = checked, onCheckedChange = onChange)
    }
}
