package com.habitat.companion.v4.feature.tasks

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.components.HabitatProgressBar
import com.habitat.companion.v4.core.design.motion.HabitatCheckStrokeGlyph
import com.habitat.companion.v4.core.design.motion.rememberHabitatHaptics
import com.habitat.companion.v4.core.domain.tasks.SubtaskItem

/** Wavy subtask progress bar + animated accordion body shared inside TaskCard. */
@Composable
internal fun TaskCardSubtaskAccordion(
    subtasks: List<SubtaskItem>,
    progressFraction: Float,
    expanded: Boolean,
    onToggleSubtask: (String) -> Unit,
    onOpenDetail: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val haptics = rememberHabitatHaptics()
    Column(modifier = modifier.fillMaxWidth()) {
        Spacer(Modifier.height(2.dp))
        HabitatProgressBar(
            progress = progressFraction,
            height = 6.dp,
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp),
        )
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.45f))
                subtasks.forEach { sub ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .clickable { haptics.tick(); onToggleSubtask(sub.id) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        HabitatCheckStrokeGlyph(
                            checked = sub.isDone,
                            color = cs.primary,
                            uncheckedColor = cs.outline,
                            size = 18.dp,
                        )
                        Text(
                            text = sub.title,
                            style = MaterialTheme.typography.bodySmall.copy(
                                textDecoration = if (sub.isDone) TextDecoration.LineThrough else TextDecoration.None,
                            ),
                            color = if (sub.isDone) cs.onSurfaceVariant else cs.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Text(
                    text = "Tap here for details & edit",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.primary,
                    modifier = Modifier.clickable(onClick = onOpenDetail).padding(top = 4.dp),
                )
            }
        }
    }
}
