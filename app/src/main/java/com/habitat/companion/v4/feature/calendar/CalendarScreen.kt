package com.habitat.companion.v4.feature.calendar

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habitat.companion.v4.core.design.components.HabitatResultBanner
import com.habitat.companion.v4.core.design.components.LocalHabitatUndo
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphButton
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphChip
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphChipRow
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphFab
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphIconButton
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphTextButton
import com.habitat.companion.v4.core.design.motion.HabitatActionId
import com.habitat.companion.v4.core.domain.calendar.CalendarOverlapPacker
import com.habitat.companion.v4.core.domain.calendar.CalendarViewMode
import com.habitat.companion.v4.core.domain.vibes.PlayfulVibesCatalog
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/**
 * Full R/W Calendar tab (Slice 4.5):
 * - ZERO big page header (starts cleanly under transparent floating chrome!)
 * - ALL Calendar settings moved strictly to Settings -> Integrations -> Calendar
 * - Single compact control row: Agenda | Day | Week | Month + Calendars (X/Y) ▾ pill
 * - Swipe Left/Right period shift + Pull-to-refresh + Smart empty state
 * - 100% HabitatMorph* widgets (ZERO bare Icon/IconButton/Button/TextButton/FilterChip!)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    viewModel: CalendarViewModel,
    onToggleReadCalendar: (Long) -> Unit = {},
    onSelectAllCalendars: () -> Unit = {},
    onSelectNoCalendars: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val undoHost = LocalHabitatUndo.current
    val cs = MaterialTheme.colorScheme
    val zoneId = remember { ZoneId.systemDefault() }
    var pickerOpen by remember { mutableStateOf(false) }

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
    val activeCalCount = if (state.settings.selectedReadCalendarIds.isEmpty()) state.calendars.size else state.settings.selectedReadCalendarIds.size

    Box(modifier = modifier.fillMaxSize().statusBarsPadding()) {
        Column(modifier = Modifier.fillMaxSize().padding(top = 50.dp, start = 16.dp, end = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                HabitatMorphChipRow(
                    items = CalendarViewMode.entries,
                    selectedItem = state.viewMode,
                    labelOf = { it.label },
                    onSelect = { viewModel.onIntent(CalendarIntent.SetViewMode(it)) },
                    actionId = HabitatActionId.CALENDAR_VIEW,
                    tagOf = { "cal_mode_${it.name.lowercase()}" },
                    modifier = Modifier.weight(1f),
                )
                HabitatMorphIconButton(
                    actionId = HabitatActionId.JUMP_TODAY,
                    onClick = { viewModel.onIntent(CalendarIntent.JumpToToday) },
                    contentDescription = "Jump to today",
                    modifier = Modifier.testTag("cal_jump_today"),
                )
            }

            if (state.calendars.isNotEmpty() && state.hasReadPermission) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = state.selectedDate.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = cs.onBackground,
                    )
                    HabitatMorphChip(
                        label = "Calendars ($activeCalCount/${state.calendars.size}) ▾",
                        selected = state.settings.selectedReadCalendarIds.isNotEmpty(),
                        onClick = { pickerOpen = true },
                        modifier = Modifier.testTag("cal_picker_pill"),
                    )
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
                            "Grant Calendar access to view exams, labs, lectures, and schedule Habitat tasks onto your device calendars. Everything stays on your phone.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant,
                        )
                        HabitatMorphButton(
                            actionId = HabitatActionId.CALENDAR_VIEW,
                            onClick = { permissionLauncher.launch(arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)) },
                            modifier = Modifier.testTag("cal_grant_permission_btn"),
                        ) { Text("Grant Access", maxLines = 1, softWrap = false) }
                    }
                }
            } else {
                val periodSwipeModifier = Modifier.pointerInput(state.viewMode, state.selectedDate) {
                    var totalDx = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { totalDx = 0f },
                        onHorizontalDrag = { _, dragAmount -> totalDx += dragAmount },
                        onDragEnd = {
                            if (totalDx < -90f) viewModel.onIntent(CalendarIntent.ShiftPeriod(1))
                            else if (totalDx > 90f) viewModel.onIntent(CalendarIntent.ShiftPeriod(-1))
                        },
                    )
                }

                if (state.viewMode == CalendarViewMode.WEEK || state.viewMode == CalendarViewMode.DAY) {
                    Box(modifier = periodSwipeModifier) {
                        CalendarWeekStrip(selectedDate = state.selectedDate, today = state.today, onSelectDate = { viewModel.onIntent(CalendarIntent.SelectDate(it)) })
                    }
                }
                if (state.viewMode == CalendarViewMode.MONTH) {
                    Box(modifier = periodSwipeModifier) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                HabitatMorphTextButton(actionId = HabitatActionId.BACK_NAV, onClick = { viewModel.onIntent(CalendarIntent.ShiftPeriod(-1)) }) { Text("Prev", maxLines = 1, softWrap = false) }
                                HabitatMorphTextButton(actionId = HabitatActionId.JUMP_TODAY, onClick = { viewModel.onIntent(CalendarIntent.ShiftPeriod(1)) }) { Text("Next", maxLines = 1, softWrap = false) }
                            }
                            CalendarMonthGrid(state.selectedDate, state.today, state.events, zoneId, onSelectDate = { viewModel.onIntent(CalendarIntent.SelectDate(it)) })
                        }
                    }
                }

                PullToRefreshBox(
                    isRefreshing = state.isLoading,
                    onRefresh = { viewModel.onIntent(CalendarIntent.Refresh) },
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 110.dp),
                    ) {
                        if (state.viewMode == CalendarViewMode.AGENDA) {
                            state.agendaSections.forEach { section ->
                                item(key = "hdr_${section.key}", contentType = "header") {
                                    Text(section.title.uppercase(), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = cs.primary, modifier = Modifier.padding(top = 6.dp))
                                }
                                items(section.events, key = { it.instanceKey }, contentType = { "event" }) { ev ->
                                    if (section.key == "now") CalendarHappeningNowCard(ev, state.nowEpochMs, zoneId, onEdit = { viewModel.onIntent(CalendarIntent.OpenEdit(it)) })
                                    else CalendarEventRow(ev, zoneId, state.hasWritePermission, onEdit = { viewModel.onIntent(CalendarIntent.OpenEdit(it)) }, onNudgeLater = { viewModel.onIntent(CalendarIntent.RescheduleByMinutes(it, 15)) })
                                }
                            }
                            if (state.agendaSections.isEmpty() && !state.isLoading) {
                                item(key = "empty_agenda", contentType = "empty") {
                                    Column(modifier = Modifier.padding(vertical = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text(PlayfulVibesCatalog.emptyBoardQuip(state.selectedDate.dayOfYear, state.settings.themeConfig.playfulVibesEnabled), style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            if (state.hasWritePermission) {
                                                HabitatMorphButton(actionId = HabitatActionId.ADD_EVENT, onClick = { viewModel.onIntent(CalendarIntent.OpenCreate()) }) { Text("+ Event", maxLines = 1, softWrap = false) }
                                            }
                                            HabitatMorphButton(actionId = HabitatActionId.FILTER_CHIP, outlined = true, onClick = { pickerOpen = true }) { Text("Check Filters", maxLines = 1, softWrap = false) }
                                        }
                                    }
                                }
                            }
                        } else {
                            item(key = "day_label", contentType = "header") {
                                val overlapCount = remember(dayEvents) { CalendarOverlapPacker.pack(dayEvents).values.count { it.totalColumns > 1 } }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(state.selectedDate.format(DateTimeFormatter.ofPattern("EEEE, MMM d")), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = cs.primary)
                                    if (overlapCount > 0) Text("$overlapCount overlapping", style = MaterialTheme.typography.labelSmall, color = cs.tertiary)
                                }
                            }
                            items(dayEvents, key = { it.instanceKey }, contentType = { "event" }) { ev ->
                                CalendarEventRow(ev, zoneId, state.hasWritePermission, onEdit = { viewModel.onIntent(CalendarIntent.OpenEdit(it)) }, onNudgeLater = { viewModel.onIntent(CalendarIntent.RescheduleByMinutes(it, 15)) })
                            }
                            if (dayEvents.isEmpty()) {
                                item(key = "empty_day", contentType = "empty") {
                                    Text(PlayfulVibesCatalog.emptyBoardQuip(state.selectedDate.dayOfMonth, state.settings.themeConfig.playfulVibesEnabled), style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, modifier = Modifier.padding(vertical = 16.dp))
                                }
                            }
                        }
                        item(key = "cal_bottom_spacer", contentType = "spacer") { Spacer(Modifier.height(16.dp)) }
                    }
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

    if (pickerOpen) {
        CalendarPickerSheet(
            calendars = state.calendars,
            events = state.events,
            selectedCalendarIds = state.settings.selectedReadCalendarIds,
            onToggleCalendar = onToggleReadCalendar,
            onSelectAll = onSelectAllCalendars,
            onSelectNone = onSelectNoCalendars,
            onDismiss = { pickerOpen = false },
        )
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
