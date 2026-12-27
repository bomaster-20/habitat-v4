package com.habitat.companion.v4.feature.calendar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphChipRow
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphIconButton
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphSheetHandle
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphSwitch
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphTextButton
import com.habitat.companion.v4.core.design.expressive.HabitatLiquidButton
import com.habitat.companion.v4.core.design.motion.HabitatActionId
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.domain.calendar.CalendarAccountInfo
import com.habitat.companion.v4.core.domain.calendar.CalendarAgendaFormatter
import com.habitat.companion.v4.core.domain.calendar.CalendarEventDraft
import com.habitat.companion.v4.core.domain.calendar.CalendarEventInstance
import com.habitat.companion.v4.core.domain.calendar.CalendarReminderOption
import com.habitat.companion.v4.core.domain.tags.HabitatTagPresets
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Full R/W Create/Edit/Delete Calendar Event sheet (supports pre-filled Task scheduling + recurring prompt). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarEventSheet(
    writableCalendars: List<CalendarAccountInfo>,
    defaultCalendarId: Long?,
    initialDate: LocalDate,
    editingEvent: CalendarEventInstance? = null,
    prefillTitle: String = "",
    prefillEntityType: String? = null,
    prefillEntityId: String? = null,
    onSave: (CalendarEventDraft) -> Unit,
    onDelete: ((CalendarEventInstance) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val zoneId = remember { ZoneId.systemDefault() }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val initialCalId = remember(writableCalendars, editingEvent, defaultCalendarId) {
        editingEvent?.calendarId ?: defaultCalendarId ?: writableCalendars.firstOrNull()?.id ?: 0L
    }
    var calendarId by remember { mutableLongStateOf(initialCalId) }
    var title by remember { mutableStateOf(editingEvent?.title ?: prefillTitle) }
    var location by remember { mutableStateOf(editingEvent?.location.orEmpty()) }
    var notes by remember { mutableStateOf(editingEvent?.description.orEmpty()) }
    var isAllDay by remember { mutableStateOf(editingEvent?.isAllDay ?: false) }
    var reminder by remember { mutableStateOf(CalendarReminderOption.TEN_MIN) }
    var date by remember {
        mutableStateOf(
            if (editingEvent != null) Instant.ofEpochMilli(editingEvent.startEpochMs).atZone(zoneId).toLocalDate()
            else initialDate,
        )
    }
    var startHour by remember {
        mutableIntStateOf(
            if (editingEvent != null && !editingEvent.isAllDay) Instant.ofEpochMilli(editingEvent.startEpochMs).atZone(zoneId).hour
            else (LocalTime.now().hour + 1).coerceAtMost(22),
        )
    }
    var durationMinutes by remember {
        mutableIntStateOf(editingEvent?.durationMinutes?.coerceIn(15, 240) ?: 30)
    }
    var selectedTagId by remember { mutableStateOf<String?>(null) }
    var recurringPromptOpen by remember { mutableStateOf(false) }

    fun buildDraft(updateWholeSeries: Boolean): CalendarEventDraft {
        val (startMs, endMs) = if (isAllDay) {
            CalendarAgendaFormatter.normalizeAllDayRange(date, 1)
        } else {
            val s = date.atTime(startHour.coerceIn(0, 23), 0).atZone(zoneId).toInstant().toEpochMilli()
            CalendarAgendaFormatter.safeTimedRange(s, s + durationMinutes * 60_000L)
        }
        return CalendarEventDraft(
            existingEventId = editingEvent?.eventId,
            calendarId = calendarId,
            title = title.trim().ifBlank { "Habitat Event" },
            description = notes.trim(),
            location = location.trim(),
            startEpochMs = startMs,
            endEpochMs = endMs,
            isAllDay = isAllDay,
            reminderMinutes = reminder.minutesBefore,
            updateWholeSeries = updateWholeSeries,
            linkedEntityType = editingEvent?.linkedEntityType ?: prefillEntityType,
            linkedEntityId = editingEvent?.linkedEntityId ?: prefillEntityId,
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { HabitatMorphSheetHandle() },
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(if (editingEvent == null) "New Event" else "Edit Event", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                HabitatMorphIconButton(actionId = HabitatActionId.CLOSE_SHEET, onClick = onDismiss)
            }

            if (writableCalendars.isEmpty()) {
                Text(
                    "No writable device calendar found. Grant Write Calendar or add a calendar account.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            } else {
                val chosen = writableCalendars.firstOrNull { it.id == calendarId } ?: writableCalendars.first()
                HabitatMorphChipRow(
                    items = writableCalendars,
                    selectedItem = chosen,
                    labelOf = { it.displayName },
                    onSelect = { calendarId = it.id },
                )
            }

            OutlinedTextField(
                value = title, onValueChange = { title = it },
                label = { Text("Title") }, singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("cal_event_title_input"),
            )
            OutlinedTextField(
                value = location, onValueChange = { location = it },
                label = { Text("Location (optional)") }, singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = notes, onValueChange = { notes = it },
                label = { Text("Notes (optional)") }, maxLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("All-day event (UTC midnight)", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                HabitatMorphSwitch(checked = isAllDay, onCheckedChange = { isAllDay = it })
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                HabitatMorphTextButton(actionId = HabitatActionId.BACK_NAV, onClick = { date = date.minusDays(1) }) { Text("-1d") }
                Text(date.format(DateTimeFormatter.ofPattern("EEE, MMM d")), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                HabitatMorphTextButton(actionId = HabitatActionId.JUMP_TODAY, onClick = { date = date.plusDays(1) }) { Text("+1d") }
            }

            if (!isAllDay) {
                HabitatMorphChipRow(
                    items = listOf(8, 10, 12, 14, 16, 18, 20),
                    selectedItem = startHour,
                    labelOf = { String.format("%02d:00", it) },
                    onSelect = { startHour = it },
                )
                HabitatMorphChipRow(
                    items = listOf(15, 30, 45, 60, 90),
                    selectedItem = durationMinutes,
                    labelOf = { "${it}m" },
                    onSelect = { durationMinutes = it },
                )
            }

            Text("Quick Tag Preset", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val tokens = LocalHabitatDesignTokens.current
                val cs = MaterialTheme.colorScheme
                HabitatTagPresets.all.take(12).forEach { preset ->
                    val picked = selectedTagId == preset.id
                    Surface(
                        shape = CircleShape,
                        color = if (picked) cs.primaryContainer else cs.surfaceContainerHigh,
                        border = BorderStroke(tokens.hairlineWidth, if (picked) cs.primary else cs.outlineVariant),
                        modifier = Modifier.clip(CircleShape).clickable {
                            selectedTagId = preset.id
                            if (title.isBlank()) title = preset.label
                            durationMinutes = preset.defaultMinutes.coerceIn(15, 120)
                        },
                    ) {
                        Text("#${preset.label}", style = MaterialTheme.typography.labelSmall, color = if (picked) cs.onPrimaryContainer else cs.onSurface, maxLines = 1, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                    }
                }
            }

            Text("Reminder", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            HabitatMorphChipRow(
                items = CalendarReminderOption.entries,
                selectedItem = reminder,
                labelOf = { it.label },
                onSelect = { reminder = it },
            )

            Spacer(Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (editingEvent != null && onDelete != null) {
                    HabitatLiquidButton(
                        onClick = { onDelete(editingEvent) },
                        outlined = true,
                        contentColor = MaterialTheme.colorScheme.error,
                    ) { Text("Delete", maxLines = 1, softWrap = false) }
                }
                HabitatLiquidButton(
                    enabled = calendarId > 0L && title.isNotBlank(),
                    onClick = {
                        if (editingEvent?.hasRecurrenceRule == true) recurringPromptOpen = true
                        else onSave(buildDraft(updateWholeSeries = false))
                    },
                    modifier = Modifier.weight(1f).testTag("cal_event_save_btn"),
                ) { Text(if (editingEvent == null) "Save Event" else "Update Event", maxLines = 1, softWrap = false) }
            }
        }
    }

    if (recurringPromptOpen) {
        AlertDialog(
            onDismissRequest = { recurringPromptOpen = false },
            title = { Text("Recurring Event") },
            text = { Text("Update the entire recurring series or save this edit as a standalone copy?") },
            confirmButton = {
                HabitatMorphTextButton(actionId = HabitatActionId.EDIT_ITEM, onClick = {
                    recurringPromptOpen = false
                    onSave(buildDraft(updateWholeSeries = true))
                }) { Text("Update Series") }
            },
            dismissButton = {
                HabitatMorphTextButton(actionId = HabitatActionId.ADD_EVENT, onClick = {
                    recurringPromptOpen = false
                    onSave(buildDraft(updateWholeSeries = false))
                }) { Text("Standalone Copy") }
            },
        )
    }
}
