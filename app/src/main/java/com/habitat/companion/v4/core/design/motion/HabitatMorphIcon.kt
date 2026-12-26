package com.habitat.companion.v4.core.design.motion

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion
import kotlinx.coroutines.delay

/**
 * 3-Layer Global Icon Morph wrapper (Slice 3.6):
 *   Layer 1 — Tonal backing container morphing between circle and rounded squircle on press/active.
 *   Layer 2 — AnimatedContent semantic ImageVector swap (supports auto-reverting confirmIcon ~1.2s).
 *   Layer 3 — Simultaneous GPU-only IconMotionKind physics on tap or passive state change.
 */
@Composable
fun HabitatMorphIcon(
    idleIcon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    activeIcon: ImageVector = idleIcon,
    confirmIcon: ImageVector? = null,
    active: Boolean = false,
    confirmTrigger: Int = 0,
    trigger: Int = 0,
    passiveKey: Any? = null,
    expanded: Boolean = false,
    motionKind: IconMotionKind = IconMotionKind.SPRING_POP,
    forwardArrow: Boolean = true,
    tint: Color = LocalContentColor.current,
    iconSize: Dp = 22.dp,
    badgeSize: Dp = 0.dp,
    badgeColor: Color = Color.Transparent,
    activeBadgeColor: Color = badgeColor,
    pressed: Boolean = false,
) {
    val tokens = LocalHabitatDesignTokens.current
    val reduced = LocalReducedMotion.current
    val animEnabled = IconMotionConfig.isEffectivelyEnabled(tokens.iconAnimationsEnabled, reduced, tokens.motionScale)

    var showingConfirm by remember { mutableStateOf(false) }
    LaunchedEffect(confirmTrigger, confirmIcon) {
        if (confirmTrigger > 0 && confirmIcon != null) {
            showingConfirm = true
            delay(1200L)
            showingConfirm = false
        }
    }

    val currentIcon = when {
        showingConfirm && confirmIcon != null -> confirmIcon
        active -> activeIcon
        else -> idleIcon
    }
    val combinedTrigger = trigger + confirmTrigger

    val targetCorner = if (badgeSize > 0.dp) {
        if (pressed || active || showingConfirm) badgeSize * 0.28f else badgeSize / 2f
    } else 0.dp
    val animatedCorner by animateDpAsState(
        targetValue = targetCorner,
        animationSpec = HabitatPageTransitions.sizeSpec(!animEnabled, tokens.motionScale),
        label = "morph_icon_corner",
    )

    val containerBg = if (active || showingConfirm) activeBadgeColor else badgeColor
    val content: @Composable () -> Unit = {
        AnimatedContent(
            targetState = currentIcon,
            transitionSpec = {
                HabitatPageTransitions.iconSwapTransform(
                    reduced = !animEnabled,
                    motionScale = tokens.motionScale,
                    forward = !showingConfirm,
                )
            },
            label = "morph_icon_vector",
        ) { vector ->
            Icon(
                imageVector = vector,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier
                    .size(iconSize)
                    .habitatIconMotion(
                        kind = motionKind,
                        trigger = combinedTrigger,
                        passiveKey = passiveKey,
                        expanded = expanded,
                        enabled = animEnabled,
                        forwardArrow = forwardArrow,
                    ),
            )
        }
    }

    if (badgeSize > 0.dp) {
        Box(
            modifier = modifier
                .size(badgeSize)
                .clip(RoundedCornerShape(animatedCorner))
                .background(containerBg),
            contentAlignment = Alignment.Center,
        ) { content() }
    } else {
        Box(modifier = modifier, contentAlignment = Alignment.Center) { content() }
    }
}

/**
 * Drop-in accessible (48.dp minimum touch target) icon button powered by HabitatMorphIcon.
 */
@Composable
fun HabitatIconButton(
    onClick: () -> Unit,
    idleIcon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    activeIcon: ImageVector = idleIcon,
    confirmIcon: ImageVector? = null,
    active: Boolean = false,
    enabled: Boolean = true,
    expanded: Boolean = false,
    motionKind: IconMotionKind = IconMotionKind.SPRING_POP,
    forwardArrow: Boolean = true,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    activeTint: Color = MaterialTheme.colorScheme.primary,
    badgeSize: Dp = 40.dp,
    badgeColor: Color = Color.Transparent,
    activeBadgeColor: Color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
    iconSize: Dp = 22.dp,
    autoConfirmOnClick: Boolean = false,
) {
    val haptic = rememberHabitatHapticSnap()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    var tapCount by remember { mutableIntStateOf(0) }
    var confirmCount by remember { mutableIntStateOf(0) }

    val resolvedTint = when {
        !enabled -> tint.copy(alpha = 0.38f)
        active -> activeTint
        else -> tint
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
            ) {
                tapCount++
                if (autoConfirmOnClick && confirmIcon != null) confirmCount++
                haptic()
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        HabitatMorphIcon(
            idleIcon = idleIcon,
            activeIcon = activeIcon,
            confirmIcon = confirmIcon,
            contentDescription = contentDescription,
            active = active,
            confirmTrigger = confirmCount,
            trigger = tapCount,
            expanded = expanded,
            motionKind = motionKind,
            forwardArrow = forwardArrow,
            tint = resolvedTint,
            iconSize = iconSize,
            badgeSize = badgeSize,
            badgeColor = badgeColor,
            activeBadgeColor = activeBadgeColor,
            pressed = pressed,
        )
    }
}

/**
 * Leading circular-to-squircle icon badge for Settings rows, cards, and headers.
 */
@Composable
fun HabitatLeadingIconBadge(
    icon: ImageVector,
    tint: Color,
    containerColor: Color,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    active: Boolean = false,
    passiveKey: Any? = null,
    motionKind: IconMotionKind = IconMotionKind.SPRING_POP,
    badgeSize: Dp = 40.dp,
    iconSize: Dp = 20.dp,
) {
    HabitatMorphIcon(
        idleIcon = icon,
        contentDescription = contentDescription,
        modifier = modifier,
        active = active,
        passiveKey = passiveKey,
        motionKind = motionKind,
        tint = tint,
        iconSize = iconSize,
        badgeSize = badgeSize,
        badgeColor = containerColor,
        activeBadgeColor = containerColor,
    )
}
