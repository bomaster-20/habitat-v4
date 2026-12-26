package com.habitat.companion.v4.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.R
import com.habitat.companion.v4.core.design.motion.HabitatIconButton
import com.habitat.companion.v4.core.design.motion.HabitatMorphIcon
import com.habitat.companion.v4.core.design.motion.IconMotionKind

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsBackupSheet(
    exportedJson: String,
    statusMessage: String?,
    statusIsError: Boolean,
    onExportFile: () -> Unit,
    onImportFile: () -> Unit,
    onImportJsonText: (String) -> Unit,
    onCopiedNotice: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    var draft by remember(exportedJson) { mutableStateOf(exportedJson) }
    var copyConfirmCount by remember { mutableIntStateOf(0) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("JSON Backup (Non-Secret)", style = MaterialTheme.typography.titleLarge)
                HabitatIconButton(
                    onClick = onDismiss,
                    idleIcon = Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.cd_close_sheet),
                    motionKind = IconMotionKind.SPRING_POP,
                )
            }
            Text(
                text = "Allow-listed schema v1 preferences only. API keys and secrets are excluded by design. Malformed JSON or mismatched schemaVersion will never overwrite current settings.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (statusMessage != null) {
                Surface(
                    color = if (statusIsError) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("backup_status_banner"),
                ) {
                    Text(
                        text = statusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (statusIsError) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        },
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onExportFile,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("backup_saf_export"),
                ) {
                    HabitatMorphIcon(
                        idleIcon = Icons.Outlined.Save,
                        contentDescription = null,
                        motionKind = IconMotionKind.DROP_PRESS,
                        iconSize = 18.dp,
                    )
                    Spacer(Modifier.height(0.dp).padding(start = 6.dp))
                    Text("Save File")
                }
                OutlinedButton(
                    onClick = onImportFile,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("backup_saf_import"),
                ) {
                    HabitatMorphIcon(
                        idleIcon = Icons.Outlined.FileOpen,
                        contentDescription = null,
                        motionKind = IconMotionKind.DROP_PRESS,
                        iconSize = 18.dp,
                    )
                    Spacer(Modifier.height(0.dp).padding(start = 6.dp))
                    Text("Open File")
                }
            }
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                label = { Text("Copy / Paste JSON") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .testTag("backup_json_input"),
                textStyle = MaterialTheme.typography.bodySmall,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(draft))
                        copyConfirmCount++
                        onCopiedNotice("Backup JSON copied to clipboard.")
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("backup_copy_json"),
                ) {
                    HabitatMorphIcon(
                        idleIcon = Icons.Outlined.ContentCopy,
                        confirmIcon = Icons.Outlined.DoneAll,
                        confirmTrigger = copyConfirmCount,
                        contentDescription = null,
                        motionKind = IconMotionKind.SPRING_POP,
                        iconSize = 18.dp,
                    )
                    Spacer(Modifier.padding(start = 6.dp))
                    Text("Copy")
                }
                Button(
                    onClick = { onImportJsonText(draft) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("backup_apply_json"),
                ) {
                    Text("Validate & Apply")
                }
            }
        }
    }
}
