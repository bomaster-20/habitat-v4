package com.habitat.companion.v4.feature.tasks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.components.HabitatFrictionBadge
import com.habitat.companion.v4.core.design.components.HabitatProgressBar
import com.habitat.companion.v4.core.design.components.LocalFrictionGate
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphButton
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphIconButton
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphSheetHandle
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphSwitch
import com.habitat.companion.v4.core.design.motion.HabitatActionId
import com.habitat.companion.v4.core.design.motion.HabitatCheckStrokeGlyph
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.friction.FrictionDirection
import com.habitat.companion.v4.core.domain.friction.FrictionRuleRegistry
import com.habitat.companion.v4.core.domain.tasks.RecurrenceEngine
import com.habitat.companion.v4.core.domain.tasks.RepeatFrequency
import com.habitat.companion.v4.core.domain.tasks.TaskItem
import com.habitat.companion.v4.core.domain.tasks.TaskPriority
import com.habitat.companion.v4.core.domain.tasks.TaskStatus

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun TaskDetailSheet(
    task: TaskItem,
    onDismiss: () -> Unit,
    onStartFocus: () -> Unit,
    onSnapProof: (TaskItem) -> Unit,
    onToggleDone: () -> Unit,
    onSetFrog: () -> Unit,
    onSetAiProof: (Boolean) -> Unit,
    onSnoozeTomorrow: () -> Unit,
    onSaveEdit: (String, String, String, TaskPriority) -> Unit,
    onAddSubtask: (String) -> Unit,
    onToggleSubtask: (String, Boolean) -> Unit,
    onDeleteSubtask: (String) -> Unit,
    onDelete: () -> Unit,
    onScheduleTask: ((TaskItem) -> Unit)? = null,
) {
    val tokens = LocalHabitatDesignTokens.current
    val frictionGate = LocalFrictionGate.current
    var editing by remember(task.id) { mutableStateOf(false) }
    var title by remember(task.id) { mutableStateOf(task.title) }
    var notes by remember(task.id) { mutableStateOf(task.notes) }
    var category by remember(task.id) { mutableStateOf(task.category) }
    var priority by remember(task.id) { mutableStateOf(task.priority) }
    var subtaskDraft by remember(task.id) { mutableStateOf("") }
    var repeatFreq by remember(task.id) { mutableStateOf(RepeatFrequency.NONE) }
    val weeklySummary = remember(repeatFreq, task.isBumFiller, task.suggestedTier) {
        val basePayout = if (task.isBumFiller) 0 else when (task.suggestedTier) {
            com.habitat.companion.v4.core.domain.proof.ProofTier.QUICK -> 10
            com.habitat.companion.v4.core.domain.proof.ProofTier.DEEP -> 20
            com.habitat.companion.v4.core.domain.proof.ProofTier.HEAVY -> 30
        }
        RecurrenceEngine.computeWeeklyGain(frequency = repeatFreq, payoutMinutes = basePayout)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        dragHandle = { HabitatMorphSheetHandle() },
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh, border = BorderStroke(tokens.hairlineWidth, MaterialTheme.colorScheme.outlineVariant)) {
                    Text("${task.sourceList} · ${task.priority.label}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                }
                HabitatMorphIconButton(actionId = HabitatActionId.CLOSE_SHEET, onClick = onDismiss, contentDescription = "Close")
            }

            if (editing) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth(), maxLines = 3)
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TaskPriority.entries.forEach { p ->
                        val sel = priority == p
                        Surface(
                            modifier = Modifier.clip(CircleShape).clickable { priority = p },
                            shape = CircleShape,
                            color = if (sel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) { Text(p.label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HabitatMorphButton(actionId = HabitatActionId.COMPLETE_TASK, onClick = { onSaveEdit(title, notes, category, priority); editing = false }, modifier = Modifier.weight(1f)) { Text("Save") }
                    HabitatMorphButton(actionId = HabitatActionId.CLOSE_SHEET, outlined = true, onClick = { editing = false }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                }
            } else {
                Text(task.title, style = MaterialTheme.typography.headlineSmall)
                if (task.notes.isNotBlank()) {
                    Text(task.notes, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HabitatMorphButton(actionId = HabitatActionId.ADD_TASK, onClick = onStartFocus, modifier = Modifier.weight(1f).testTag("detail_start_focus")) { Text("Start Focus", maxLines = 1, softWrap = false) }
                    HabitatMorphButton(actionId = HabitatActionId.PROOF_CAMERA, tonal = true, onClick = { onSnapProof(task) }, modifier = Modifier.weight(1f).testTag("detail_snap_proof")) { Text("Verify Proof", maxLines = 1, softWrap = false) }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (onScheduleTask != null) {
                        HabitatMorphButton(actionId = HabitatActionId.SCHEDULE_TASK, outlined = true, onClick = { onScheduleTask(task) }, modifier = Modifier.weight(1f).testTag("detail_schedule_task")) { Text("Schedule", maxLines = 1, softWrap = false) }
                    }
                    HabitatMorphButton(actionId = HabitatActionId.EDIT_ITEM, outlined = true, onClick = { editing = true }, modifier = Modifier.weight(1f)) { Text("Edit", maxLines = 1, softWrap = false) }
                    HabitatMorphButton(actionId = HabitatActionId.JUMP_TODAY, outlined = true, onClick = onSnoozeTomorrow, modifier = Modifier.weight(1f)) { Text("Tomorrow", maxLines = 1, softWrap = false) }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HabitatMorphButton(actionId = HabitatActionId.PIN_FROG, outlined = true, onClick = onSetFrog, modifier = Modifier.weight(1f)) { Text(if (task.isFrog) "Unpin Frog" else "Set as Frog", maxLines = 1, softWrap = false) }
                    HabitatMorphButton(actionId = HabitatActionId.COMPLETE_TASK, tonal = true, onClick = onToggleDone, modifier = Modifier.weight(1f)) { Text(if (task.status == TaskStatus.DONE) "Reopen" else "Complete", maxLines = 1, softWrap = false) }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("AI Proof Verification", style = MaterialTheme.typography.titleSmall)
                        if (task.aiProofRequired) HabitatFrictionBadge(ruleId = FrictionRuleRegistry.TASK_AI_PROOF_TOGGLE)
                    }
                    Text("Require Gemini camera proof for Time Bank credit", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                HabitatMorphSwitch(
                    checked = task.aiProofRequired,
                    onCheckedChange = { next ->
                        if (!next) {
                            frictionGate?.request(
                                ruleId = FrictionRuleRegistry.TASK_AI_PROOF_TOGGLE,
                                direction = FrictionDirection.LOOSENING,
                                beforeValue = "Required",
                                afterValue = "Exempt",
                                titleOverride = "Disable AI proof for '${task.title}'",
                                onConfirm = { onSetAiProof(false) },
                            )
                        } else {
                            onSetAiProof(true)
                        }
                    },
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Repeat & Weekly Gain Preview", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    RepeatFrequency.entries.forEach { freq ->
                        val sel = repeatFreq == freq
                        Surface(
                            modifier = Modifier.clip(CircleShape).clickable { repeatFreq = freq },
                            shape = CircleShape,
                            color = if (sel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Text(
                                freq.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (sel) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
                if (repeatFreq != RepeatFrequency.NONE) {
                    HabitatProgressBar(progress = weeklySummary.progressFraction, height = 7.dp)
                    Text(
                        "${weeklySummary.weeklyMinutes}m/wk · ${weeklySummary.balance.label}",
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            Text("Subtasks (${task.subtasks.count { it.isDone }}/${task.subtasks.size})", style = MaterialTheme.typography.titleSmall)
            task.subtasks.forEach { sub ->
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    HabitatCheckStrokeGlyph(
                        checked = sub.isDone,
                        color = MaterialTheme.colorScheme.primary,
                        uncheckedColor = MaterialTheme.colorScheme.outline,
                        size = 20.dp,
                        modifier = Modifier.clip(CircleShape).clickable { onToggleSubtask(sub.id, !sub.isDone) }.padding(8.dp),
                    )
                    Text(
                        sub.title,
                        style = MaterialTheme.typography.bodyMedium.copy(textDecoration = if (sub.isDone) TextDecoration.LineThrough else TextDecoration.None),
                        modifier = Modifier.weight(1f),
                    )
                    HabitatMorphIconButton(actionId = HabitatActionId.DELETE_ITEM, onClick = { onDeleteSubtask(sub.id) }, contentDescription = "Delete subtask", iconSize = 18.dp)
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(value = subtaskDraft, onValueChange = { subtaskDraft = it }, placeholder = { Text("Add subtask...") }, singleLine = true, modifier = Modifier.weight(1f))
                HabitatMorphIconButton(
                    actionId = HabitatActionId.ADD_TASK,
                    onClick = { if (subtaskDraft.isNotBlank()) { onAddSubtask(subtaskDraft); subtaskDraft = "" } },
                    contentDescription = "Add subtask",
                )
            }

            HabitatMorphButton(
                actionId = HabitatActionId.DELETE_ITEM,
                outlined = true,
                onClick = onDelete,
                contentColor = MaterialTheme.colorScheme.error,
                modifier = Modifier.fillMaxWidth().testTag("detail_delete_task"),
            ) {
                Text("Delete Task", color = MaterialTheme.colorScheme.error)
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}
