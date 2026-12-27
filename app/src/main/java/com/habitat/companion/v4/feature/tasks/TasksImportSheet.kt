package com.habitat.companion.v4.feature.tasks

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphButton
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphIconButton
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphSheetHandle
import com.habitat.companion.v4.core.design.motion.HabitatActionId
import com.habitat.companion.v4.core.domain.tasks.TasksOrgImportPreview
import com.habitat.companion.v4.core.domain.tasks.TasksOrgProbeReport
import com.habitat.companion.v4.integration.tasks.TasksOrgBridgeImpl

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TasksImportSheet(
    report: TasksOrgProbeReport?,
    preview: TasksOrgImportPreview?,
    importing: Boolean,
    onPullLive: () -> Unit,
    onJsonLoaded: (String) -> Unit,
    onConfirmJsonImport: () -> Unit,
    onRefreshProbe: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        onRefreshProbe()
    }
    val jsonPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let(onJsonLoaded)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        dragHandle = { HabitatMorphSheetHandle() },
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Tasks.org Import", style = MaterialTheme.typography.titleLarge)
                HabitatMorphIconButton(actionId = HabitatActionId.CLOSE_SHEET, onClick = onDismiss, contentDescription = "Close")
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(report?.status?.label ?: "Checking provider...", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    Text(report?.diagnosticMessage ?: "Probing org.tasks.opentasks and org.tasks.tasksprovider...", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (report?.resolvedAuthority != null) {
                        Text("Authority: ${report.resolvedAuthority}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            if (importing) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

            if (report?.readPermissionGranted == false && report.packageInstalled) {
                HabitatMorphButton(
                    actionId = HabitatActionId.IMPORT_TASKS,
                    onClick = { permLauncher.launch(arrayOf(TasksOrgBridgeImpl.PERM_READ_TASKS, TasksOrgBridgeImpl.PERM_WRITE_TASKS)) },
                    modifier = Modifier.fillMaxWidth().testTag("tasks_grant_perm_btn"),
                ) {
                    Text("Grant Tasks.org Permissions")
                }
            } else {
                HabitatMorphButton(
                    actionId = HabitatActionId.SYNC_REFRESH,
                    onClick = onPullLive,
                    enabled = !importing && (report?.readPermissionGranted == true),
                    busy = importing,
                    modifier = Modifier.fillMaxWidth().testTag("tasks_pull_live_btn"),
                ) {
                    Text("Pull Live from Tasks.org")
                }
            }

            HabitatMorphButton(
                actionId = HabitatActionId.IMPORT_TASKS,
                outlined = true,
                onClick = { jsonPicker.launch(arrayOf("application/json", "text/plain", "*/*")) },
                enabled = !importing,
                modifier = Modifier.fillMaxWidth().testTag("tasks_pick_json_btn"),
            ) {
                Text("Import Tasks.org .json Backup")
            }

            preview?.let { p ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${p.tasks.size} tasks ready across ${p.listNames.size} list(s)", style = MaterialTheme.typography.titleSmall)
                        Text("Lists: ${p.listNames.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                        Text("${p.duplicateCount} duplicates will be skipped · ${p.skippedEmptyCount} empty ignored", style = MaterialTheme.typography.labelSmall)
                        HabitatMorphButton(
                            actionId = HabitatActionId.IMPORT_TASKS,
                            onClick = onConfirmJsonImport,
                            modifier = Modifier.fillMaxWidth().testTag("tasks_confirm_json_import"),
                        ) {
                            Text("Import ${(p.tasks.size - p.duplicateCount).coerceAtLeast(0)} New Tasks")
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}
