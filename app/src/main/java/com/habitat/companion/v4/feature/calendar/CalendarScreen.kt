package com.habitat.companion.v4.feature.calendar

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habitat.companion.v4.core.design.components.HabitatInlineStatusCluster
import com.habitat.companion.v4.core.design.components.HabitatResultBanner
import com.habitat.companion.v4.core.design.components.LocalHabitatUndo
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphButton
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphChip
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphChipRow
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphDragMenu
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphFab
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphIconButton
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphTextButton
import com.habitat.companion.v4.core.design.components.morph.MorphMenuItem
import com.habitat.companion.v4.core.design.motion.HabitatActionId
import com.habitat.companion.v4.core.domain.calendar.CalendarViewMode
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/**
 * Full R/W Calendar tab (Phase 1 Morph Migration: ZERO bare Icon/IconButton/Button/TextButton/FilterChip).
 */
@Composable
fun CalendarScreen(
    viewModel: CalendarViewModel,
    onOpenCalendarSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val undoHost = LocalHabitatUndo.current
    val cs = MaterialTheme.colorScheme
    val zoneId = remember { ZoneId.systemDefault() }
    var menuOpen by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { viewModel.onIntent(CalendarIntent.PermissionsChanged) }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is CalendarEffect.Undo -> undoHost?.show(effect.action)
                is CalendarEffect.Toast -> undoHost?.showMessage(effect.message)
            }
        }
    }

    val dayEvents = remember(state.events, state.selectedDate, state.settings.showAllDayEvents) {
        state.events
            .filter { state.settings.showAllDayEvents || !it.isAllDay }
            .filter {
                val d = if (it.isAllDay) Instant.ofEpochMilli(it.startEpochMs).atZone(ZoneOffset.UTC).toLocalDate()
                else Instant.ofEpochMilli(it.startEpochMs).atZone(zoneId).toLocalDate()
                d == state.selectedDate
            }
            .sortedBy { it.startEpochMs }
    }

    Box(modifier = modifier.fillMaxSize().statusBarsPadding()) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = state.selectedDate.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = cs.onBackground,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HabitatMorphIconButton(actionId = HabitatActionId.JUMP_TODAY, onClick = { viewModel.onIntent(CalendarIntent.JumpToToday) }, contentDescription = "Jump to today")
                    Box {
                        HabitatMorphIconButton(actionId = HabitatActionId.SORT_MENU, onClick = { menuOpen = true }, contentDescription = "Calendar options")
                        HabitatMorphDragMenu(
                            expanded = menuOpen,
                            items = listOf(
                                MorphMenuItem("today", "Jump to Today", HabitatActionId.JUMP_TODAY),
                                MorphMenuItem("allday", if (state.settings.showAllDayEvents) "Hide All-Day" else "Show All-Day", HabitatActionId.FILTER_CHIP, state.settings.showAllDayEvents),
                                MorphMenuItem("refresh", "Refresh Calendars", HabitatActionId.SYNC_REFRESH),
                                MorphMenuItem("settings", "Calendar Settings", HabitatActionId.SETTINGS_OPEN),
                            ),
                            onSelect = { id ->
                                when (id) {
                                    "today" -> viewModel.onIntent(CalendarIntent.JumpToToday)
                                    "allday" -> viewModel.onIntent(CalendarIntent.ToggleAllDay(!state.settings.showAllDayEvents))
                                    "refresh" -> viewModel.onIntent(CalendarIntent.Refresh)
                                    "settings" -> onOpenCalendarSettings()
                                }
                            },
                            onDismiss = { menuOpen = false },
                        )
                    }
                }
            }

            HabitatInlineStatusCluster(showBankPill = true)

            HabitatMorphChipRow(
                items = CalendarViewMode.entries,
                selectedItem = state.viewMode,
                labelOf = { it.label },
                onSelect = { viewModel.onIntent(CalendarIntent.SetViewMode(it)) },
                actionId = HabitatActionId.CALENDAR_VIEW,
                tagOf = { "cal_mode_${it.name.lowercase()}" },
            )

            if (state.calendars.isNotEmpty() && state.hasReadPermission) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HabitatMorphChip(
                        label = "All",
                        selected = state.activeFilterCalendarId == null,
                        onClick = { viewModel.onIntent(CalendarIntent.FilterCalendar(null)) },
                    )
                    state.calendars.take(4).forEach { cal ->
                        HabitatMorphChip(
                            label = cal.displayName.take(12),
                            selected = state.activeFilterCalendarId == cal.id,
                            dotColor = if (cal.colorArgb != 0) Color(cal.colorArgb) else cs.primary,
                            onClick = { viewModel.onIntent(CalendarIntent.FilterCalendar(cal.id)) },
                        )
                    }
                }
            }

            state.lastError?.let { err ->
                HabitatResultBanner(result = err, actionLabel = "Retry", onAction = { viewModel.onIntent(CalendarIntent.Refresh) })
            }

            if (state.isLoading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

            if (!state.hasReadPermission) {
                Surface(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = cs.surfaceContainerHigh) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Calendar Access Needed", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                        Text(
                            "Grant Read & Write Calendar permission to view exams, labs, lectures, and schedule Habitat tasks directly onto your real device calendars. Zero cloud sync leaves your phone.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant,
                        )
                        HabitatMorphButton(
                            actionId = HabitatActionId.CALENDAR_VIEW,
                            onClick = {
                                permissionLauncher.launch(arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR))
                            },
                            modifier = Modifier.testTag("cal_grant_permission_btn"),
                        ) { Text("Grant Calendar Access") }
                    }
                }
            } else {
                if (state.viewMode == CalendarViewMode.WEEK || state.viewMode == CalendarViewMode.DAY) {
                    CalendarWeekStrip(selectedDate = state.selectedDate, today = state.today, onSelectDate = { viewModel.onIntent(CalendarIntent.SelectDate(it)) })
                }
                if (state.viewMode == CalendarViewMode.MONTH) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        HabitatMorphTextButton(actionId = HabitatActionId.BACK_NAV, onClick = { viewModel.onIntent(CalendarIntent.ShiftPeriod(-1)) }) { Text("Prev") }
                        HabitatMorphTextButton(actionId = HabitatActionId.JUMP_TODAY, onClick = { viewModel.onIntent(CalendarIntent.ShiftPeriod(1)) }) { Text("Next") }
                    }
                    CalendarMonthGrid(
                        selectedDate = state.selectedDate,
                        today = state.today,
                        events = state.events,
                        zoneId = zoneId,
                        onSelectDate = { viewModel.onIntent(CalendarIntent.SelectDate(it)) },
                    )
                }

                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 110.dp),
                ) {
                    if (state.viewMode == CalendarViewMode.AGENDA) {
                        state.agendaSections.forEach { section ->
                            item(key = "hdr_${section.key}") {
                                Text(section.title.uppercase(), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = cs.primary, modifier = Modifier.padding(top = 6.dp))
                            }
                            items(section.events, key = { it.instanceKey }) { ev ->
                                if (section.key == "now") {
                                    CalendarHappeningNowCard(ev, state.nowEpochMs, zoneId, onEdit = { viewModel.onIntent(CalendarIntent.OpenEdit(it)) })
                                } else {
                                    CalendarEventRow(
                                        event = ev, zoneId = zoneId, canWrite = state.hasWritePermission,
                                        onEdit = { viewModel.onIntent(CalendarIntent.OpenEdit(it)) },
                                        onNudgeLater = { viewModel.onIntent(CalendarIntent.RescheduleByMinutes(it, 15)) },
                                    )
                                }
                            }
                        }
                        if (state.agendaSections.isEmpty() && !state.isLoading) {
                            item(key = "empty_agenda") {
                                Text("Nothing coming up in this window.", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, modifier = Modifier.padding(vertical = 20.dp))
                            }
                        }
                    } else {
                        item(key = "day_label") {
                            Text(
                                state.selectedDate.format(DateTimeFormatter.ofPattern("EEEE, MMM d")),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = cs.primary,
                            )
                        }
                        items(dayEvents, key = { it.instanceKey }) { ev ->
                            CalendarEventRow(
                                event = ev, zoneId = zoneId, canWrite = state.hasWritePermission,
                                onEdit = { viewModel.onIntent(CalendarIntent.OpenEdit(it)) },
                                onNudgeLater = { viewModel.onIntent(CalendarIntent.RescheduleByMinutes(it, 15)) },
                            )
                        }
                        if (dayEvents.isEmpty()) {
                            item(key = "empty_day") {
                                Text("No events on this day.", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, modifier = Modifier.padding(vertical = 16.dp))
                            }
                        }
                    }
                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }

        if (state.hasReadPermission && state.hasWritePermission) {
            HabitatMorphFab(
                actionId = HabitatActionId.ADD_EVENT,
                label = "Event",
                onClick = { viewModel.onIntent(CalendarIntent.OpenCreate()) },
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 18.dp, bottom = 96.dp).testTag("cal_add_event_fab"),
            )
        }
    }

    if (state.sheetOpen) {
        CalendarEventSheet(
            writableCalendars = state.writableCalendars,
            defaultCalendarId = state.settings.defaultWriteCalendarId,
            initialDate = state.selectedDate,
            editingEvent = state.editingEvent,
            prefillTitle = state.prefillTitle,
            prefillEntityType = state.prefillEntityType,
            prefillEntityId = state.prefillEntityId,
            onSave = { viewModel.onIntent(CalendarIntent.SaveDraft(it)) },
            onDelete = { viewModel.onIntent(CalendarIntent.DeleteEvent(it)) },
            onDismiss = { viewModel.onIntent(CalendarIntent.CloseSheet) },
        )
    }
}
