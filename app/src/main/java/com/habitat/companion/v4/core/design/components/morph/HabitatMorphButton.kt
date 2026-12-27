package com.habitat.companion.v4.core.design.components.morph

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.motion.HabitatActionId
import com.habitat.companion.v4.core.design.motion.HabitatMorphRegistry
import com.habitat.companion.v4.core.design.motion.HabitatPageTransitions
import com.habitat.companion.v4.core.design.motion.MorphShapeFamily
import com.habitat.companion.v4.core.design.motion.rememberHabitatHaptics
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion
import com.habitat.companion.v4.core.domain.model.IconMorphCurve

/** Semantic morphing icon backed strictly by HabitatMorphRegistry. */
@Composable
fun HabitatMorphIcon(
    actionId: HabitatActionId,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    tint: Color = LocalContentColor.current,
    size: Dp = 20.dp,
    contentDescription: String? = null,
) {
    val spec = remember(actionId) { HabitatMorphRegistry.specFor(actionId) }
    val reduced = LocalReducedMotion.current
    val tokens = LocalHabitatDesignTokens.current
    val morph by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = morphSpring(spec.curve, reduced, tokens.motionScale),
        label = "morphIcon_${actionId.name}",
    )
    Icon(
        imageVector = if (active) spec.activeGlyph else spec.idleGlyph,
        contentDescription = contentDescription ?: spec.a11yLabel,
        tint = tint,
        modifier = modifier
            .size(size)
            .graphicsLayer {
                if (!reduced) {
                    val s = 1f + (0.14f * morph * (1f - morph) * 4f)
                    scaleX = s
                    scaleY = s
                    rotationZ = if (active) (spec.skewStrength * 6f * morph * (1f - morph)) else 0f
                }
            },
    )
}

/** Expressive M3E morphing button (Pill <-> Squircle/Cookie) with squash, skewX, and elastic settle. */
@Composable
fun HabitatMorphButton(
    actionId: HabitatActionId,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    busy: Boolean = false,
    tonal: Boolean = false,
    outlined: Boolean = false,
    containerColor: Color? = null,
    contentColor: Color? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val spec = remember(actionId) { HabitatMorphRegistry.specFor(actionId) }
    val tokens = LocalHabitatDesignTokens.current
    val reduced = LocalReducedMotion.current
    val haptics = rememberHabitatHaptics()
    val cs = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    val radius by animateDpAsState(
        targetValue = targetCornerRadius(spec.shapeFamily, pressed, active = busy),
        animationSpec = morphSpring(spec.curve, reduced, tokens.motionScale),
        label = "morphBtnRadius",
    )
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduced) 0.93f else 1f,
        animationSpec = morphSpring(spec.curve, reduced, tokens.motionScale),
        label = "morphBtnScale",
    )
    val baseBg = containerColor ?: when {
        !enabled -> cs.surfaceContainerHighest.copy(alpha = 0.55f)
        outlined -> Color.Transparent
        tonal -> cs.secondaryContainer
        else -> cs.primary
    }
    val baseFg = contentColor ?: when {
        !enabled -> cs.onSurfaceVariant.copy(alpha = 0.6f)
        outlined -> cs.primary
        tonal -> cs.onSecondaryContainer
        else -> cs.onPrimary
    }
    val bg by animateColorAsState(
        targetValue = if (pressed && !outlined && enabled) baseBg.copy(alpha = 0.88f) else baseBg,
        animationSpec = HabitatPageTransitions.floatSpec(140, reduced, tokens.motionScale),
        label = "morphBtnBg",
    )
    val shape = RoundedCornerShape(radius)
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .defaultMinSize(minHeight = 48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = if (pressed && !reduced) 0.96f else 1f
                if (pressed && !reduced) {
                    transformOrigin = TransformOrigin.Center
                    rotationZ = -0.6f * spec.skewStrength * tokens.iconMorphSkewStrength
                }
            }
            .clip(shape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled && !busy,
                role = Role.Button,
                onClick = {
                    haptics.perform(spec.hapticChannel)
                    onClick()
                },
            ),
        shape = shape,
        color = bg,
        contentColor = baseFg,
        border = if (outlined) BorderStroke(1.dp, if (enabled) cs.outline else cs.outlineVariant.copy(alpha = 0.4f)) else null,
    ) {
        CompositionLocalProvider(LocalContentColor provides baseFg) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (busy) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = baseFg)
                } else {
                    content()
                }
            }
        }
    }
}

/** Compact borderless morphing text action button preserving >= 48.dp touch target. */
@Composable
fun HabitatMorphTextButton(
    actionId: HabitatActionId,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentColor: Color? = null,
    content: @Composable RowScope.() -> Unit,
) {
    HabitatMorphButton(
        actionId = actionId,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        outlined = false,
        containerColor = Color.Transparent,
        contentColor = contentColor ?: MaterialTheme.colorScheme.primary,
        content = content,
    )
}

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

private fun targetCornerRadius(family: MorphShapeFamily, pressed: Boolean, active: Boolean): Dp = when (family) {
    MorphShapeFamily.PILL_TO_SQUIRCLE -> if (pressed || active) 12.dp else 24.dp
    MorphShapeFamily.CIRCLE_TO_COOKIE -> if (pressed || active) 10.dp else 24.dp
    MorphShapeFamily.ROUNDED_TO_PILL -> if (pressed || active) 24.dp else 14.dp
    MorphShapeFamily.SQUIRCLE_TO_CIRCLE -> if (pressed || active) 24.dp else 14.dp
}

internal fun <T> morphSpring(curve: IconMorphCurve, reduced: Boolean, motionScale: Float) = when (curve) {
    IconMorphCurve.ELASTIC_EXPRESSIVE -> HabitatPageTransitions.springSpec<T>(0.58f, 440f, reduced, motionScale)
    IconMorphCurve.MECHANICAL_DETENT -> HabitatPageTransitions.springSpec<T>(0.78f, 620f, reduced, motionScale)
    IconMorphCurve.CRISP_SNAP -> HabitatPageTransitions.springSpec<T>(0.88f, 760f, reduced, motionScale)
}
