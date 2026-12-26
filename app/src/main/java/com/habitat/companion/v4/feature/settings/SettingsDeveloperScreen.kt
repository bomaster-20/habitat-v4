package com.habitat.companion.v4.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.components.HabitatSurfaceCard
import com.habitat.companion.v4.core.domain.model.AppSettings
import com.habitat.companion.v4.core.domain.model.ModuleId
import com.habitat.companion.v4.core.domain.model.ModuleRegistry

/**
 * Developer & Roadmap sub-screen: ModuleRegistry toggles and honest upcoming slice roadmap.
 */
@Composable
internal fun SettingsDeveloperScreen(
    settings: AppSettings,
    onToggleModule: (ModuleId, Boolean) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        HabitatSurfaceCard(useContainerHigh = true) {
            Text("Module Registry", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "Single source of truth for vertical slices. Toggle active modules below.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            ModuleRegistry.all.forEachIndexed { idx, spec ->
                if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${spec.title} (${spec.sliceLabel})", style = MaterialTheme.typography.bodyMedium)
                        Text(spec.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = spec.id in settings.enabledModules,
                        onCheckedChange = { onToggleModule(spec.id, it) },
                        modifier = Modifier.testTag("setting_module_${spec.id.name.lowercase()}"),
                    )
                }
            }
        }

        HabitatSurfaceCard {
            Text("Upcoming Roadmap", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            RoadmapRow("Slice 4 • Calendar", "Big events only (exams, labs, lectures, breaks) + .ics/.csv/.json import.")
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            RoadmapRow("Slice 5 • AnkiDroid", "Nested :: deck accordion via READ_WRITE_DATABASE.")
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            RoadmapRow("Slice 6 • Finance & Health", "Optional local Egypt finance alert parser & Health Connect.")
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            RoadmapRow("Bonus • Lean RPG", "Cosmetic XP, streaks & pixel module (never bypasses Time Bank caps).")
        }
    }
}

@Composable
private fun RoadmapRow(title: String, detail: String) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Spacer(Modifier.height(4.dp))
        Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(4.dp))
    }
}
