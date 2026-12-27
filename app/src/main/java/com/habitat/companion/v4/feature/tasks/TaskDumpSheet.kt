package com.habitat.companion.v4.feature.tasks

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.components.HabitatIndeterminateBar
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphButton
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphIconButton
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphSheetHandle
import com.habitat.companion.v4.core.design.motion.HabitatActionId
import com.habitat.companion.v4.core.domain.tasks.ParsedTaskDump

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun TaskDumpSheet(
    draft: String,
    parsedPreview: ParsedTaskDump?,
    refiningWithAi: Boolean,
    aiEnabled: Boolean,
    onDraftChange: (String) -> Unit,
    onOpenVoiceYap: () -> Unit,
    onRefineWithAi: () -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        dragHandle = { HabitatMorphSheetHandle() },
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Quick Task Dump", style = MaterialTheme.typography.titleLarge)
                HabitatMorphIconButton(actionId = HabitatActionId.CLOSE_SHEET, onClick = onDismiss, contentDescription = "Close")
            }

            OutlinedTextField(
                value = draft,
                onValueChange = onDraftChange,
                modifier = Modifier.fillMaxWidth().testTag("task_dump_input"),
                placeholder = { Text("e.g. Finish circuits lab tomorrow !high #labs") },
                trailingIcon = {
                    HabitatMorphIconButton(
                        actionId = HabitatActionId.VOICE_YAP,
                        onClick = onOpenVoiceYap,
                        contentDescription = "Open Voice Yap Window",
                        modifier = Modifier.testTag("task_dump_mic"),
                    )
                },
                maxLines = 3,
            )

            AnimatedVisibility(visible = parsedPreview != null) {
                parsedPreview?.let { p ->
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        PreviewBadge(p.category)
                        if (p.priority.sortRank > 0) PreviewBadge(p.priority.label)
                        p.tags.take(3).forEach { tag -> PreviewBadge("#$tag") }
                        if (p.isBumFiller) PreviewBadge("0m filler", error = true)
                    }
                }
            }

            if (refiningWithAi) {
                HabitatIndeterminateBar()
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (aiEnabled) {
                    HabitatMorphButton(
                        actionId = HabitatActionId.AI_TAG_REFINE,
                        outlined = true,
                        busy = refiningWithAi,
                        onClick = onRefineWithAi,
                        enabled = draft.isNotBlank() && !refiningWithAi,
                        modifier = Modifier.weight(1f).testTag("task_dump_refine"),
                    ) {
                        Text(if (refiningWithAi) "Refining..." else "Refine AI", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                }
                HabitatMorphButton(
                    actionId = HabitatActionId.ADD_TASK,
                    onClick = onSave,
                    enabled = draft.isNotBlank(),
                    modifier = Modifier.weight(1f).testTag("task_dump_save"),
                ) {
                    Text("Save Task", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun PreviewBadge(label: String, error: Boolean = false) {
    Surface(
        shape = CircleShape,
        color = if (error) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (error) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}
