package com.habitat.companion.v4.feature.settings.studio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.domain.model.CameraSnapDetent
import com.habitat.companion.v4.core.domain.model.HabitatNavBarStyle
import com.habitat.companion.v4.core.domain.model.HabitatThemeConfig
import com.habitat.companion.v4.core.domain.model.StatusClusterMode
import com.habitat.companion.v4.core.domain.model.TabGestureAction
import com.habitat.companion.v4.core.domain.model.TabGestureMap

private val PICKABLE_TAB_ACTIONS = listOf(
    TabGestureAction.NONE,
    TabGestureAction.FOCUS_DIAL,
    TabGestureAction.USE_BUM_TIME,
    TabGestureAction.JUMP_TO_FROG,
    TabGestureAction.VOICE_YAP,
    TabGestureAction.CAMERA_1_1,
    TabGestureAction.PROOF_VAULT,
)

/** Section 4 · Navigation, Gestures & Status (Settings gestures locked to Root/Search). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StudioNavGesturesSection(
    config: HabitatThemeConfig,
    onNavBarStyle: (HabitatNavBarStyle) -> Unit,
    onGearOnLeft: (Boolean) -> Unit,
    onShowLedgerTab: (Boolean) -> Unit,
    onStatusClusterMode: (StatusClusterMode) -> Unit,
    onTabGestures: (TabGestureMap) -> Unit,
    onCameraDoubleTapFlip: (Boolean) -> Unit,
    onCameraDefaultDetent: (CameraSnapDetent) -> Unit,
    onAutoHideBottomNav: (Boolean) -> Unit,
    onAutoHideStatus: (Boolean) -> Unit,
    onReset: () -> Unit,
) {
    val g = config.tabGestures
    StudioAccordionSection(
        title = "4 · Navigation, Gestures & Status",
        subtitle = "${config.navBarStyle.label} · ${config.statusClusterMode.label}",
        testTag = "studio_sec_nav",
        onResetSection = onReset,
    ) {
        Text("Navigation Chrome", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HabitatNavBarStyle.entries.forEach { style ->
                FilterChip(selected = config.navBarStyle == style, onClick = { onNavBarStyle(style) }, label = { Text(style.label, maxLines = 1, softWrap = false) })
            }
        }
        StudioSwitchRow("Gear on Left Side", "Place detached Settings gear on the left edge", config.gearOnLeft, onGearOnLeft)
        StudioSwitchRow("Show Ledger Tab", "Default hidden; always reachable via Home -> History", config.showLedgerTab, onShowLedgerTab)
        StudioSwitchRow("Auto-Hide Bottom Nav", "Tuck pill/bar while scrolling feeds", config.autoHideBottomNav, onAutoHideBottomNav)
        StudioSwitchRow("Auto-Hide Status Cluster", "Tuck inline CB·GM·TK pill while scrolling", config.autoHideStatusCluster, onAutoHideStatus)

        Text("Header Status Contractions", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusClusterMode.entries.forEach { mode ->
                FilterChip(selected = config.statusClusterMode == mode, onClick = { onStatusClusterMode(mode) }, label = { Text(mode.label, maxLines = 1, softWrap = false) })
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        Text("All-Tab Gestures (Settings locked: 2x Root · Hold Search)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        TabGestureRow("Home · Double-Tap", g.homeDoubleTap) { onTabGestures(g.copy(homeDoubleTap = it)) }
        TabGestureRow("Home · Long-Press", g.homeLongPress) { onTabGestures(g.copy(homeLongPress = it)) }
        TabGestureRow("Tasks · Double-Tap", g.tasksDoubleTap) { onTabGestures(g.copy(tasksDoubleTap = it)) }
        TabGestureRow("Tasks · Long-Press", g.tasksLongPress) { onTabGestures(g.copy(tasksLongPress = it)) }
        TabGestureRow("Proofs · Double-Tap", g.proofsDoubleTap) { onTabGestures(g.copy(proofsDoubleTap = it)) }
        TabGestureRow("Proofs · Long-Press", g.proofsLongPress) { onTabGestures(g.copy(proofsLongPress = it)) }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        Text("Camera Proof Window", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        StudioSwitchRow("Double-Tap Feed to Flip Lens", "Flip Front/Rear camera directly on the viewfinder", config.cameraDoubleTapFlipEnabled, onCameraDoubleTapFlip)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CameraSnapDetent.entries.forEach { detent ->
                FilterChip(selected = config.cameraDefaultDetent == detent, onClick = { onCameraDefaultDetent(detent) }, label = { Text(detent.label, maxLines = 1, softWrap = false) })
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TabGestureRow(label: String, current: TabGestureAction, onSelect: (TabGestureAction) -> Unit) {
    Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        PICKABLE_TAB_ACTIONS.forEach { action ->
            FilterChip(
                selected = current == action,
                onClick = { onSelect(action) },
                label = { Text(action.label, maxLines = 1, softWrap = false) },
            )
        }
    }
}
