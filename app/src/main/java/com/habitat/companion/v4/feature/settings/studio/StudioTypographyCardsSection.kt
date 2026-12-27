package com.habitat.companion.v4.feature.settings.studio

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.domain.model.HabitatCornerStyle
import com.habitat.companion.v4.core.domain.model.HabitatDensity
import com.habitat.companion.v4.core.domain.model.HabitatFontPairing
import com.habitat.companion.v4.core.domain.model.HabitatThemeConfig
import com.habitat.companion.v4.core.domain.model.HeroCardPreset
import java.io.File

/** Section 3 · Typography & Card Style: 6 real bundled .ttf fonts, SAF import, Hero Preset & Shape/Density. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StudioTypographyCardsSection(
    config: HabitatThemeConfig,
    onFontPairing: (HabitatFontPairing) -> Unit,
    onTextScale: (Float) -> Unit,
    onLetterSpacing: (Float) -> Unit,
    onBoldHeadings: (Boolean) -> Unit,
    onHighContrastText: (Boolean) -> Unit,
    onCustomFontPath: (String?) -> Unit,
    onHeroCardPreset: (HeroCardPreset) -> Unit,
    onCornerStyle: (HabitatCornerStyle) -> Unit,
    onDensity: (HabitatDensity) -> Unit,
    onReset: () -> Unit,
) {
    val context = LocalContext.current
    val fontPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            val dest = File(context.filesDir, "custom_fonts/user_font.ttf").apply { parentFile?.mkdirs() }
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { input -> dest.outputStream().use { input.copyTo(it) } }
                if (dest.exists() && dest.length() > 0L) onCustomFontPath(dest.absolutePath)
            }
        }
    }

    StudioAccordionSection(
        title = "3 · Typography & Card Style",
        subtitle = "${config.fontPairing.label} · ${config.heroCardPreset.label}",
        testTag = "studio_sec_typography",
        onResetSection = onReset,
    ) {
        Text("Bundled Open-Source Pairings (6 Real TTF)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
        Text(config.fontPairing.tagline, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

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
                    Text("Reset Font", maxLines = 1, softWrap = false)
                }
            }
        }

        StudioSliderRow("Text Scale", "${(config.textScale * 100).toInt()}%", config.textScale, 0.85f..1.30f, onTextScale)
        StudioSliderRow("Letter Spacing", "${"%.2f".format(config.letterSpacingDelta)}em", config.letterSpacingDelta, -0.04f..0.12f, onLetterSpacing)
        StudioSwitchRow("Bold Headings", "Elevate headline weight across screens", config.boldHeadings, onBoldHeadings)
        StudioSwitchRow("Contrast Floor (4.5:1 / 7:1)", "Boost text ink contrast floor to WCAG AAA", config.highContrastText, onHighContrastText)

        Text("Home Hero Card Preset (Studio only)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HeroCardPreset.entries.forEach { preset ->
                FilterChip(
                    selected = config.heroCardPreset == preset,
                    onClick = { onHeroCardPreset(preset) },
                    label = { Text(preset.label, maxLines = 1, softWrap = false) },
                    modifier = Modifier.testTag("studio_hero_${preset.name.lowercase()}"),
                )
            }
        }
        Text(config.heroCardPreset.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Text("Corner Shape & Density", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HabitatCornerStyle.entries.forEach { style ->
                FilterChip(selected = config.cornerStyle == style, onClick = { onCornerStyle(style) }, label = { Text(style.label, maxLines = 1, softWrap = false) })
            }
            HabitatDensity.entries.forEach { d ->
                FilterChip(selected = config.density == d, onClick = { onDensity(d) }, label = { Text(d.label, maxLines = 1, softWrap = false) })
            }
        }
    }
}
