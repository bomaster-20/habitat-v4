package com.habitat.companion.v4.feature.focus

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.motion.HabitatMorphIcon
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.design.theme.tabular

/**
 * Primary CTA + quick actions + tabular stat chips extracted from FocusHeroCard
 * to keep both files well under the 300-line cap.
 */
@Composable
internal fun FocusHeroActions(
    hasActiveUnlock: Boolean,
    focusActive: Boolean,
    activeGroupExitable: Boolean,
    curboxGranted: Boolean,
    hasFocusGroups: Boolean,
    refundPreview: Int,
    focusRemainingMinutes: Int,
    selectedDurationMinutes: Int,
    onOpenFrictionSheet: () -> Unit,
    onStopFocus: () -> Unit,
    onStartFocus: () -> Unit,
    onOpenIntegrations: () -> Unit,
    onOpenSubmitProof: () -> Unit,
    onOpenProofGallery: () -> Unit,
) {
    when {
        hasActiveUnlock -> {
            Button(
                onClick = onOpenFrictionSheet,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("focus_early_relock_button"),
            ) {
                HabitatMorphIcon(
                    idleIcon = Icons.Outlined.VerifiedUser,
                    contentDescription = null,
                    passiveKey = refundPreview,
                    motionKind = IconMotionKind.PULSE_LOCK,
                    iconSize = 18.dp,
                )
                Spacer(Modifier.width(8.dp))
                Text("Early Re-Lock (+${refundPreview}m)")
            }
        }
        focusActive && activeGroupExitable -> {
            Button(
                onClick = onStopFocus,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("focus_stop_button"),
            ) {
                Text("Stop Exitable Session")
            }
        }
        focusActive -> {
            Button(
                enabled = false,
                onClick = {},
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("focus_hard_locked_button"),
            ) {
                HabitatMorphIcon(
                    idleIcon = Icons.Outlined.Lock,
                    contentDescription = null,
                    passiveKey = focusActive,
                    motionKind = IconMotionKind.PULSE_LOCK,
                    iconSize = 18.dp,
                )
                Spacer(Modifier.width(8.dp))
                Text("Unbreakable (${focusRemainingMinutes}m left)")
            }
        }
        curboxGranted && hasFocusGroups -> {
            Button(
                onClick = onStartFocus,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("focus_hero_start_button"),
            ) {
                HabitatMorphIcon(
                    idleIcon = Icons.Outlined.Lock,
                    contentDescription = null,
                    motionKind = IconMotionKind.PULSE_LOCK,
                    iconSize = 18.dp,
                )
                Spacer(Modifier.width(8.dp))
                Text("Start Focus Lock (${selectedDurationMinutes}m)")
            }
        }
        else -> {
            Button(
                onClick = onOpenIntegrations,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("focus_open_integrations_button"),
            ) {
                HabitatMorphIcon(
                    idleIcon = Icons.Outlined.Settings,
                    contentDescription = null,
                    motionKind = IconMotionKind.SPIN_SETTLE,
                    iconSize = 18.dp,
                )
                Spacer(Modifier.width(8.dp))
                Text(if (curboxGranted) "Configure Focus Groups in Curbox" else "Connect Curbox in Settings")
            }
        }
    }

    Spacer(Modifier.height(6.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(
            onClick = onOpenFrictionSheet,
            modifier = Modifier.testTag("focus_open_friction_gate"),
        ) {
            Text("Friction Check")
        }
        TextButton(
            onClick = onOpenSubmitProof,
            modifier = Modifier.testTag("focus_open_submit_proof"),
        ) {
            HabitatMorphIcon(
                idleIcon = Icons.Outlined.CameraAlt,
                contentDescription = null,
                motionKind = IconMotionKind.LENS_CLICK,
                iconSize = 16.dp,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text("Snap Proof")
        }
        TextButton(
            onClick = onOpenProofGallery,
            modifier = Modifier.testTag("focus_open_proof_gallery"),
        ) {
            HabitatMorphIcon(
                idleIcon = Icons.Outlined.PhotoLibrary,
                contentDescription = null,
                motionKind = IconMotionKind.DROP_PRESS,
                iconSize = 16.dp,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text("Vault")
        }
    }
}

@Composable
internal fun HeroStatChip(label: String, value: String) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                value,
                style = MaterialTheme.typography.labelMedium.tabular().copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
