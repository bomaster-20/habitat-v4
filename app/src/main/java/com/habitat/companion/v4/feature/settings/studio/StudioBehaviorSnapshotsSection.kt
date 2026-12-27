package com.habitat.companion.v4.feature.settings.studio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import com.habitat.companion.v4.core.domain.model.HabitatThemeConfig
import com.habitat.companion.v4.core.domain.model.SpeechLanguageMode
import com.habitat.companion.v4.core.domain.model.ThemeVibeSnapshot

/** Sections 10..14: Focus Dial, Voice Yap, Personalities, Vibe Snapshots + JSON Code, and Guarded Reset. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StudioBehaviorSnapshotsSection(
    settings: AppSettings,
    onDialCap: (Int) -> Unit,
    onDialTick: (Int) -> Unit,
    onSpeechLang: (SpeechLanguageMode) -> Unit,
    onSpeechAutoRestart: (Boolean) -> Unit,
    onPersonality: (HabitatPersonality) -> Unit,
    onSaveSnapshot: (String) -> Unit,
    onApplySnapshot: (ThemeVibeSnapshot) -> Unit,
    onDeleteSnapshot: (String) -> Unit,
    onExportVibeCode: () -> String,
    onImportVibeCode: (String) -> Unit,
    onResetTypography: () -> Unit,
    onResetAll: () -> Unit,
) {
    val gate = LocalFrictionGate.current
    val clipboard = LocalClipboardManager.current
    var snapName by remember { mutableStateOf("") }
    var vibeJson by remember { mutableStateOf("") }

    StudioAccordionSection(
        title = "10 · Focus Dial Cap & Ticks",
        subtitle = "Max ${settings.dialCapMinutes}m · Snap ${settings.dialTickStepMinutes}m",
        testTag = "studio_sec_dial",
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HabitatThemeConfig.SUPPORTED_DIAL_CAPS.forEach { cap ->
                FilterChip(
                    selected = settings.dialCapMinutes == cap,
                    onClick = { onDialCap(cap) },
                    label = { Text("${cap}m cap", maxLines = 1, softWrap = false) },
                )
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HabitatThemeConfig.SUPPORTED_TICK_STEPS.forEach { step ->
                FilterChip(
                    selected = settings.dialTickStepMinutes == step,
                    onClick = { onDialTick(step) },
                    label = { Text("${step}m step", maxLines = 1, softWrap = false) },
                )
            }
        }
    }

    StudioAccordionSection(
        title = "11 · Voice Yap Preferences",
        subtitle = "${settings.speechLanguageMode.label} · Auto-restart ${if (settings.speechAutoRestart) "ON" else "OFF"}",
        testTag = "studio_sec_yap",
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SpeechLanguageMode.entries.forEach { mode ->
                FilterChip(
                    selected = settings.speechLanguageMode == mode,
                    onClick = { onSpeechLang(mode) },
                    label = { Text(mode.label, maxLines = 1, softWrap = false) },
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Auto-restart after pauses", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = settings.speechAutoRestart, onCheckedChange = onSpeechAutoRestart)
        }
    }

    StudioAccordionSection(
        title = "12 · Copy Personality (4)",
        subtitle = "${settings.personality.label} — ${settings.personality.summary}",
        testTag = "studio_sec_personality",
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HabitatPersonality.entries.forEach { tone ->
                FilterChip(
                    selected = settings.personality == tone,
                    onClick = { onPersonality(tone) },
                    label = { Text(tone.label, maxLines = 1, softWrap = false) },
                )
            }
        }
    }

    StudioAccordionSection(
        title = "13 · Vibe Snapshots & JSON Code",
        subtitle = "${settings.themeConfig.vibeSnapshots.size}/${HabitatThemeConfig.MAX_VIBE_SNAPSHOTS} saved",
        testTag = "studio_sec_snapshots",
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = snapName,
                onValueChange = { snapName = it },
                placeholder = { Text("Snapshot name") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            Button(onClick = { onSaveSnapshot(snapName); snapName = "" }, shape = CircleShape) {
                Text("Save", maxLines = 1, softWrap = false)
            }
        }
        settings.themeConfig.vibeSnapshots.forEach { snap ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = { onApplySnapshot(snap) }, modifier = Modifier.weight(1f)) {
                    Text(snap.name, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = { onDeleteSnapshot(snap.id) }) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete snapshot")
                }
            }
        }
        OutlinedTextField(
            value = vibeJson,
            onValueChange = { vibeJson = it },
            placeholder = { Text("Paste Vibe Code JSON here...") },
            maxLines = 3,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    val code = onExportVibeCode()
                    vibeJson = code
                    clipboard.setText(AnnotatedString(code))
                },
                modifier = Modifier.weight(1f),
            ) {
                Text("Copy Code", maxLines = 1, softWrap = false)
            }
            Button(onClick = { onImportVibeCode(vibeJson) }, enabled = vibeJson.isNotBlank(), modifier = Modifier.weight(1f)) {
                Text("Import Code", maxLines = 1, softWrap = false)
            }
        }
    }

    StudioAccordionSection(
        title = "14 · Reset Studio",
        subtitle = "Per-section or full reset (30s guarded)",
        testTag = "studio_sec_reset",
        frictionRuleId = FrictionRuleRegistry.DESTRUCTIVE_WIPE,
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onResetTypography, modifier = Modifier.weight(1f)) {
                Text("Reset Type", maxLines = 1, softWrap = false)
            }
            Button(
                onClick = {
                    if (gate != null) {
                        gate.requestAlways(
                            ruleId = FrictionRuleRegistry.DESTRUCTIVE_WIPE,
                            title = "Reset all Studio vibes?",
                            beforeValue = settings.themeConfig.fontPairing.label,
                            afterValue = "Defaults",
                            rationale = "Restores default palette, typography, backdrop, and motion settings (keeps snapshots).",
                            onConfirm = onResetAll,
                        )
                    } else onResetAll()
                },
                modifier = Modifier.weight(1f).testTag("studio_reset_all_btn"),
            ) {
                Text("Reset All", maxLines = 1, softWrap = false)
            }
        }
    }
}
