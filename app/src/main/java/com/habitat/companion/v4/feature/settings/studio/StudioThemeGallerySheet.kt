package com.habitat.companion.v4.feature.settings.studio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.habitat.companion.v4.core.design.motion.rememberHabitatHaptics
import com.habitat.companion.v4.core.design.theme.HabitatPalette
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.domain.model.HabitatThemeConfig
import com.habitat.companion.v4.core.domain.theme.CuratedThemeSpec
import com.habitat.companion.v4.core.domain.theme.HabitatSeedPaletteGenerator

private val GALLERY_FILTERS = listOf("All", "Light", "Dark", "Paper", "AMOLED", "Vibrant", "Editorial")

/** V2 THEME GALLERY modal sheet with AA typography cards, 2 swatch dots & 2-col phone / 3-col tablet grid. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StudioThemeGallerySheet(
    config: HabitatThemeConfig,
    onSelectTheme: (CuratedThemeSpec) -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val haptics = rememberHabitatHaptics()
    var search by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf("All") }

    val filtered = remember(search, activeFilter) {
        val q = search.trim().lowercase()
        HabitatSeedPaletteGenerator.curatedThemes.filter { spec ->
            val matchFilter = activeFilter == "All" || spec.tags.any { it.equals(activeFilter, ignoreCase = true) }
            val matchQuery = q.isEmpty() ||
                spec.label.lowercase().contains(q) ||
                spec.description.lowercase().contains(q) ||
                spec.fontPairing.label.lowercase().contains(q)
            matchFilter && matchQuery
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = cs.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("THEME GALLERY · 24 VIBES", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search mood, font, or palette...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().testTag("theme_gallery_search"),
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                GALLERY_FILTERS.forEach { tag ->
                    FilterChip(
                        selected = activeFilter == tag,
                        onClick = { haptics.click(); activeFilter = tag },
                        label = { Text(tag, maxLines = 1, softWrap = false) },
                        modifier = Modifier.testTag("theme_gallery_filter_${tag.lowercase()}"),
                    )
                }
            }
            BoxWithConstraints(modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp)) {
                val cols = if (maxWidth >= 560.dp) 3 else 2
                LazyVerticalGrid(
                    columns = GridCells.Fixed(cols),
                    contentPadding = PaddingValues(bottom = 28.dp, top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(filtered, key = { it.id }) { spec ->
                        GalleryThemeCard(
                            spec = spec,
                            selected = config.customSeedHex.equals(spec.seedHex, ignoreCase = true),
                            onClick = {
                                haptics.cardTouch()
                                onSelectTheme(spec)
                                onDismiss()
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GalleryThemeCard(
    spec: CuratedThemeSpec,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val tokens = LocalHabitatDesignTokens.current
    val cs = MaterialTheme.colorScheme
    val primaryDot = HabitatPalette.swatchForHex(spec.seedHex)
    val secondaryDot = HabitatPalette.swatchForHex(spec.secondaryHex)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("studio_vibe_${spec.id}"),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) cs.primaryContainer.copy(alpha = 0.72f) else cs.surfaceContainerHigh,
        border = BorderStroke(if (selected) 2.dp else tokens.hairlineWidth, if (selected) cs.primary else cs.outlineVariant.copy(alpha = 0.7f)),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Aa",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = primaryDot,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.size(12.dp).clip(CircleShape).background(primaryDot))
                    Box(Modifier.size(12.dp).clip(CircleShape).background(secondaryDot))
                }
            }
            Text(
                spec.label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = cs.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                spec.fontPairing.label,
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
