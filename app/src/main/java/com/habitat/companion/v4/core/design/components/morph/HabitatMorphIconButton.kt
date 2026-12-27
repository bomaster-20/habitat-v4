package com.habitat.companion.v4.core.design.components.morph

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.motion.HabitatActionId
import com.habitat.companion.v4.core.design.motion.HabitatMorphRegistry
import com.habitat.companion.v4.core.design.motion.rememberHabitatHaptics
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion

/** Morphing icon button (`>= 48.dp` target) paired to HabitatMorphRegistry. */
@Composable
fun HabitatMorphIconButton(
    actionId: HabitatActionId,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    enabled: Boolean = true,
    containerColor: Color = Color.Transparent,
    tint: Color? = null,
    iconOverride: ImageVector? = null,
    contentDescription: String? = null,
    iconSize: Dp = 20.dp,
) {
    val spec = remember(actionId) { HabitatMorphRegistry.specFor(actionId) }
    val tokens = LocalHabitatDesignTokens.current
    val reduced = LocalReducedMotion.current
    val haptics = rememberHabitatHaptics()
    val cs = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    val radius by animateDpAsState(
        targetValue = if (pressed || active) 14.dp else 24.dp,
        animationSpec = morphSpring(spec.curve, reduced, tokens.motionScale),
        label = "morphIconBtnRadius",
    )
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduced) 0.90f else 1f,
        animationSpec = morphSpring(spec.curve, reduced, tokens.motionScale),
        label = "morphIconBtnScale",
    )
    val fg = tint ?: when {
        !enabled -> cs.onSurfaceVariant.copy(alpha = 0.45f)
        active -> cs.primary
        else -> cs.onSurfaceVariant
    }
    val shape = RoundedCornerShape(radius)
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                if (pressed && !reduced) {
                    rotationZ = 4f * spec.skewStrength * tokens.iconMorphSkewStrength
                }
            }
            .clip(shape)
            .semantics { this.contentDescription = contentDescription ?: spec.a11yLabel }
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    haptics.perform(spec.hapticChannel)
                    onClick()
                },
            ),
        shape = shape,
        color = containerColor,
        contentColor = fg,
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (iconOverride != null) {
                Icon(imageVector = iconOverride, contentDescription = null, tint = fg, modifier = Modifier.size(iconSize))
            } else {
                HabitatMorphIcon(actionId = actionId, active = active, tint = fg, size = iconSize, contentDescription = null)
            }
        }
    }
}
