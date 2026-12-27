package com.habitat.companion.v4.feature.settings.studio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.R
import com.habitat.companion.v4.core.design.motion.rememberHabitatHaptics
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.domain.event.HabitatDomainEventBus
import com.habitat.companion.v4.core.domain.icon.HabitatAppIconId
import com.habitat.companion.v4.core.domain.util.HabitatResult
import com.habitat.companion.v4.integration.icon.AppIconSwitcher
import kotlinx.coroutines.launch

/** Round 2: 9 Minimal-Geometric Adaptive Launcher Icons picker (enable-first / disable-old-8-second). */
@Composable
internal fun StudioAppIconSection(
    selectedIconId: String,
    onIconSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = rememberHabitatHaptics()
    val tokens = LocalHabitatDesignTokens.current
    val cs = MaterialTheme.colorScheme
    val switcher = remember(context) { AppIconSwitcher(context, HabitatDomainEventBus()) }
    var statusNotice by remember { mutableStateOf<String?>(null) }
    val active = HabitatAppIconId.fromAliasOrDefault(selectedIconId)
    val rows = remember { HabitatAppIconId.entries.chunked(3) }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("App Launcher Icon (9 Marks)", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
        Text(
            "Android swaps launcher aliases safely (enable target first, disable old 8 second). Includes Android 13+ monochrome.",
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant,
        )
        rows.forEach { rowItems ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                rowItems.forEach { icon ->
                    val isSelected = icon == active
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                haptics.milestone()
                                onIconSelected(icon.name)
                                scope.launch {
                                    statusNotice = when (val res = switcher.applyIcon(icon)) {
                                        is HabitatResult.Ok -> "Switched launcher icon to ${icon.label}. Home screen updates shortly."
                                        else -> res.userMessage()
                                    }
                                }
                            }
                            .testTag("studio_icon_${icon.name.lowercase()}"),
                        shape = RoundedCornerShape(18.dp),
                        color = if (isSelected) cs.primaryContainer.copy(alpha = 0.72f) else cs.surfaceContainerLow,
                        border = BorderStroke(if (isSelected) 2.dp else tokens.hairlineWidth, if (isSelected) cs.primary else cs.outlineVariant),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(16.dp)),
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.ic_launcher_bg_habitat),
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                Image(
                                    painter = painterResource(foregroundResFor(icon)),
                                    contentDescription = icon.label,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            Text(
                                icon.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium),
                                color = if (isSelected) cs.onPrimaryContainer else cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }
        statusNotice?.let { msg ->
            Text(msg, style = MaterialTheme.typography.bodySmall, color = cs.primary)
        }
    }
}

private fun foregroundResFor(icon: HabitatAppIconId): Int = when (icon) {
    HabitatAppIconId.H_MATRIX -> R.drawable.ic_launcher_fg_h_matrix
    HabitatAppIconId.SPLIT_PILLAR -> R.drawable.ic_launcher_fg_split_pillar
    HabitatAppIconId.PULSE_NODE -> R.drawable.ic_launcher_fg_pulse_node
    HabitatAppIconId.HORIZON_GATE -> R.drawable.ic_launcher_fg_horizon_gate
    HabitatAppIconId.ORBIT_CROSS -> R.drawable.ic_launcher_fg_orbit_cross
    HabitatAppIconId.FOLDED_TILE -> R.drawable.ic_launcher_fg_folded_tile
    HabitatAppIconId.STACKED_STRATA -> R.drawable.ic_launcher_fg_stacked_strata
    HabitatAppIconId.HEX_DIAL -> R.drawable.ic_launcher_fg_hex_dial
    HabitatAppIconId.BEACON_GRID -> R.drawable.ic_launcher_fg_beacon_grid
}
