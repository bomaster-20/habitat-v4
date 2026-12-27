package com.habitat.companion.v4.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.components.HabitatFrictionBadge
import com.habitat.companion.v4.core.design.components.HabitatSurfaceCard
import com.habitat.companion.v4.core.design.expressive.HabitatLiquidButton
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.friction.FrictionRuleRegistry
import com.habitat.companion.v4.core.domain.model.AppSettings
import com.habitat.companion.v4.core.domain.timebank.BumTimeCategory

@Composable
internal fun SettingsDailyCapsCard(
    settings: AppSettings,
    onRequestCapChange: (BumTimeCategory, Int) -> Unit,
) {
    HabitatSurfaceCard {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Daily Earning Caps", style = MaterialTheme.typography.titleMedium)
            HabitatFrictionBadge(FrictionRuleRegistry.DAILY_CAP)
        }
        Text(
            text = "Prevents grinding one easy bucket. Raising a cap triggers the 30s countdown.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(6.dp))
        CapRow("Labs", settings.capLabsMinutes) { onRequestCapChange(BumTimeCategory.LABS, it) }
        CapRow("Lectures", settings.capLecturesMinutes) { onRequestCapChange(BumTimeCategory.LECTURES, it) }
        CapRow("Tasks", settings.capTasksMinutes) { onRequestCapChange(BumTimeCategory.TASKS, it) }
        CapRow("Anki", settings.capAnkiMinutes) { onRequestCapChange(BumTimeCategory.ANKI, it) }
    }
}

@Composable
private fun CapRow(label: String, value: Int, onChange: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HabitatLiquidButton(
                onClick = { onChange((value - 5).coerceIn(15, 240)) },
                enabled = value > 15,
                outlined = true,
                modifier = Modifier.testTag("setting_cap_${label.lowercase()}_minus"),
            ) { Text("−5", style = MaterialTheme.typography.labelLarge.tabular()) }
            Text("${value}m", style = MaterialTheme.typography.titleSmall.tabular())
            HabitatLiquidButton(
                onClick = { onChange((value + 5).coerceIn(15, 240)) },
                enabled = value < 240,
                tonal = true,
                modifier = Modifier.testTag("setting_cap_${label.lowercase()}_plus"),
            ) { Text("+5", style = MaterialTheme.typography.labelLarge.tabular()) }
        }
    }
}
