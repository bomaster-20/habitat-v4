package com.habitat.companion.v4.feature.settings

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.BuildConfig
import com.habitat.companion.v4.core.design.components.HabitatSurfaceCard
import com.habitat.companion.v4.core.design.components.LocalHabitatUndo
import com.habitat.companion.v4.core.design.expressive.HabitatLiquidButton
import com.habitat.companion.v4.core.design.motion.rememberHabitatHaptics
import com.habitat.companion.v4.core.domain.meta.AppDbMeta

/** Extracted Setup & Help section reading dynamic BuildConfig.VERSION_NAME and AppDbMeta.SCHEMA_VERSION. */
@Composable
internal fun SettingsHelpSection(onOpenSetupWizard: () -> Unit) {
    val undo = LocalHabitatUndo.current
    val haptics = rememberHabitatHaptics()
    var secretTaps by remember { mutableIntStateOf(0) }
    var lastTapMs by remember { mutableLongStateOf(0L) }

    HabitatSurfaceCard(useContainerHigh = true) {
        Text("Guided Setup Wizard", style = MaterialTheme.typography.titleMedium)
        Text(
            "Inspect all live and upcoming Habitat nodes and run step-by-step checks.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        HabitatLiquidButton(onClick = onOpenSetupWizard, modifier = Modifier.fillMaxWidth().testTag("settings_open_wizard")) {
            Text("Open Setup Wizard", maxLines = 1, softWrap = false)
        }
    }
    HabitatSurfaceCard {
        Text("System Honesty & Privacy", style = MaterialTheme.typography.titleMedium)
        Text(
            "• API keys stay strictly inside AndroidKeyStore (excluded from backups).\n• No broad storage permissions, no privileged bridges, no package-list scanning.\n• Icon morphing is permanently active; only Reduced Motion / 0x scale snaps it.\n• ${AppDbMeta.DB_NAME} (${AppDbMeta.SCHEMA_LABEL}) preserves 1.json–6.json intact.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    HabitatSurfaceCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.small)
                .clickable {
                    val now = SystemClock.elapsedRealtime()
                    secretTaps = if (now - lastTapMs <= 1_800L && secretTaps < 7) secretTaps + 1 else 1
                    lastTapMs = now
                    haptics.tick()
                    if (secretTaps == 7) {
                        haptics.milestone()
                        undo?.showMessage("Habitat V4 v${BuildConfig.VERSION_NAME} — built for focused days.")
                    }
                }
                .padding(vertical = 6.dp)
                .testTag("settings_version_secret_row"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Habitat V4 · v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                repeat(7) { idx ->
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(
                                if (idx < secretTaps) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f),
                            ),
                    )
                }
            }
        }
    }
}
