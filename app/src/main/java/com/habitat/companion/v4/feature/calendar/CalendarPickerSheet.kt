package com.habitat.companion.v4.feature.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphCheck
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphChip
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphIconButton
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphSheetHandle
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphTextButton
import com.habitat.companion.v4.core.design.motion.HabitatActionId
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.calendar.CalendarAccountInfo
import com.habitat.companion.v4.core.domain.calendar.CalendarEventInstance
import com.habitat.companion.v4.core.domain.calendar.CalendarPickerMode
import com.habitat.companion.v4.core.domain.calendar.CalendarPresenceFilter

/**
 * Adaptive Multi-Calendar Event-Presence Picker (100% HabitatMorph*):
 * - Instant search + All | With Events | Writable | None quick toggles
 * - Calendars WITH events (> 0) pinned crisp at TOP with bold color dot + live count pill
 * - Calendars WITH 0 events softly grayed + strikethrough pushed to BOTTOM (still toggleable!)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarPickerSheet(
    calendars: List<CalendarAccountInfo>,
    events: List<CalendarEventInstance>,
    selectedCalendarIds: Set<Long>,
    onToggleCalendar: (Long) -> Unit,
    onSelectAll: () -> Unit,
    onSelectNone: () -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val tokens = LocalHabitatDesignTokens.current
    var query by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf(CalendarPickerMode.ALL) }

    val entries = remember(calendars, events, query, mode) {
        CalendarPresenceFilter.buildSortedEntries(calendars, events, query, mode)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        dragHandle = { HabitatMorphSheetHandle() },
        containerColor = cs.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Calendars (${selectedCalendarIds.size}/${calendars.size})", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                HabitatMorphIconButton(actionId = HabitatActionId.CLOSE_SHEET, onClick = onDismiss, contentDescription = "Close calendars")
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search calendars or accounts...") },
                singleLine = true,
                shape = CircleShape,
                trailingIcon = if (query.isNotEmpty()) {
                    { HabitatMorphIconButton(actionId = HabitatActionId.CLOSE_SHEET, onClick = { query = "" }, contentDescription = "Clear search") }
                } else null,
                modifier = Modifier.fillMaxWidth().testTag("cal_picker_search"),
            )

            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CalendarPickerMode.entries.forEach { m ->
                    HabitatMorphChip(
                        label = m.label,
                        selected = mode == m,
                        onClick = {
                            if (m == CalendarPickerMode.NONE) onSelectNone()
                            else if (m == CalendarPickerMode.ALL && mode == CalendarPickerMode.NONE) onSelectAll()
                            mode = m
                        },
                        modifier = Modifier.testTag("cal_picker_mode_${m.name.lowercase()}"),
                    )
                }
                HabitatMorphTextButton(actionId = HabitatActionId.FILTER_CHIP, onClick = onSelectAll) { Text("Select All", maxLines = 1, softWrap = false) }
            }

            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(entries, key = { it.calendar.id }, contentType = { if (it.hasEvents) "active_cal" else "empty_cal" }) { entry ->
                    val cal = entry.calendar
                    val checked = selectedCalendarIds.isEmpty() || cal.id in selectedCalendarIds
                    val isEmpty = !entry.hasEvents
                    val dotColor = if (cal.colorArgb != 0) Color(cal.colorArgb) else cs.primary
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isEmpty) cs.surfaceContainerLowest else cs.surfaceContainerHigh,
                        border = BorderStroke(tokens.hairlineWidth, cs.outlineVariant.copy(alpha = if (isEmpty) 0.35f else 0.7f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(if (isEmpty) 0.62f else 1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onToggleCalendar(cal.id) }
                            .testTag("cal_picker_item_${cal.id}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(dotColor))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = cal.displayName,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (isEmpty) FontWeight.Normal else FontWeight.SemiBold,
                                        textDecoration = if (isEmpty) TextDecoration.LineThrough else TextDecoration.None,
                                    ),
                                    color = if (isEmpty) cs.onSurfaceVariant else cs.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = buildString {
                                        append(cal.accountName.ifBlank { "Local" })
                                        if (!cal.isWritable) append(" · Read-only")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = if (isEmpty) cs.surfaceContainer else cs.primaryContainer,
                            ) {
                                Text(
                                    text = if (isEmpty) "0 events" else "${entry.eventCount}",
                                    style = MaterialTheme.typography.labelSmall.tabular().copy(fontWeight = FontWeight.Bold),
                                    color = if (isEmpty) cs.onSurfaceVariant else cs.onPrimaryContainer,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                            HabitatMorphCheck(checked = checked, onClick = { onToggleCalendar(cal.id) })
                        }
                    }
                }
            }
        }
    }
}
