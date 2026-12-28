package com.habitat.companion.v4.feature.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.motion.HabitatLeadingIconBadge
import com.habitat.companion.v4.core.design.motion.HabitatMorphIcon
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.domain.integrations.IntegrationHealthTone

/** Honest emerald / amber / coral readiness dot pill driven by IntegrationStateMachine. */
@Composable
internal fun ReadinessDotPill(
    label: String,
    tone: IntegrationHealthTone,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val tokens = LocalHabitatDesignTokens.current
    val cs = MaterialTheme.colorScheme
    val dotColor = when (tone) {
        IntegrationHealthTone.EMERALD -> cs.primary
        IntegrationHealthTone.AMBER -> cs.tertiary
        IntegrationHealthTone.CORAL -> cs.error
        IntegrationHealthTone.NEUTRAL -> cs.outlineVariant
    }
    val containerColor = when (tone) {
        IntegrationHealthTone.EMERALD -> cs.primaryContainer.copy(alpha = 0.62f)
        IntegrationHealthTone.AMBER -> cs.tertiaryContainer.copy(alpha = 0.58f)
        IntegrationHealthTone.CORAL -> cs.errorContainer.copy(alpha = 0.52f)
        IntegrationHealthTone.NEUTRAL -> cs.surfaceContainerHigh
    }
    Surface(
        modifier = modifier.clip(CircleShape).clickable(onClick = onClick),
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(tokens.hairlineWidth, dotColor.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(dotColor))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = cs.onSurface,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun SettingsIndexRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    highlighted: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (highlighted) cs.primaryContainer.copy(alpha = 0.45f) else cs.surface.copy(alpha = 0f))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HabitatLeadingIconBadge(
            icon = icon,
            tint = if (highlighted) cs.primary else cs.onSecondaryContainer,
            containerColor = if (highlighted) cs.surfaceContainerLowest else cs.secondaryContainer,
            active = highlighted,
            motionKind = IconMotionKind.SPRING_POP,
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = cs.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        HabitatMorphIcon(
            idleIcon = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            active = highlighted,
            motionKind = IconMotionKind.ARROW_NUDGE,
            tint = cs.onSurfaceVariant,
        )
    }
}
