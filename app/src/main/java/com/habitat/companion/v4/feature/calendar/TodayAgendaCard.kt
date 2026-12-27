package com.habitat.companion.v4.feature.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphIcon
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphTextButton
import com.habitat.companion.v4.core.design.motion.HabitatActionId
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.calendar.CalendarAgendaFormatter
import com.habitat.companion.v4.core.domain.calendar.CalendarEventInstance
import java.time.ZoneId

/** Compact Home / Tasks slot rendering Today's Events without cross-feature imports. */
@Composable
fun TodayAgendaCard(
    events: List<CalendarEventInstance>,
    hasReadPermission: Boolean,
    onOpenCalendar: () -> Unit,
    modifier: Modifier = Modifier,
    collapsible: Boolean = false,
) {
    val cs = MaterialTheme.colorScheme
    val tokens = LocalHabitatDesignTokens.current
    val zoneId = remember { ZoneId.systemDefault() }
    var expanded by remember { mutableStateOf(!collapsible) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable { if (collapsible) expanded = !expanded else onOpenCalendar() }
            .testTag("today_agenda_card"),
        shape = MaterialTheme.shapes.large,
        color = cs.surfaceContainerHigh.copy(alpha = 0.88f),
        border = BorderStroke(tokens.hairlineWidth, cs.outlineVariant.copy(alpha = 0.55f)),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HabitatMorphIcon(actionId = HabitatActionId.CALENDAR_VIEW, tint = cs.primary, size = 18.dp, contentDescription = null)
                    Text(
                        "Today's Events (${events.size})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface,
                    )
                }
                HabitatMorphTextButton(actionId = HabitatActionId.CALENDAR_VIEW, onClick = onOpenCalendar) {
                    Text(if (hasReadPermission) "Open" else "Enable")
                }
            }
            if (expanded) {
                if (!hasReadPermission) {
                    Text("Grant Calendar access to see today's classes, exams, and blocks.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                } else if (events.isEmpty()) {
                    Text("No events scheduled for today.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                } else {
                    events.take(3).forEach { ev ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(ev.title, style = MaterialTheme.typography.bodyMedium, color = cs.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Text(
                                CalendarAgendaFormatter.formatTimeRange(ev, zoneId),
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = cs.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}
