package com.habitat.companion.v4.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.meta.AppDbMeta
import com.habitat.companion.v4.core.domain.model.AppSettings

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SettingsTasksCard(
    settings: AppSettings,
    onTasksOrgSyncChanged: (Boolean) -> Unit,
    onVoiceAiRefineChanged: (Boolean) -> Unit,
    onRequestSubtaskPayoutEnabled: (Boolean) -> Unit,
    onRequestSubtaskPayoutMinutes: (Int) -> Unit,
) {
    HabitatSurfaceCard {
        Text("Tasks & Voice Dump", style = MaterialTheme.typography.titleMedium)
        Text(
            text = "Local-first in ${AppDbMeta.DB_NAME} (${AppDbMeta.SCHEMA_LABEL}). Voice Yap uses in-app SpeechRecognizer (zero audio stored).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TaskSettingToggleRow(
            title = "Tasks.org ContentProvider bridge",
            subtitle = "Optional push when Tasks.org is installed and grants access.",
            checked = settings.tasksOrgSyncEnabled,
            tag = "settings_tasks_org_sync",
            onCheckedChange = onTasksOrgSyncChanged,
        )
        TaskSettingToggleRow(
            title = "Gemini voice/text dump refine",
            subtitle = "Optional BYOK polish for title, category, tags & steps.",
            checked = settings.voiceAiRefineEnabled,
            tag = "settings_voice_ai_refine",
            onCheckedChange = onVoiceAiRefineChanged,
        )
        TaskSettingToggleRow(
            title = "Subtask micro-payouts",
            subtitle = "OFF by default. Enabling or raising requires friction confirmation.",
            checked = settings.subtaskMicroPayoutEnabled,
            tag = "settings_subtask_payout_toggle",
            onCheckedChange = onRequestSubtaskPayoutEnabled,
        )
        if (settings.subtaskMicroPayoutEnabled) {
            Text(
                text = "Minutes per subtask (${settings.subtaskMicroPayoutMinutes}m • unique idempotent credit)",
                style = MaterialTheme.typography.labelMedium.tabular(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1, 2, 3, 5).forEach { mins ->
                    FilterChip(
                        selected = settings.subtaskMicroPayoutMinutes == mins,
                        onClick = { onRequestSubtaskPayoutMinutes(mins) },
                        modifier = Modifier.testTag("settings_subtask_payout_${mins}m"),
                        label = { Text("+${mins}m", style = MaterialTheme.typography.labelLarge.tabular()) },
                    )
                }
            }
        }
    }
}

@Composable
private fun TaskSettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag),
        )
    }
}
