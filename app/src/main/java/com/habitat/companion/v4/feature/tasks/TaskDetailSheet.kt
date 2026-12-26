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
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import com.habitat.companion.v4.core.design.components.FrictionWarningDialog
import com.habitat.companion.v4.core.design.motion.HabitatCheckStrokeGlyph
import com.habitat.companion.v4.core.design.motion.HabitatIconButton
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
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
) {
    val tokens = LocalHabitatDesignTokens.current
    var editing by remember(task.id) { mutableStateOf(false) }
    var title by remember(task.id) { mutableStateOf(task.title) }
    var notes by remember(task.id) { mutableStateOf(task.notes) }
    var category by remember(task.id) { mutableStateOf(task.category) }
    var priority by remember(task.id) { mutableStateOf(task.priority) }
    var subtaskDraft by remember(task.id) { mutableStateOf("") }
    var confirmDisableAiProof by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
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
                HabitatIconButton(onClick = onDismiss, idleIcon = Icons.Outlined.Close, contentDescription = "Close", motionKind = IconMotionKind.SPRING_POP)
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
                    Button(onClick = { onSaveEdit(title, notes, category, priority); editing = false }, modifier = Modifier.weight(1f)) { Text("Save") }
                    OutlinedButton(onClick = { editing = false }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                }
            } else {
                Text(task.title, style = MaterialTheme.typography.headlineSmall)
                if (task.notes.isNotBlank()) {
                    Text(task.notes, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onStartFocus, modifier = Modifier.testTag("detail_start_focus")) { Text("Start Focus") }
                    OutlinedButton(onClick = { onSnapProof(task) }, modifier = Modifier.testTag("detail_snap_proof")) { Text("Verify Proof") }
                    OutlinedButton(onClick = onToggleDone) { Text(if (task.status == TaskStatus.DONE) "Reopen" else "Complete") }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { editing = true }) { Text("Edit") }
                    OutlinedButton(onClick = onSnoozeTomorrow) { Text("Tomorrow") }
                    OutlinedButton(onClick = onSetFrog) { Text(if (task.isFrog) "Unpin Frog" else "Set as Frog") }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("AI Proof Verification", style = MaterialTheme.typography.titleSmall)
                    Text("Require Gemini camera proof for Time Bank credit", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = task.aiProofRequired,
                    onCheckedChange = { next -> if (!next) confirmDisableAiProof = true else onSetAiProof(true) },
                )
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
                    HabitatIconButton(onClick = { onDeleteSubtask(sub.id) }, idleIcon = Icons.Outlined.DeleteOutline, contentDescription = "Delete subtask", iconSize = 18.dp)
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(value = subtaskDraft, onValueChange = { subtaskDraft = it }, placeholder = { Text("Add subtask...") }, singleLine = true, modifier = Modifier.weight(1f))
                HabitatIconButton(
                    onClick = { if (subtaskDraft.isNotBlank()) { onAddSubtask(subtaskDraft); subtaskDraft = "" } },
                    idleIcon = Icons.Outlined.Add,
                    contentDescription = "Add subtask",
                )
            }

            OutlinedButton(onClick = onDelete, modifier = Modifier.fillMaxWidth().testTag("detail_delete_task")) {
                Text("Delete Task", color = MaterialTheme.colorScheme.error)
            }
            Spacer(Modifier.height(4.dp))
        }
    }

    if (confirmDisableAiProof) {
        FrictionWarningDialog(
            changeSummary = "Disabling Gemini AI proof verification for '${task.title}' removes verification checks.",
            seed = task.id.hashCode(),
            onConfirm = { onSetAiProof(false); confirmDisableAiProof = false },
            onDismiss = { confirmDisableAiProof = false },
        )
    }
}
