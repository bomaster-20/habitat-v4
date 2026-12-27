package com.habitat.companion.v4.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.components.HabitatSurfaceCard
import com.habitat.companion.v4.core.domain.model.SpeechLanguageMode

/** Settings -> Features route: Ledger tab visibility, Voice Yap defaults, modules & roadmap. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SettingsFeaturesRoute(
    state: SettingsUiState,
    viewModel: SettingsViewModel,
) {
    val s = state.settings
    HabitatSurfaceCard(useContainerHigh = true) {
        Text("Navigation & Shell", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Show Ledger tab (default hidden)", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Switch(
                checked = s.themeConfig.showLedgerTab,
                onCheckedChange = viewModel.studio::setShowLedgerTab,
                modifier = Modifier.testTag("features_show_ledger_switch"),
            )
        }
        Text(
            "Ledger remains accessible anytime from Home -> History or Bum Time sheet.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    HabitatSurfaceCard {
        Text("Voice Yap Defaults", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SpeechLanguageMode.entries.forEach { mode ->
                FilterChip(
                    selected = s.speechLanguageMode == mode,
                    onClick = { viewModel.modules.setSpeechLanguageMode(mode) },
                    label = { Text(mode.label, maxLines = 1, softWrap = false) },
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Auto-restart after pauses", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Switch(checked = s.speechAutoRestart, onCheckedChange = viewModel.modules::setSpeechAutoRestart)
        }
    }

    SettingsDeveloperScreen(s, viewModel::setModuleEnabled)
}
