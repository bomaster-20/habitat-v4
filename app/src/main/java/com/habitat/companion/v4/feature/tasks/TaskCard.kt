package com.habitat.companion.v4.feature.tasks

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.habitat.companion.v4.core.design.components.HabitatFrictionBadge
import com.habitat.companion.v4.core.design.components.HabitatProgressBar
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphIconButton
import com.habitat.companion.v4.core.design.motion.HabitatActionId
import com.habitat.companion.v4.core.design.motion.HabitatCheckStrokeGlyph
import com.habitat.companion.v4.core.design.motion.HabitatChevronMorphGlyph
import com.habitat.companion.v4.core.design.motion.HabitatExpressiveMotion
import com.habitat.companion.v4.core.design.motion.rememberHabitatHaptics
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.friction.FrictionRuleRegistry
import com.habitat.companion.v4.core.domain.model.TaskCelebrationMode
import com.habitat.companion.v4.core.domain.tasks.TaskItem
import com.habitat.companion.v4.core.domain.tasks.TaskPriority
import com.habitat.companion.v4.core.domain.tasks.TaskProgressCalculator
import com.habitat.companion.v4.core.domain.tasks.TaskStatus
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Slice 3.8b Task Card Choreography:
 * - Simple task: HabitatCheckStrokeGlyph -> rim glow -> customizable hold delay -> smooth commit.
 * - Subtask task: true accordion (body tap expands/collapses w/ chevron morph + inline subtask toggles).
 * - AI Proof tasks route straight to Proof camera instead of silent check.
 */
@Composable
internal fun TaskCard(
    task: TaskItem,
    onOpenDetail: () -> Unit,
    onToggleTaskDone: () -> Unit,
    onToggleSubtask: (String) -> Unit = {},
    onOpenProofCamera: () -> Unit = onOpenDetail,
    onScheduleTask: (() -> Unit)? = null,
    collapseDelayMs: Int = 600,
    celebrationMode: TaskCelebrationMode = TaskCelebrationMode.CARD_PULSE,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberHabitatHaptics()
    val tokens = LocalHabitatDesignTokens.current
    val cs = MaterialTheme.colorScheme
    val isDone = task.status == TaskStatus.DONE
    var pendingComplete by remember(task.id, isDone) { mutableStateOf(false) }
    var accordionOpen by remember(task.id) { mutableStateOf(false) }
    var showRewardBreakdown by remember(task.id) { mutableStateOf(false) }
    val showChecked = isDone || pendingComplete
    val multiplier = remember(task.subtasks.size, task.priority, task.isFrog) {
        when {
            task.isFrog || task.subtasks.size >= 4 -> 3
            task.subtasks.size >= 2 || task.priority == TaskPriority.HIGH -> 2
            else -> 1
        }
    }
    val rewardMinutes = remember(task.isBumFiller, multiplier) { if (task.isBumFiller) 0 else multiplier * 5 }
    val squeezeScale by animateFloatAsState(
        targetValue = if (pendingComplete) 0.94f else 1f,
        animationSpec = HabitatExpressiveMotion.spatialFast(),
        label = "task_card_explode_squeeze",
    )
    val progress = remember(task.subtasks, task.status) { TaskProgressCalculator.calculate(task.subtasks, task.status) }
    val hasSubtasks = task.subtasks.isNotEmpty()

    LaunchedEffect(pendingComplete) {
        if (pendingComplete) {
            if (collapseDelayMs > 0) delay(collapseDelayMs.toLong())
            onToggleTaskDone()
            pendingComplete = false
        }
    }

    val ringColor = when (task.priority) {
        TaskPriority.HIGH -> cs.error
        TaskPriority.MEDIUM -> cs.tertiary
        TaskPriority.LOW -> cs.primary
        TaskPriority.NONE -> cs.outline
    }
    val glowPulse = pendingComplete && celebrationMode == TaskCelebrationMode.CARD_PULSE
    val borderColor by animateColorAsState(
        targetValue = when {
            glowPulse -> cs.primary
            task.isFrog -> cs.primary.copy(alpha = 0.7f)
            else -> cs.outlineVariant.copy(alpha = 0.65f)
        },
        label = "task_card_border",
    )
    val borderWidth by animateDpAsState(if (glowPulse) 2.2.dp else if (task.isFrog) 1.2.dp else tokens.hairlineWidth, label = "task_card_border_w")
    val dueLabel = remember(task.dueEpochMs, task.hasDueTime) {
        task.dueEpochMs?.let { ms ->
            SimpleDateFormat(if (task.hasDueTime) "MMM d · HH:mm" else "MMM d", Locale.getDefault()).format(Date(ms))
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = squeezeScale
                scaleY = squeezeScale
                alpha = 1f
            }
            .clip(MaterialTheme.shapes.medium)
            .clickable {
                if (hasSubtasks) {
                    haptics.cardTouch()
                    accordionOpen = !accordionOpen
                } else {
                    onOpenDetail()
                }
            }
            .testTag("task_card_${task.id}"),
        shape = MaterialTheme.shapes.medium,
        color = if (glowPulse) cs.primaryContainer else cs.surfaceContainerLow,
        border = BorderStroke(borderWidth, borderColor),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(end = 12.dp, top = 4.dp, bottom = 8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .clickable {
                            if (!isDone && task.aiProofRequired && !task.isBumFiller) {
                                haptics.cardTouch()
                                onOpenProofCamera()
                            } else if (!isDone && collapseDelayMs > 0) {
                                haptics.taskComplete()
                                pendingComplete = true
                            } else {
                                haptics.taskComplete()
                                onToggleTaskDone()
                            }
                        }
                        .testTag("task_done_check_${task.id}"),
                    contentAlignment = Alignment.Center,
                ) {
                    HabitatCheckStrokeGlyph(
                        checked = showChecked,
                        color = cs.primary,
                        uncheckedColor = ringColor,
                        size = 23.dp,
                    )
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = task.title,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = if (task.isFrog) FontWeight.SemiBold else FontWeight.Medium,
                                textDecoration = if (showChecked) TextDecoration.LineThrough else TextDecoration.None,
                            ),
                            color = if (showChecked) cs.onSurfaceVariant else cs.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (task.isFrog) BadgePill("FROG", emphasized = true)
                        if (glowPulse) BadgePill("DONE", emphasized = true)
                        if (!task.isBumFiller) {
                            Surface(
                                shape = CircleShape,
                                color = cs.primaryContainer,
                                modifier = Modifier.clip(CircleShape).clickable { haptics.tick(); showRewardBreakdown = !showRewardBreakdown }.testTag("task_reward_${task.id}"),
                            ) {
                                Text(
                                    text = if (showRewardBreakdown) "+${rewardMinutes}m (×$multiplier)" else "+${rewardMinutes}m",
                                    style = MaterialTheme.typography.labelSmall.tabular().copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                    color = cs.onPrimaryContainer,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (task.tasksOrgRemoteId != null) Box(Modifier.size(6.dp).clip(CircleShape).background(cs.primary))
                        Text(task.sourceList.ifBlank { "Local" }, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = cs.onSurfaceVariant, maxLines = 1)
                        if (dueLabel != null) Text("· $dueLabel", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp).tabular(), color = cs.primary, maxLines = 1)
                        if (task.aiProofRequired && !task.isBumFiller) {
                            BadgePill("AI Proof", emphasized = false)
                            HabitatFrictionBadge(ruleId = FrictionRuleRegistry.TASK_AI_PROOF_TOGGLE)
                        }
                        if (task.isBumFiller) BadgePill("0m Filler", emphasized = false)
                        if (hasSubtasks) Text("${progress.completedCount}/${progress.totalCount}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp).tabular(), color = cs.onSurfaceVariant)
                    }
                }

                if (onScheduleTask != null && !isDone) {
                    HabitatMorphIconButton(
                        actionId = HabitatActionId.SCHEDULE_TASK,
                        onClick = onScheduleTask,
                        contentDescription = "Schedule on calendar",
                        tint = cs.primary,
                        iconSize = 18.dp,
                        modifier = Modifier.testTag("task_schedule_${task.id}"),
                    )
                }
                if (hasSubtasks) {
                    HabitatChevronMorphGlyph(expanded = accordionOpen, color = cs.onSurfaceVariant, size = 20.dp)
                }
            }

            if (hasSubtasks) {
                Spacer(Modifier.height(2.dp))
                HabitatProgressBar(progress = progress.progressFraction, height = 6.dp, modifier = Modifier.fillMaxWidth().padding(start = 16.dp))
                AnimatedVisibility(visible = accordionOpen, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                    Column(modifier = Modifier.fillMaxWidth().padding(start = 16.dp, top = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.45f))
                        task.subtasks.forEach { sub ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).clickable { haptics.tick(); onToggleSubtask(sub.id) }.padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                HabitatCheckStrokeGlyph(checked = sub.isDone, color = cs.primary, uncheckedColor = cs.outline, size = 18.dp)
                                Text(
                                    sub.title,
                                    style = MaterialTheme.typography.bodySmall.copy(textDecoration = if (sub.isDone) TextDecoration.LineThrough else TextDecoration.None),
                                    color = if (sub.isDone) cs.onSurfaceVariant else cs.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        Text(
                            "Tap here for details & edit",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.primary,
                            modifier = Modifier.clickable(onClick = onOpenDetail).padding(top = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BadgePill(label: String, emphasized: Boolean) {
    Surface(shape = CircleShape, color = if (emphasized) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.SemiBold),
            color = if (emphasized) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1, softWrap = false,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}
