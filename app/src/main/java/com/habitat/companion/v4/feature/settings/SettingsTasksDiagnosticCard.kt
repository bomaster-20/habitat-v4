package com.habitat.companion.v4.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.components.HabitatSurfaceCard
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.tasks.TasksOrgDiagnostic

/**
 * Live diagnostic strip for Tasks.org overdue import bridge inside Settings -> Integrations.
 * Surfaces exact installed/authority/permission/row counts and any last error — zero silent empties.
 */
@Composable
fun SettingsTasksDiagnosticCard(
    diagnostic: TasksOrgDiagnostic,
    isSyncing: Boolean,
    onForceReimport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    HabitatSurfaceCard(modifier = modifier.fillMaxWidth().testTag("tasks_diagnostic_card")) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Tasks.org Import Diagnostics", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
            DiagnosticRow("Installed", if (diagnostic.installed) "Yes" else "No")
            DiagnosticRow("Authority", diagnostic.resolvedAuthority ?: "None resolved")
            DiagnosticRow("READ_TASKS Permission", if (diagnostic.permissionGranted) "Granted" else "Missing")
            DiagnosticRow("Raw / Open / Overdue / Imported", "${diagnostic.rawRows} / ${diagnostic.openRows} / ${diagnostic.overdueRows} / ${diagnostic.importedRows}")
            diagnostic.lastError?.takeIf { it.isNotBlank() }?.let { err ->
                Text("Last error: $err", style = MaterialTheme.typography.bodySmall, color = cs.error)
            }
            Button(
                onClick = onForceReimport,
                enabled = !isSyncing,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().testTag("tasks_force_reimport_btn"),
            ) {
                Text(if (isSyncing) "Re-importing…" else "Force Re-Import Now", maxLines = 1, softWrap = false)
            }
        }
    }
}

@Composable
private fun DiagnosticRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold).tabular(), color = MaterialTheme.colorScheme.onSurface)
    }
}
