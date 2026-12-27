package com.habitat.companion.v4.core.design.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.vibes.PlayfulVibesCatalog
import kotlinx.coroutines.delay

/** Root modal bottom sheet enforcing monotonic 30s cooldown (pauses on ON_PAUSE/ON_STOP). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FrictionCountdownSheet(
    controller: FrictionGateController,
) {
    val request = controller.activeRequest ?: return
    val tokens = LocalHabitatDesignTokens.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val lifecycleOwner = LocalLifecycleOwner.current
    val tracker = remember(request) { MonotonicCountdownTracker(request.countdownSeconds, controller.clock) }
    var tick by remember(request) { mutableLongStateOf(0L) }
    var isResumed by remember { mutableStateOf(true) }

    DisposableEffect(lifecycleOwner, tracker) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> { isResumed = true; tracker.resume() }
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> { isResumed = false; tracker.pause() }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(request, isResumed) {
        while (isResumed && !tracker.isComplete()) {
            tick = tracker.elapsedMs()
            delay(150L)
        }
        tick = tracker.elapsedMs()
    }

    val remaining = remember(tick) { tracker.remainingSeconds() }
    val progress = remember(tick) { tracker.progressFraction() }
    val unlocked = remember(tick) { tracker.isComplete() }

    ModalBottomSheet(
        onDismissRequest = controller::dismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = tokens.screenHorizontalPadding)
                .padding(bottom = 28.dp)
                .testTag("friction_countdown_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Shield,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = request.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                text = request.rationale,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Surface(
                shape = RoundedCornerShape(tokens.chipCornerRadius),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(tokens.hairlineWidth, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(request.beforeValue, style = MaterialTheme.typography.labelLarge.tabular(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("→", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    Text(request.afterValue, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold).tabular(), color = MaterialTheme.colorScheme.onSurface)
                }
            }
            HabitatProgressBar(
                progress = progress,
                color = if (unlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                height = 10.dp,
            )
            Text(
                text = PlayfulVibesCatalog.frictionLineAt(remaining, tokens.playfulVibesEnabled) +
                    if (unlocked) "" else " · ${remaining}s left",
                style = MaterialTheme.typography.bodySmall.tabular(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = controller::dismiss,
                    modifier = Modifier.weight(1f).testTag("friction_cancel_button"),
                ) {
                    Text("Keep Rule", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                }
                Button(
                    enabled = unlocked,
                    onClick = controller::confirmAndClose,
                    modifier = Modifier.weight(1f).testTag("friction_confirm_button"),
                ) {
                    Text(
                        text = if (unlocked) "Confirm" else "Wait ${remaining}s",
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
