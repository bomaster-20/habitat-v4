package com.habitat.companion.v4.feature.calendar

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphChipRow
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphIconButton
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphSheetHandle
import com.habitat.companion.v4.core.design.motion.HabitatActionId
import com.habitat.companion.v4.core.design.motion.rememberHabitatDrawCache
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.calendar.ActivityDaySummary
import com.habitat.companion.v4.core.domain.calendar.ActivityHeatmapAggregator
import com.habitat.companion.v4.core.domain.calendar.HeatmapMetric
import com.habitat.companion.v4.core.domain.calendar.HeatmapMode
import java.time.LocalDate

/**
 * Single zero-alloc Canvas GitHub-style Activity Heatmap modal opened from the status-bar Xm chip.
 * Zero per-cell Compose Boxes, zero allocations inside onDraw.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityHeatmapSheet(
    today: LocalDate,
    byDate: Map<LocalDate, ActivityDaySummary>,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var mode by remember { mutableStateOf(HeatmapMode.MONTH) }
    var metric by remember { mutableStateOf(HeatmapMetric.ALL) }
    var selectedCellIndex by remember { mutableIntStateOf(-1) }
    val drawCache = rememberHabitatDrawCache(maxParticles = 4) // pre-alloc scratch holder

    val snapshot = remember(today, mode, metric, byDate) {
        ActivityHeatmapAggregator.build(today, mode, byDate, metric)
    }
    val palette = remember(cs) {
        arrayOf(
            cs.surfaceContainerHighest.copy(alpha = 0.55f),
            cs.primary.copy(alpha = 0.25f),
            cs.primary.copy(alpha = 0.50f),
            cs.primary.copy(alpha = 0.76f),
            cs.primary,
        )
    }
    val selectedColor = cs.onSurface
    val cols = if (mode == HeatmapMode.MONTH) 7 else 26
    val rows = (snapshot.cells.size + cols - 1) / cols
    val levels = remember(snapshot, metric) { IntArray(snapshot.cells.size) { snapshot.cells[it].intensityLevel(metric) } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { HabitatMorphSheetHandle() },
        containerColor = cs.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .testTag("activity_heatmap_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Activity Heatmap", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                HabitatMorphIconButton(actionId = HabitatActionId.CLOSE_SHEET, onClick = onDismiss)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatPill("Current", "${snapshot.currentStreakDays}d", Modifier.weight(1f).clickable {
                    val vals = HeatmapMetric.entries
                    metric = vals[(vals.indexOf(metric) + 1) % vals.size]
                })
                StatPill("Best", "${snapshot.bestStreakDays}d", Modifier.weight(1f))
                StatPill("Focus", "${snapshot.totalFocusMinutes}m", Modifier.weight(1f))
            }

            HabitatMorphChipRow(
                items = HeatmapMode.entries,
                selectedItem = mode,
                labelOf = { it.label },
                onSelect = { mode = it; selectedCellIndex = -1 },
                actionId = HabitatActionId.HEATMAP_OPEN,
            )
            HabitatMorphChipRow(
                items = HeatmapMetric.entries,
                selectedItem = metric,
                labelOf = { it.label },
                onSelect = { metric = it },
                actionId = HabitatActionId.FILTER_CHIP,
            )

            val hScroll = rememberScrollState()
            LaunchedEffect(mode, hScroll.maxValue) {
                if (mode != HeatmapMode.MONTH && hScroll.maxValue > 0) hScroll.animateScrollTo(hScroll.maxValue)
            }
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (mode != HeatmapMode.MONTH) {
                    Column(modifier = Modifier.height(170.dp), verticalArrangement = Arrangement.SpaceBetween) {
                        Text("M", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        Text("W", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        Text("F", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    }
                }
                Row(modifier = if (mode == HeatmapMode.MONTH) Modifier.weight(1f) else Modifier.weight(1f).horizontalScroll(hScroll)) {
                    Canvas(
                        modifier = (if (mode == HeatmapMode.MONTH) Modifier.fillMaxWidth().height(190.dp) else Modifier.width(540.dp).height(170.dp))
                            .pointerInput(cols, rows, snapshot.cells.size) {
                                detectTapGestures { pos ->
                                    val gap = 4.dp.toPx()
                                    val cellW = ((size.width - gap * (cols - 1)) / cols).coerceAtLeast(1f)
                                    val cellH = ((size.height - gap * (rows - 1)) / rows).coerceAtLeast(1f)
                                    val c = (pos.x / (cellW + gap)).toInt().coerceIn(0, cols - 1)
                                    val r = (pos.y / (cellH + gap)).toInt().coerceIn(0, rows - 1)
                                    val idx = r * cols + c
                                    if (idx in snapshot.cells.indices) selectedCellIndex = idx
                                }
                            }
                            .testTag("heatmap_canvas"),
                    ) {
                        val gap = 4.dp.toPx()
                        val cellW = ((size.width - gap * (cols - 1)) / cols).coerceAtLeast(1f)
                        val cellH = ((size.height - gap * (rows - 1)) / rows).coerceAtLeast(1f)
                        val baseR = if (mode == HeatmapMode.MONTH) 6f else 3f
                        val count = levels.size
                        for (i in 0 until count) {
                            val r = i / cols
                            val c = i % cols
                            val x = c * (cellW + gap)
                            val y = r * (cellH + gap)
                            val level = levels[i].coerceIn(0, 4)
                            val maxR = minOf(cellW, cellH) * 0.5f
                            val radPx = if (level == 0) baseR else (baseR + (maxR - baseR) * (level / 4f))
                            drawRoundRect(
                                color = palette[level],
                                topLeft = Offset(x, y),
                                size = Size(cellW, cellH),
                                cornerRadius = CornerRadius(radPx, radPx),
                            )
                            if (i == selectedCellIndex && drawCache.particleX.isNotEmpty()) {
                                drawRoundRect(
                                    color = selectedColor,
                                    topLeft = Offset(x, y),
                                    size = Size(cellW, cellH),
                                    cornerRadius = CornerRadius(radPx, radPx),
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()),
                                )
                            }
                        }
                    }
                }
            }

            val chosen = snapshot.cells.getOrNull(selectedCellIndex)
            Surface(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, color = cs.surfaceContainerHigh) {
                AnimatedContent(targetState = chosen, label = "heatmap_popover") { item ->
                    Text(
                        text = if (item != null) {
                            "${item.date} · Focus ${item.focusMinutes}m · Tasks ${item.tasksCompleted} · Proofs ${item.proofsPassed} · Events ${item.calendarBlocks}"
                        } else {
                            "Tap any square for day breakdown (or tap Current to cycle metric). Totals: ${snapshot.totalTasks} tasks · ${snapshot.totalProofs} proofs."
                        },
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun StatPill(label: String, value: String, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Surface(modifier = modifier, shape = MaterialTheme.shapes.medium, color = cs.surfaceContainerHigh) {
        Column(modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleMedium.tabular().copy(fontWeight = FontWeight.Bold), color = cs.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
        }
    }
}
