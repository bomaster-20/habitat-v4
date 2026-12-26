package com.habitat.companion.v4.feature.tasks

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.components.HabitatSurfaceCard
import com.habitat.companion.v4.core.design.motion.HabitatCheckStrokeGlyph
import com.habitat.companion.v4.core.design.motion.HabitatIconButton
import com.habitat.companion.v4.core.design.motion.HabitatMorphIcon
import com.habitat.companion.v4.core.design.motion.HabitatPageTransitions
import com.habitat.companion.v4.core.design.motion.HabitatWigglyProgressIndicator
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.design.motion.habitatHitImpact
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.model.AppSettings
import com.habitat.companion.v4.core.domain.proof.ProofPayoutCalculator
import com.habitat.companion.v4.core.domain.proof.ProofTier
import com.habitat.companion.v4.core.domain.tasks.TaskItem
import com.habitat.companion.v4.core.domain.tasks.TaskProgressCalculator
import com.habitat.companion.v4.core.domain.tasks.TaskStatus

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TaskCard(
    task: TaskItem,
    settings: AppSettings,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onToggleTaskDone: () -> Unit,
    onToggleSubtask: (String, Boolean) -> Unit,
    onAddSubtask: (String) -> Unit,
    onDeleteSubtask: (String) -> Unit,
    onEdit: () -> Unit,
    onVerifyWithProof: (String, ProofTier) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val tokens = LocalHabitatDesignTokens.current
    val reduced = LocalReducedMotion.current
    val progress = remember(task.subtasks, task.status) {
        TaskProgressCalculator.calculate(task.subtasks, task.status)
    }
    val isDone = task.status == TaskStatus.DONE
    val estMinutes = remember(task.title, task.suggestedTier, settings.economyMode, settings.proofPayoutConfig) {
        ProofPayoutCalculator.calculatePayout(
            taskTitle = task.title,
            tier = task.suggestedTier,
            passed = true,
            economyMode = settings.economyMode,
            config = settings.proofPayoutConfig,
        )
    }
    var newSubtaskDraft by remember(task.id) { mutableStateOf("") }

    HabitatSurfaceCard(
        onClick = onToggleExpand,
        modifier = modifier.testTag("task_card_${task.id}"),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .clickable {
                        if (tokens.hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleTaskDone()
                    }
                    .testTag("task_done_check_${task.id}"),
                contentAlignment = Alignment.Center,
            ) {
                HabitatCheckStrokeGlyph(
                    checked = isDone,
                    color = MaterialTheme.colorScheme.primary,
                    uncheckedColor = MaterialTheme.colorScheme.outline,
                    size = 24.dp,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                    ),
                    color = if (isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(task.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    if (task.priority.sortRank > 0) {
                        Text("• ${task.priority.label}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                    }
                    if (task.tasksOrgRemoteId != null) {
                        HabitatMorphIcon(
                            idleIcon = Icons.Outlined.CloudDone,
                            contentDescription = "Synced with Tasks.org",
                            tint = MaterialTheme.colorScheme.primary,
                            passiveKey = task.tasksOrgRemoteId,
                            motionKind = IconMotionKind.SPRING_POP,
                            iconSize = 14.dp,
                        )
                    }
                }
            }
            if (task.subtasks.isNotEmpty()) {
                Text(
                    text = "${progress.completedCount}/${progress.totalCount}",
                    style = MaterialTheme.typography.labelLarge.tabular(),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(end = 2.dp),
                )
            }
            HabitatIconButton(
                onClick = onEdit,
                idleIcon = Icons.Outlined.Edit,
                contentDescription = "Edit task",
                motionKind = IconMotionKind.HINGE_FLIP,
                iconSize = 20.dp,
                modifier = Modifier.testTag("task_edit_${task.id}"),
            )
            HabitatIconButton(
                onClick = onToggleExpand,
                idleIcon = Icons.Outlined.ExpandMore,
                contentDescription = if (expanded) "Collapse subtasks" else "Expand subtasks",
                expanded = expanded,
                motionKind = IconMotionKind.CHEVRON_TURN,
                modifier = Modifier.testTag("task_expand_${task.id}"),
            )
        }

        if (task.isBumFiller) {
            Spacer(Modifier.height(6.dp))
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.habitatHitImpact(1),
            ) {
                Text(
                    text = "0m • ${task.bumRoast ?: "Zero credit filler task."}",
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }

        if (task.subtasks.isNotEmpty() || isDone) {
            Spacer(Modifier.height(8.dp))
            HabitatWigglyProgressIndicator(progress = progress.progressFraction)
        }

        AnimatedVisibility(
            visible = isDone && !task.isBumFiller && estMinutes > 0,
            enter = HabitatPageTransitions.taskExpandEnter(reduced, tokens.motionScale),
            exit = HabitatPageTransitions.taskCollapseExit(reduced, tokens.motionScale),
        ) {
            Button(
                onClick = { onVerifyWithProof(task.title, task.suggestedTier) },
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp).testTag("task_verify_proof_${task.id}"),
            ) {
                HabitatMorphIcon(
                    idleIcon = Icons.Outlined.Verified,
                    contentDescription = null,
                    passiveKey = isDone,
                    motionKind = IconMotionKind.PULSE_LOCK,
                    iconSize = 18.dp,
                )
                Spacer(Modifier.width(8.dp))
                Text("Verify with Proof (+${estMinutes}m)", style = MaterialTheme.typography.labelLarge.tabular())
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = HabitatPageTransitions.taskExpandEnter(reduced, tokens.motionScale),
            exit = HabitatPageTransitions.taskCollapseExit(reduced, tokens.motionScale),
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (task.notes.isNotBlank()) {
                    Text(task.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                task.subtasks.forEach { sub ->
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(48.dp)
                                .clickable {
                                    if (tokens.hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleSubtask(sub.id, !sub.isDone)
                                }
                                .testTag("subtask_check_${sub.id}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            HabitatCheckStrokeGlyph(
                                checked = sub.isDone,
                                color = MaterialTheme.colorScheme.primary,
                                uncheckedColor = MaterialTheme.colorScheme.outline,
                                size = 20.dp,
                            )
                        }
                        Text(
                            text = sub.title,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                textDecoration = if (sub.isDone) TextDecoration.LineThrough else TextDecoration.None,
                            ),
                            color = if (sub.isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        HabitatIconButton(
                            onClick = { onDeleteSubtask(sub.id) },
                            idleIcon = Icons.Outlined.DeleteOutline,
                            contentDescription = "Remove subtask",
                            motionKind = IconMotionKind.SPRING_POP,
                            iconSize = 18.dp,
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newSubtaskDraft,
                        onValueChange = { newSubtaskDraft = it },
                        placeholder = { Text("Add subtask step...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("subtask_input_${task.id}"),
                    )
                    HabitatIconButton(
                        onClick = {
                            if (newSubtaskDraft.isNotBlank()) {
                                onAddSubtask(newSubtaskDraft)
                                newSubtaskDraft = ""
                            }
                        },
                        enabled = newSubtaskDraft.isNotBlank(),
                        idleIcon = Icons.Outlined.Add,
                        contentDescription = "Add subtask",
                        motionKind = IconMotionKind.SPRING_POP,
                        modifier = Modifier.testTag("subtask_add_${task.id}"),
                    )
                }
            }
        }
    }
}
