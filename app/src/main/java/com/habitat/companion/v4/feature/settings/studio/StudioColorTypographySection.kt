package com.habitat.companion.v4.feature.settings.studio

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.model.HabitatBaseMode
import com.habitat.companion.v4.core.domain.model.HabitatCornerStyle
import com.habitat.companion.v4.core.domain.model.HabitatDensity
import com.habitat.companion.v4.core.domain.model.HabitatFontPairing
import com.habitat.companion.v4.core.domain.model.HabitatThemeConfig
import com.habitat.companion.v4.core.domain.model.HarmonyStyle
import com.habitat.companion.v4.core.domain.theme.HabitatSeedPaletteGenerator
import com.habitat.companion.v4.feature.settings.HsvColorWheel
import java.io.File

/** Sections 2 & 3: Base Mode, Color Harmony & Seed Wheel; Typography (8 pairings + SAF .ttf/.otf + contrast). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StudioColorTypographySection(
    config: HabitatThemeConfig,
    onBaseMode: (HabitatBaseMode) -> Unit,
    onHarmony: (HarmonyStyle) -> Unit,
    onSeedHex: (String) -> Unit,
    onCornerStyle: (HabitatCornerStyle) -> Unit,
    onDensity: (HabitatDensity) -> Unit,
    onFontPairing: (HabitatFontPairing) -> Unit,
    onTextScale: (Float) -> Unit,
    onLetterSpacing: (Float) -> Unit,
    onBoldHeadings: (Boolean) -> Unit,
    onHighContrastText: (Boolean) -> Unit,
    onCustomFontPath: (String?) -> Unit,
) {
    val context = LocalContext.current
    val activeHex = config.customSeedHex ?: HabitatSeedPaletteGenerator.presetSeedHex(config.presetId)
    val fontPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val dest = File(context.filesDir, "custom_fonts/user_font.ttf").apply { parentFile?.mkdirs() }
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { out -> input.copyTo(out) }
                }
                if (dest.exists() && dest.length() > 0L) onCustomFontPath(dest.absolutePath)
            }
        }
    }

    StudioAccordionSection(
        title = "2 · Base Mode, Harmony & Seed",
        subtitle = "${config.baseMode.label} · ${config.harmonyStyle.label} · $activeHex",
        testTag = "studio_sec_color",
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HabitatBaseMode.entries.forEach { mode ->
                FilterChip(
                    selected = config.baseMode == mode,
                    onClick = { onBaseMode(mode) },
                    label = { Text(mode.label, maxLines = 1, softWrap = false) },
                )
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HarmonyStyle.entries.forEach { style ->
                FilterChip(
                    selected = config.harmonyStyle == style,
                    onClick = { onHarmony(style) },
                    label = { Text(style.label, maxLines = 1, softWrap = false) },
                )
            }
        }
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            HsvColorWheel(
                seedHex = activeHex,
                enabled = !config.themeLocked,
                onPickHex = onSeedHex,
                modifier = Modifier.size(164.dp),
            )
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HabitatCornerStyle.entries.forEach { style ->
                FilterChip(
                    selected = config.cornerStyle == style,
                    onClick = { onCornerStyle(style) },
                    label = { Text(style.label, maxLines = 1, softWrap = false) },
                )
            }
            HabitatDensity.entries.forEach { d ->
                FilterChip(
                    selected = config.density == d,
                    onClick = { onDensity(d) },
                    label = { Text(d.label, maxLines = 1, softWrap = false) },
                )
            }
        }
    }

    StudioAccordionSection(
        title = "3 · Typography (8 Pairings + Font)",
        subtitle = "${config.fontPairing.label} · ${(config.textScale * 100).toInt()}% scale",
        testTag = "studio_sec_typography",
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HabitatFontPairing.entries.forEach { pairing ->
                FilterChip(
                    selected = config.fontPairing == pairing,
                    onClick = { onFontPairing(pairing) },
                    label = { Text(pairing.label, maxLines = 1, softWrap = false) },
                    modifier = Modifier.testTag("studio_font_${pairing.name.lowercase()}"),
                )
            }
        }
        Text("Text Scale: ${(config.textScale * 100).toInt()}%", style = MaterialTheme.typography.labelLarge.tabular())
        Slider(value = config.textScale, onValueChange = onTextScale, valueRange = 0.85f..1.30f)
        Text("Letter Spacing: ${"%.2f".format(config.letterSpacingDelta)}em", style = MaterialTheme.typography.labelLarge.tabular())
        Slider(value = config.letterSpacingDelta, onValueChange = onLetterSpacing, valueRange = -0.04f..0.12f)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Bold Headings", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = config.boldHeadings, onCheckedChange = onBoldHeadings)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("High-Contrast Text (WCAG AAA)", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = config.highContrastText, onCheckedChange = onHighContrastText)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { fontPicker.launch(arrayOf("font/ttf", "font/otf", "application/octet-stream")) },
                shape = CircleShape,
                modifier = Modifier.weight(1f).testTag("studio_import_font_btn"),
            ) {
                Text("Import .ttf/.otf", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
            if (config.customFontPath != null) {
                OutlinedButton(onClick = { onCustomFontPath(null) }, shape = CircleShape) {
                    Text("Clear Font", maxLines = 1, softWrap = false)
                }
            }
        }
    }
}
