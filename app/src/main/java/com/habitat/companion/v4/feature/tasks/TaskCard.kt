package com.habitat.companion.v4.feature.tasks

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.habitat.companion.v4.core.design.components.HabitatFrictionBadge
import com.habitat.companion.v4.core.design.components.HabitatProgressBar
import com.habitat.companion.v4.core.design.motion.HabitatMorphIcon
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.design.motion.rememberHabitatHaptics
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.friction.FrictionRuleRegistry
import com.habitat.companion.v4.core.domain.tasks.TaskItem
import com.habitat.companion.v4.core.domain.tasks.TaskPriority
import com.habitat.companion.v4.core.domain.tasks.TaskProgressCalculator
import com.habitat.companion.v4.core.domain.tasks.TaskStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Crisp hairline task row: priority ring, 48dp HabitatMorphIcon check glyph (trigger++),
 * due pill, Frog pin, AI Proof badge w/ 30s FrictionBadge, Tasks.org dot, and HabitatProgressBar for subtasks.
 */
@Composable
internal fun TaskCard(
    task: TaskItem,
    onOpenDetail: () -> Unit,
    onToggleTaskDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberHabitatHaptics()
    val tokens = LocalHabitatDesignTokens.current
    val isDone = task.status == TaskStatus.DONE
    var checkTrigger by remember(task.id) { mutableIntStateOf(0) }
    val progress = remember(task.subtasks, task.status) { TaskProgressCalculator.calculate(task.subtasks, task.status) }
    val ringColor = when (task.priority) {
        TaskPriority.HIGH -> MaterialTheme.colorScheme.error
        TaskPriority.MEDIUM -> MaterialTheme.colorScheme.tertiary
        TaskPriority.LOW -> MaterialTheme.colorScheme.primary
        TaskPriority.NONE -> MaterialTheme.colorScheme.outline
    }
    val dueLabel = remember(task.dueEpochMs, task.hasDueTime) {
        task.dueEpochMs?.let { ms ->
            val fmt = if (task.hasDueTime) "MMM d · HH:mm" else "MMM d"
            SimpleDateFormat(fmt, Locale.getDefault()).format(Date(ms))
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onOpenDetail)
            .testTag("task_card_${task.id}"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (task.isFrog) 1.2.dp else tokens.hairlineWidth,
            color = if (task.isFrog) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
        ),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(end = 12.dp, top = 4.dp, bottom = 8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .clickable {
                            checkTrigger++
                            haptics.confirm()
                            onToggleTaskDone()
                        }
                        .testTag("task_done_check_${task.id}"),
                    contentAlignment = Alignment.Center,
                ) {
                    HabitatMorphIcon(
                        idleIcon = Icons.Outlined.RadioButtonUnchecked,
                        activeIcon = Icons.Filled.CheckCircle,
                        active = isDone,
                        trigger = checkTrigger,
                        passiveKey = isDone,
                        motionKind = IconMotionKind.SPRING_POP,
                        tint = if (isDone) MaterialTheme.colorScheme.primary else ringColor,
                        contentDescription = if (isDone) "Mark task active" else "Complete task",
                        iconSize = 23.dp,
                    )
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = task.title,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = if (task.isFrog) FontWeight.SemiBold else FontWeight.Medium,
                                textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                            ),
                            color = if (isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (task.isFrog) {
                            BadgePill("FROG", emphasized = true)
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (task.tasksOrgRemoteId != null) {
                            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
                        }
                        Text(
                            text = task.sourceList.ifBlank { "Local" },
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                        if (dueLabel != null) {
                            Text("· $dueLabel", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp).tabular(), color = MaterialTheme.colorScheme.primary, maxLines = 1)
                        }
                        if (task.aiProofRequired && !task.isBumFiller) {
                            BadgePill("AI Proof", emphasized = false)
                            HabitatFrictionBadge(ruleId = FrictionRuleRegistry.TASK_AI_PROOF_TOGGLE)
                        }
                        if (task.isBumFiller) {
                            BadgePill("0m Filler", emphasized = false)
                        }
                        if (task.subtasks.isNotEmpty()) {
                            Text(
                                "${progress.completedCount}/${progress.totalCount}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp).tabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            if (task.subtasks.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                HabitatProgressBar(
                    progress = progress.progressFraction,
                    height = 6.dp,
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp),
                )
            }
        }
    }
}

@Composable
private fun BadgePill(label: String, emphasized: Boolean) {
    Surface(
        shape = CircleShape,
        color = if (emphasized) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.SemiBold),
            color = if (emphasized) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}
