package com.habitat.companion.v4.feature.settings.studio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.theme.HabitatPalette
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.domain.model.HabitatColorScope
import com.habitat.companion.v4.core.domain.model.HabitatThemeConfig
import com.habitat.companion.v4.core.domain.theme.CuratedThemeSpec
import com.habitat.companion.v4.core.domain.theme.HabitatSeedPaletteGenerator

/** Section 1: 24-card 2x12 Full-Vibe Gallery with search, family filters, scope toggle, and undo. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StudioVibeGallerySection(
    config: HabitatThemeConfig,
    canUndo: Boolean,
    onApplyVibe: (CuratedThemeSpec) -> Unit,
    onColorScope: (HabitatColorScope) -> Unit,
    onReroll: () -> Unit,
    onUndo: () -> Unit,
    onToggleLock: () -> Unit,
) {
    val tokens = LocalHabitatDesignTokens.current
    var search by remember { mutableStateOf("") }
    var activeFamily by remember { mutableStateOf("All") }
    val families = remember {
        listOf("All") + HabitatSeedPaletteGenerator.curatedThemes.map { it.family }.distinct()
    }
    val filtered = remember(search, activeFamily) {
        val q = search.trim().lowercase()
        HabitatSeedPaletteGenerator.curatedThemes.filter { vibe ->
            (activeFamily == "All" || vibe.family.equals(activeFamily, ignoreCase = true)) &&
                (q.isEmpty() || vibe.label.lowercase().contains(q) || vibe.family.lowercase().contains(q))
        }
    }

    StudioAccordionSection(
        title = "1 · Full-Vibe Gallery (24)",
        subtitle = "Instant palette, font, corner & progress combos",
        testTag = "studio_sec_vibes",
    ) {
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("Search 24 vibes...") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("studio_vibe_search"),
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            families.forEach { fam ->
                FilterChip(
                    selected = activeFamily == fam,
                    onClick = { activeFamily = fam },
                    label = { Text(fam, maxLines = 1, softWrap = false) },
                )
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HabitatColorScope.entries.forEach { scope ->
                FilterChip(
                    selected = config.colorScope == scope,
                    onClick = { onColorScope(scope) },
                    label = { Text(scope.label, maxLines = 1, softWrap = false) },
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onReroll, enabled = !config.themeLocked, modifier = Modifier.weight(1f)) {
                Icon(Icons.Outlined.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                Text(" Reroll", maxLines = 1, softWrap = false)
            }
            OutlinedButton(onClick = onUndo, enabled = canUndo, modifier = Modifier.weight(1f)) {
                Icon(Icons.AutoMirrored.Outlined.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                Text(" Undo", maxLines = 1, softWrap = false)
            }
            OutlinedButton(onClick = onToggleLock, modifier = Modifier.weight(1f)) {
                Icon(if (config.themeLocked) Icons.Outlined.Lock else Icons.Outlined.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                Text(if (config.themeLocked) " Locked" else " Lock", maxLines = 1, softWrap = false)
            }
        }
        // 2-column Full-Vibe grid (2 x 12)
        filtered.chunked(2).forEach { pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { vibe ->
                    val selected = config.customSeedHex.equals(vibe.seedHex, ignoreCase = true)
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(MaterialTheme.shapes.small)
                            .clickable { onApplyVibe(vibe) }
                            .testTag("studio_vibe_${vibe.id}"),
                        shape = MaterialTheme.shapes.small,
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(if (selected) 1.5.dp else tokens.hairlineWidth, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(HabitatPalette.swatchForHex(vibe.seedHex)),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(vibe.label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(vibe.fontPairing.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                if (pair.size == 1) Box(modifier = Modifier.weight(1f))
            }
        }
    }
}
