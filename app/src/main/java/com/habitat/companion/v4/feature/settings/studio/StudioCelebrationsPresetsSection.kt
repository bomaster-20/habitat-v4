package com.habitat.companion.v4.feature.settings.studio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import com.habitat.companion.v4.core.design.expressive.HabitatLiquidButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.components.LocalFrictionGate
import com.habitat.companion.v4.core.domain.copy.HabitatPersonality
import com.habitat.companion.v4.core.domain.friction.FrictionRuleRegistry
import com.habitat.companion.v4.core.domain.model.AppSettings
import com.habitat.companion.v4.core.domain.model.CelebrationStyle
import com.habitat.companion.v4.core.domain.model.HabitatThemeConfig
import com.habitat.companion.v4.core.domain.model.TaskCelebrationMode
import com.habitat.companion.v4.core.domain.model.ThemeVibeSnapshot

/** Section 6 · Celebrations (honest tiered), Collapse Delay, Personality, Vibe Snapshots & Guarded Reset. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StudioCelebrationsPresetsSection(
    settings: AppSettings,
    onTaskCelebrationMode: (TaskCelebrationMode) -> Unit,
    onCelebrationStyle: (CelebrationStyle) -> Unit,
    onCollapseDelayMs: (Int) -> Unit,
    onPreviewCardPop: () -> Unit,
    onPreviewKineticBurst: () -> Unit,
    onPersonality: (HabitatPersonality) -> Unit,
    onPlayfulVibesEnabled: (Boolean) -> Unit,
    onSaveSnapshot: (String) -> Unit,
    onApplySnapshot: (ThemeVibeSnapshot) -> Unit,
    onDeleteSnapshot: (String) -> Unit,
    onExportVibeCode: () -> String,
    onImportVibeCode: (String) -> Unit,
    onResetSection: () -> Unit,
    onResetAll: () -> Unit,
) {
    val config = settings.themeConfig
    val gate = LocalFrictionGate.current
    val clipboard = LocalClipboardManager.current
    var snapName by remember { mutableStateOf("") }
    var vibeJson by remember { mutableStateOf("") }
    val cs = MaterialTheme.colorScheme

    StudioAccordionSection(
        title = "6 · Celebrations, Personality & Presets",
        subtitle = "${config.celebrationStyle.label} · ${config.taskCollapseDelayMs}ms · ${settings.personality.label}",
        testTag = "studio_sec_celebrations",
        frictionRuleId = FrictionRuleRegistry.DESTRUCTIVE_WIPE,
        onResetSection = onResetSection,
    ) {
        Text("Tier 1 · Simple Tasks (Localized)", style = MaterialTheme.typography.labelMedium, color = cs.primary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TaskCelebrationMode.entries.forEach { mode ->
                FilterChip(selected = config.taskCelebrationMode == mode, onClick = { onTaskCelebrationMode(mode) }, label = { Text(mode.label, maxLines = 1, softWrap = false) })
            }
        }
        Text("Tier 2 · Proofs, Focus & Frog (Full-Screen)", style = MaterialTheme.typography.labelMedium, color = cs.primary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CelebrationStyle.entries.forEach { style ->
                FilterChip(selected = config.celebrationStyle == style, onClick = { onCelebrationStyle(style) }, label = { Text(style.label, maxLines = 1, softWrap = false) })
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HabitatLiquidButton(onClick = onPreviewCardPop, outlined = true, modifier = Modifier.weight(1f).testTag("studio_preview_card_pop")) {
                Text("Preview Card Pop", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
            HabitatLiquidButton(onClick = onPreviewKineticBurst, modifier = Modifier.weight(1f).testTag("studio_preview_celebration")) {
                Text("Preview Burst", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
        }
        Text("Task Collapse Delay", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HabitatThemeConfig.SUPPORTED_COLLAPSE_DELAYS.forEach { ms ->
                FilterChip(selected = config.taskCollapseDelayMs == ms, onClick = { onCollapseDelayMs(ms) }, label = { Text(if (ms == 0) "Instant" else "${ms}ms", maxLines = 1, softWrap = false) })
            }
        }

        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))
        Text("Copy Personality (4)", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HabitatPersonality.entries.forEach { tone ->
                FilterChip(selected = settings.personality == tone, onClick = { onPersonality(tone) }, label = { Text(tone.label, maxLines = 1, softWrap = false) })
            }
        }
        StudioSwitchRow(
            title = "Playful Vibes & Easter Eggs",
            subtitle = "Zero-cheat roasts, empty-board quips, late-night notes & hidden taps",
            checked = config.playfulVibesEnabled,
            onCheckedChange = onPlayfulVibesEnabled,
            testTag = "studio_playful_vibes_toggle",
        )

        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))
        Text("Saved Vibe Snapshots (${config.vibeSnapshots.size}/${HabitatThemeConfig.MAX_VIBE_SNAPSHOTS})", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = snapName, onValueChange = { snapName = it }, placeholder = { Text("Snapshot name") }, singleLine = true, modifier = Modifier.weight(1f))
            HabitatLiquidButton(onClick = { onSaveSnapshot(snapName); snapName = "" }) { Text("Save", maxLines = 1, softWrap = false) }
        }
        config.vibeSnapshots.forEach { snap ->
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                HabitatLiquidButton(onClick = { onApplySnapshot(snap) }, outlined = true, modifier = Modifier.weight(1f)) {
                    Text(snap.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = { onDeleteSnapshot(snap.id) }) { Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete snapshot") }
            }
        }
        OutlinedTextField(value = vibeJson, onValueChange = { vibeJson = it }, placeholder = { Text("Paste Vibe Code JSON...") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HabitatLiquidButton(onClick = { val c = onExportVibeCode(); vibeJson = c; clipboard.setText(AnnotatedString(c)) }, outlined = true, modifier = Modifier.weight(1f)) { Text("Copy Code", maxLines = 1, softWrap = false) }
            HabitatLiquidButton(onClick = { onImportVibeCode(vibeJson) }, enabled = vibeJson.isNotBlank(), modifier = Modifier.weight(1f)) { Text("Import Code", maxLines = 1, softWrap = false) }
        }
        HabitatLiquidButton(
            onClick = {
                if (gate != null) {
                    gate.requestAlways(FrictionRuleRegistry.DESTRUCTIVE_WIPE, "Reset all Studio vibes?", config.fontPairing.label, "Defaults", "Restores palette, typography, backdrop, motion & haptics (keeps snapshots).", onResetAll)
                } else onResetAll()
            },
            modifier = Modifier.fillMaxWidth().testTag("studio_reset_all_btn"),
        ) {
            Text("Reset Full Studio (30s Guarded)", maxLines = 1, softWrap = false)
        }
    }
}
