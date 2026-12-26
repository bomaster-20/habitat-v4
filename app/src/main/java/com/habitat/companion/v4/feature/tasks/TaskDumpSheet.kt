package com.habitat.companion.v4.feature.tasks

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.motion.HabitatIconButton
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.domain.tasks.ParsedTaskDump

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun TaskDumpSheet(
    draft: String,
    parsedPreview: ParsedTaskDump?,
    refiningWithAi: Boolean,
    aiEnabled: Boolean,
    onDraftChange: (String) -> Unit,
    onVoiceTranscript: (String) -> Unit,
    onVoiceError: (String) -> Unit,
    onRefineWithAi: () -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sttLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val best = matches?.firstOrNull()?.trim()
            if (!best.isNullOrEmpty()) onVoiceTranscript(best) else onVoiceError("No speech recognized.")
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Quick Task Dump", style = MaterialTheme.typography.titleLarge)
                HabitatIconButton(onClick = onDismiss, idleIcon = Icons.Outlined.Close, contentDescription = "Close", motionKind = IconMotionKind.SPRING_POP)
            }

            OutlinedTextField(
                value = draft,
                onValueChange = onDraftChange,
                modifier = Modifier.fillMaxWidth().testTag("task_dump_input"),
                placeholder = { Text("e.g. Finish circuits lab tomorrow !high #labs") },
                trailingIcon = {
                    HabitatIconButton(
                        onClick = {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak a task to dump")
                            }
                            runCatching { sttLauncher.launch(intent) }.onFailure { onVoiceError("Speech recognizer unavailable.") }
                        },
                        idleIcon = Icons.Outlined.Mic,
                        contentDescription = "Dictate task",
                        motionKind = IconMotionKind.SPRING_POP,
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

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (aiEnabled) {
                    OutlinedButton(
                        onClick = onRefineWithAi,
                        enabled = draft.isNotBlank() && !refiningWithAi,
                        modifier = Modifier.weight(1f).testTag("task_dump_refine"),
                    ) {
                        if (refiningWithAi) CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.height(16.dp))
                        else Text("Refine AI")
                    }
                }
                Button(
                    onClick = onSave,
                    enabled = draft.isNotBlank(),
                    modifier = Modifier.weight(1f).testTag("task_dump_save"),
                ) {
                    Text("Save Task")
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
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}
