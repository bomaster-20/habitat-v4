package com.habitat.companion.v4.feature.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.calendar.CalendarEventInstance
import com.habitat.companion.v4.core.domain.calendar.CalendarOverlapPacker
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Pure vertical-offset timeline geometry for Day/Week overlap packing tests. */
data class TimelineBlockLayout(
    val topOffsetDp: Float,
    val heightDp: Float,
    val columnIndex: Int,
    val totalColumns: Int,
)

object CalendarTimelineMath {
    const val HOUR_HEIGHT_DP = 56f

    fun layoutBlocks(
        events: List<CalendarEventInstance>,
        zoneId: ZoneId,
        hourHeightDp: Float = HOUR_HEIGHT_DP,
    ): Map<String, TimelineBlockLayout> {
        val timed = events.filterNot { it.isAllDay }
        if (timed.isEmpty()) return emptyMap()
        val slots = CalendarOverlapPacker.pack(timed)
        val minHour = timed.minOf { Instant.ofEpochMilli(it.startEpochMs).atZone(zoneId).hour }.coerceAtMost(8)
        return timed.associate { ev ->
            val startZ = Instant.ofEpochMilli(ev.startEpochMs).atZone(zoneId)
            val endZ = Instant.ofEpochMilli(ev.endEpochMs).atZone(zoneId)
            val startMin = (startZ.hour - minHour) * 60 + startZ.minute
            val durMin = maxOf(15L, ((endZ.toInstant().toEpochMilli() - startZ.toInstant().toEpochMilli()) / 60_000L))
            val slot = slots[ev.instanceKey] ?: CalendarOverlapPacker.Slot(0, 1)
            ev.instanceKey to TimelineBlockLayout(
                topOffsetDp = (startMin / 60f) * hourHeightDp,
                heightDp = maxOf(28f, (durMin / 60f) * hourHeightDp),
                columnIndex = slot.columnIndex,
                totalColumns = slot.totalColumns,
            )
        }
    }
}

/**
 * Staggered Day/Week vertical timeline with exact `topOffsetDp + heightDp` positioning
 * and side-by-side column packing (zero flattened Row bugs!).
 */
@Composable
internal fun CalendarOverlapTimeline(
    events: List<CalendarEventInstance>,
    zoneId: ZoneId,
    onEdit: (CalendarEventInstance) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val tokens = LocalHabitatDesignTokens.current
    val timeFmt = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val layouts = remember(events, zoneId) { CalendarTimelineMath.layoutBlocks(events, zoneId) }
    val timed = remember(events) { events.filterNot { it.isAllDay } }
    if (timed.isEmpty()) return

    val minHour = remember(timed, zoneId) { timed.minOf { Instant.ofEpochMilli(it.startEpochMs).atZone(zoneId).hour }.coerceAtMost(8) }
    val maxHour = remember(timed, zoneId) { timed.maxOf { Instant.ofEpochMilli(it.endEpochMs).atZone(zoneId).hour + 1 }.coerceAtLeast(minHour + 6).coerceAtMost(24) }
    val totalHeightDp = ((maxHour - minHour) * CalendarTimelineMath.HOUR_HEIGHT_DP).dp

    BoxWithConstraints(modifier = modifier.fillMaxWidth().height(totalHeightDp).testTag("cal_overlap_timeline")) {
        val gutterDp = 44.dp
        val trackWidthDp = maxWidth - gutterDp

        for (h in minHour until maxHour) {
            val yDp = ((h - minHour) * CalendarTimelineMath.HOUR_HEIGHT_DP).dp
            Box(modifier = Modifier.fillMaxWidth().offset(y = yDp)) {
                Text(
                    text = String.format("%02d:00", h),
                    style = MaterialTheme.typography.labelSmall.tabular().copy(fontSize = 10.sp),
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.width(gutterDp),
                )
                HorizontalDivider(
                    color = cs.outlineVariant.copy(alpha = 0.35f),
                    modifier = Modifier.padding(start = gutterDp, top = 7.dp),
                )
            }
        }

        timed.forEach { ev ->
            val block = layouts[ev.instanceKey] ?: return@forEach
            val colWidth = trackWidthDp / block.totalColumns.coerceAtLeast(1)
            val xDp = gutterDp + colWidth * block.columnIndex + 2.dp
            val wDp = (colWidth - 4.dp).coerceAtLeast(24.dp)
            val startText = Instant.ofEpochMilli(ev.startEpochMs).atZone(zoneId).format(timeFmt)

            Surface(
                modifier = Modifier
                    .offset(x = xDp, y = block.topOffsetDp.dp)
                    .width(wDp)
                    .height(block.heightDp.dp)
                    .clip(MaterialTheme.shapes.small)
                    .clickable { onEdit(ev) }
                    .testTag("cal_tl_ev_${ev.instanceKey}"),
                shape = MaterialTheme.shapes.small,
                color = cs.primaryContainer.copy(alpha = 0.92f),
                border = BorderStroke(tokens.hairlineWidth, cs.primary.copy(alpha = 0.55f)),
            ) {
                Column(modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)) {
                    Box(modifier = Modifier.fillMaxWidth().height(2.dp).background(cs.primary))
                    Text(
                        text = ev.title,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = cs.onPrimaryContainer,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (block.heightDp >= 44f) {
                        Text(
                            text = "$startText · ${ev.durationMinutes}m",
                            style = MaterialTheme.typography.labelSmall.tabular().copy(fontSize = 10.sp),
                            color = cs.onPrimaryContainer.copy(alpha = 0.8f),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
