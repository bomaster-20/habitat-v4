package com.habitat.companion.v4.feature.tasks

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.habitat.companion.v4.core.design.components.HabitatFrictionBadge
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

/** Pure collapse-phase timing helper for TaskCard 4-corner implode -> explode choreography. */
enum class TaskImplodePhase { IDLE, IMPLODE, EXPLODE }

object TaskCardImplodeMath {
    const val IMPLODE_DURATION_MS = 200L
    const val EXPLODE_DURATION_MS = 180L

    fun targetScale(phase: TaskImplodePhase, isFrog: Boolean): Float = when (phase) {
        TaskImplodePhase.IDLE -> 1f
        TaskImplodePhase.IMPLODE -> if (isFrog) 0.78f else 0.84f
        TaskImplodePhase.EXPLODE -> if (isFrog) 1.08f else 1.04f
    }

    fun targetCornerDp(phase: TaskImplodePhase, baseDp: Float): Float = when (phase) {
        TaskImplodePhase.IDLE -> baseDp
        TaskImplodePhase.IMPLODE -> (baseDp + 18f).coerceAtMost(36f)
        TaskImplodePhase.EXPLODE -> baseDp
    }
}

/**
 * Opaque TaskCard (alpha = 1f) with unified 4-corner implode -> explode covering the card
 * AND its open subtask accordion as a single visual object.
 */
@Composable
internal fun TaskCard(
    task: TaskItem,
    onOpenDetail: () -> Unit,
    onToggleTaskDone: () -> Unit,
    modifier: Modifier = Modifier,
    onToggleSubtask: (String) -> Unit = {},
    onOpenProofCamera: () -> Unit = onOpenDetail,
    onScheduleTask: (() -> Unit)? = null,
    collapseDelayMs: Int = 600,
    celebrationMode: TaskCelebrationMode = TaskCelebrationMode.CARD_PULSE,
) {
    val haptics = rememberHabitatHaptics()
    val tokens = LocalHabitatDesignTokens.current
    val cs = MaterialTheme.colorScheme
    val isDone = task.status == TaskStatus.DONE
    var phase by remember(task.id, isDone) { mutableStateOf(TaskImplodePhase.IDLE) }
    var accordionOpen by remember(task.id) { mutableStateOf(false) }
    var showRewardBreakdown by remember(task.id) { mutableStateOf(false) }
    var burstSeq by remember(task.id) { mutableIntStateOf(0) }
    val pendingComplete = phase != TaskImplodePhase.IDLE
    val showChecked = isDone || pendingComplete

    val multiplier = remember(task.subtasks.size, task.priority, task.isFrog) {
        when {
            task.isFrog || task.subtasks.size >= 4 -> 3
            task.subtasks.size >= 2 || task.priority == TaskPriority.HIGH -> 2
            else -> 1
        }
    }
    val rewardMinutes = remember(task.isBumFiller, multiplier) { if (task.isBumFiller) 0 else multiplier * 5 }
    val implodeScale by animateFloatAsState(
        targetValue = TaskCardImplodeMath.targetScale(phase, task.isFrog),
        animationSpec = HabitatExpressiveMotion.spatialFast(),
        label = "task_card_implode_scale",
    )
    val implodeCorner by animateDpAsState(
        targetValue = TaskCardImplodeMath.targetCornerDp(phase, tokens.cardCornerRadius.value).dp,
        animationSpec = HabitatExpressiveMotion.spatialFast(),
        label = "task_card_implode_corner",
    )
    val progress = remember(task.subtasks, task.status) { TaskProgressCalculator.calculate(task.subtasks, task.status) }
    val hasSubtasks = task.subtasks.isNotEmpty()

    LaunchedEffect(phase) {
        if (phase == TaskImplodePhase.IMPLODE) {
            delay(TaskCardImplodeMath.IMPLODE_DURATION_MS)
            haptics.milestone()
            burstSeq++
            phase = TaskImplodePhase.EXPLODE
            val remain = (collapseDelayMs.toLong() - TaskCardImplodeMath.IMPLODE_DURATION_MS).coerceAtLeast(TaskCardImplodeMath.EXPLODE_DURATION_MS)
            delay(remain)
            onToggleTaskDone()
            phase = TaskImplodePhase.IDLE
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
            task.isFrog -> cs.primary.copy(alpha = 0.72f)
            else -> cs.outlineVariant.copy(alpha = 0.65f)
        },
        animationSpec = HabitatExpressiveMotion.effectsFast(),
        label = "task_card_border",
    )
    val borderWidth by animateDpAsState(
        targetValue = if (glowPulse) 2.2.dp else if (task.isFrog) 1.2.dp else tokens.hairlineWidth,
        animationSpec = HabitatExpressiveMotion.spatialFast(),
        label = "task_card_border_w",
    )
    val dueLabel = remember(task.dueEpochMs, task.hasDueTime) {
        task.dueEpochMs?.let { ms ->
            SimpleDateFormat(if (task.hasDueTime) "MMM d · HH:mm" else "MMM d", Locale.getDefault()).format(Date(ms))
        }
    }
    val cardShape = androidx.compose.foundation.shape.RoundedCornerShape(implodeCorner)

    Box(modifier = modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = implodeScale
                    scaleY = implodeScale
                    transformOrigin = TransformOrigin.Center
                    alpha = 1f
                }
                .clip(cardShape)
                .clickable {
                    if (hasSubtasks) {
                        haptics.cardTouch()
                        accordionOpen = !accordionOpen
                    } else onOpenDetail()
                }
                .testTag("task_card_${task.id}"),
            shape = cardShape,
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
                                    haptics.cardTouch(); onOpenProofCamera()
                                } else if (!isDone && collapseDelayMs > 0) {
                                    haptics.taskComplete(); phase = TaskImplodePhase.IMPLODE
                                } else {
                                    haptics.taskComplete(); onToggleTaskDone()
                                }
                            }
                            .testTag("task_done_check_${task.id}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        HabitatCheckStrokeGlyph(checked = showChecked, color = cs.primary, uncheckedColor = ringColor, size = 23.dp)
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
                            if (task.isFrog) TaskBadgePill("FROG", emphasized = true)
                            if (glowPulse) TaskBadgePill("DONE", emphasized = true)
                            if (!task.isBumFiller) {
                                TaskCardPayoutPill(task.id, rewardMinutes, multiplier, showRewardBreakdown, { haptics.tick(); showRewardBreakdown = !showRewardBreakdown })
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (task.tasksOrgRemoteId != null) Box(Modifier.size(6.dp).clip(CircleShape).background(cs.primary))
                            Text(task.sourceList.ifBlank { "Local" }, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = cs.onSurfaceVariant, maxLines = 1)
                            if (dueLabel != null) Text("· $dueLabel", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp).tabular(), color = cs.primary, maxLines = 1)
                            if (task.aiProofRequired && !task.isBumFiller) {
                                TaskBadgePill("AI Proof", emphasized = false)
                                HabitatFrictionBadge(ruleId = FrictionRuleRegistry.TASK_AI_PROOF_TOGGLE)
                            }
                            if (task.isBumFiller) TaskBadgePill("0m Filler", emphasized = false)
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
                    if (hasSubtasks) HabitatChevronMorphGlyph(expanded = accordionOpen, color = cs.onSurfaceVariant, size = 20.dp)
                }
                if (hasSubtasks) {
                    TaskCardSubtaskAccordion(task.subtasks, progress.progressFraction, accordionOpen, onToggleSubtask, onOpenDetail)
                }
            }
        }
        if (burstSeq > 0) {
            TaskShardBurstOverlay(
                trigger = burstSeq,
                isFrog = task.isFrog,
                modifier = Modifier.matchParentSize(),
            )
        }
    }
}
