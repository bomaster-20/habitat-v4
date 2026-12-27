package com.habitat.companion.v4.feature.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphIconButton
import com.habitat.companion.v4.core.design.motion.HabitatActionId
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.calendar.CalendarAgendaFormatter
import com.habitat.companion.v4.core.domain.calendar.CalendarEventInstance
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/** Live wavy Happening Now card for the active timed event. */
@Composable
internal fun CalendarHappeningNowCard(
    event: CalendarEventInstance,
    nowEpochMs: Long,
    zoneId: ZoneId,
    onEdit: (CalendarEventInstance) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val tokens = LocalHabitatDesignTokens.current
    val progress = event.progressAt(nowEpochMs)
    val accent = if (event.colorArgb != 0) Color(event.colorArgb) else cs.primary
    Surface(
        modifier = modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).clickable { onEdit(event) },
        shape = MaterialTheme.shapes.large,
        color = cs.primaryContainer.copy(alpha = 0.85f),
        border = BorderStroke(tokens.hairlineWidth, accent.copy(alpha = 0.6f)),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("HAPPENING NOW", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = cs.onPrimaryContainer)
                Text(CalendarAgendaFormatter.formatTimeRange(event, zoneId), style = MaterialTheme.typography.labelMedium.tabular(), color = cs.onPrimaryContainer)
            }
            Text(event.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = cs.onPrimaryContainer, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (event.location.isNotBlank()) {
                Text(event.location, style = MaterialTheme.typography.bodySmall, color = cs.onPrimaryContainer.copy(alpha = 0.82f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                color = accent,
                trackColor = cs.onPrimaryContainer.copy(alpha = 0.16f),
            )
        }
    }
}

/** Single calendar event row with quick +15m nudge & edit morph buttons (zero bare widgets). */
@Composable
internal fun CalendarEventRow(
    event: CalendarEventInstance,
    zoneId: ZoneId,
    canWrite: Boolean,
    onEdit: (CalendarEventInstance) -> Unit,
    onNudgeLater: (CalendarEventInstance) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val tokens = LocalHabitatDesignTokens.current
    val accent = if (event.colorArgb != 0) Color(event.colorArgb) else cs.primary
    Surface(
        modifier = modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable { onEdit(event) },
        shape = MaterialTheme.shapes.medium,
        color = cs.surfaceContainerHigh.copy(alpha = 0.9f),
        border = BorderStroke(tokens.hairlineWidth, cs.outlineVariant.copy(alpha = 0.55f)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(modifier = Modifier.width(4.dp).height(38.dp).clip(CircleShape).background(accent))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(event.title, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = cs.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val meta = buildString {
                    append(CalendarAgendaFormatter.formatTimeRange(event, zoneId))
                    if (event.calendarName.isNotBlank()) append(" · ${event.calendarName}")
                    if (event.linkedEntityType != null) append(" · Linked")
                    if (event.hasRecurrenceRule) append(" · Repeats")
                }
                Text(meta, style = MaterialTheme.typography.bodySmall.tabular(), color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (canWrite && event.isWritable && !event.isAllDay) {
                HabitatMorphIconButton(
                    actionId = HabitatActionId.SCHEDULE_TASK,
                    onClick = { onNudgeLater(event) },
                    contentDescription = "Push 15 minutes later",
                    tint = cs.primary,
                    iconSize = 18.dp,
                )
            }
            if (canWrite && event.isWritable) {
                HabitatMorphIconButton(
                    actionId = HabitatActionId.EDIT_ITEM,
                    onClick = { onEdit(event) },
                    contentDescription = "Edit event",
                    iconSize = 18.dp,
                )
            }
        }
    }
}

/** 7-column Month Grid with colored event dots and accessible 48dp day tap targets. */
@Composable
internal fun CalendarMonthGrid(
    selectedDate: LocalDate,
    today: LocalDate,
    events: List<CalendarEventInstance>,
    zoneId: ZoneId,
    onSelectDate: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val firstDay = selectedDate.withDayOfMonth(1)
    val startOffset = (firstDay.dayOfWeek.value % 7) // Sun = 0
    val daysInMonth = selectedDate.lengthOfMonth()
    val dotMap = remember(events, zoneId) {
        events.groupBy {
            if (it.isAllDay) Instant.ofEpochMilli(it.startEpochMs).atZone(ZoneOffset.UTC).toLocalDate()
            else Instant.ofEpochMilli(it.startEpochMs).atZone(zoneId).toLocalDate()
        }
    }
    val headers = listOf("S", "M", "T", "W", "T", "F", "S")
    val totalCells = ((startOffset + daysInMonth + 6) / 7) * 7
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth()) {
            headers.forEach { h ->
                Text(h, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
        for (row in 0 until totalCells / 7) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                for (col in 0 until 7) {
                    val idx = row * 7 + col
                    val dayNum = idx - startOffset + 1
                    if (dayNum in 1..daysInMonth) {
                        val date = firstDay.withDayOfMonth(dayNum)
                        val isSelected = date == selectedDate
                        val isToday = date == today
                        val dayEvents = dotMap[date].orEmpty()
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectDate(date) },
                            shape = RoundedCornerShape(12.dp),
                            color = when {
                                isSelected -> cs.primaryContainer
                                isToday -> cs.secondaryContainer.copy(alpha = 0.55f)
                                else -> Color.Transparent
                            },
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Text(
                                    dayNum.toString(),
                                    style = MaterialTheme.typography.labelMedium.tabular().copy(fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal),
                                    color = if (isSelected) cs.onPrimaryContainer else cs.onSurface,
                                )
                                Spacer(Modifier.height(2.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    dayEvents.take(3).forEach { ev ->
                                        Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(if (ev.colorArgb != 0) Color(ev.colorArgb) else cs.primary))
                                    }
                                }
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f).height(48.dp))
                    }
                }
            }
        }
    }
}

/** Compact 7-day week selector strip. */
@Composable
internal fun CalendarWeekStrip(
    selectedDate: LocalDate,
    today: LocalDate,
    onSelectDate: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val fmt = remember { DateTimeFormatter.ofPattern("EEE") }
    val start = selectedDate.minusDays((selectedDate.dayOfWeek.value % 7).toLong())
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        (0..6).forEach { offset ->
            val date = start.plusDays(offset.toLong())
            val selected = date == selectedDate
            val isToday = date == today
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .height(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectDate(date) },
                shape = RoundedCornerShape(14.dp),
                color = if (selected) cs.primaryContainer else if (isToday) cs.surfaceContainerHighest else cs.surfaceContainerHigh,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text(date.format(fmt), style = MaterialTheme.typography.labelSmall, color = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant, maxLines = 1)
                    Text(date.dayOfMonth.toString(), style = MaterialTheme.typography.labelLarge.tabular().copy(fontWeight = FontWeight.Bold), color = if (selected) cs.onPrimaryContainer else cs.onSurface)
                }
            }
        }
    }
}
