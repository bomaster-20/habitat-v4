package com.habitat.companion.v4.feature.proof

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Cameraswitch
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.motion.HabitatIconButton
import com.habitat.companion.v4.core.design.motion.HabitatMorphIcon
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens

@Composable
internal fun ProofChallengeBanner(
    antiCheatChallenge: String,
    onSwapChallenge: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalHabitatDesignTokens.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
        border = BorderStroke(tokens.hairlineWidth, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
        modifier = modifier.fillMaxWidth().padding(10.dp),
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HabitatMorphIcon(
                idleIcon = Icons.Outlined.Security,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                passiveKey = antiCheatChallenge,
                motionKind = IconMotionKind.PULSE_LOCK,
                iconSize = 18.dp,
            )
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "LIVE CHALLENGE",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    antiCheatChallenge,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                )
            }
            HabitatIconButton(
                onClick = onSwapChallenge,
                idleIcon = Icons.Outlined.Refresh,
                contentDescription = "New challenge",
                motionKind = IconMotionKind.SPIN_SETTLE,
                modifier = Modifier.testTag("proof_swap_challenge"),
            )
        }
    }
}

@Composable
internal fun ProofCameraControlsBar(
    torchEnabled: Boolean,
    hasFlash: Boolean,
    capturing: Boolean,
    canSwitchLens: Boolean,
    onToggleTorch: () -> Unit,
    onShutter: () -> Unit,
    onSwitchLens: () -> Unit,
    lensFlipped: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HabitatIconButton(
            onClick = onToggleTorch,
            enabled = hasFlash,
            idleIcon = Icons.Outlined.FlashOff,
            activeIcon = Icons.Outlined.FlashOn,
            active = torchEnabled,
            contentDescription = if (torchEnabled) "Turn torch off" else "Turn torch on",
            motionKind = IconMotionKind.TILT_BOUNCE,
            tint = MaterialTheme.colorScheme.onSurface,
            activeTint = MaterialTheme.colorScheme.onPrimaryContainer,
            badgeColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
            activeBadgeColor = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.testTag("proof_camerax_torch"),
        )

        FilledIconButton(
            enabled = !capturing,
            onClick = onShutter,
            shape = CircleShape,
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            modifier = Modifier.size(64.dp).testTag("proof_camerax_shutter"),
        ) {
            if (capturing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(26.dp),
                    strokeWidth = 2.5.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            } else {
                HabitatMorphIcon(
                    idleIcon = Icons.Outlined.CameraAlt,
                    contentDescription = "Capture live proof",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    motionKind = IconMotionKind.LENS_CLICK,
                    iconSize = 28.dp,
                )
            }
        }

        androidx.compose.material3.Surface(
            onClick = onSwitchLens,
            enabled = canSwitchLens,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
            modifier = Modifier.size(48.dp).testTag("proof_camerax_flip"),
        ) {
            androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                com.habitat.companion.v4.core.design.motion.HabitatCameraFlipGlyph(
                    flipTrigger = if (lensFlipped) 1 else 0,
                    color = MaterialTheme.colorScheme.onSurface,
                    size = 24.dp,
                )
            }
        }
    }
}
