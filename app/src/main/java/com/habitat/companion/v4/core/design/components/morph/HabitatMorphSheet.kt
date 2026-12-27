package com.habitat.companion.v4.core.design.components.morph

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.motion.HabitatActionId
import com.habitat.companion.v4.core.design.motion.HabitatMorphRegistry
import com.habitat.companion.v4.core.design.motion.HabitatPageTransitions
import com.habitat.companion.v4.core.design.motion.rememberHabitatHaptics
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion

/** Expressive M3E morphing FAB (Squircle <-> Circle) paired to HabitatMorphRegistry. */
@Composable
fun HabitatMorphFab(
    actionId: HabitatActionId,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
) {
    val spec = remember(actionId) { HabitatMorphRegistry.specFor(actionId) }
    val tokens = LocalHabitatDesignTokens.current
    val reduced = LocalReducedMotion.current
    val haptics = rememberHabitatHaptics()
    val cs = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    val radius by animateDpAsState(
        targetValue = if (pressed) 28.dp else 18.dp,
        animationSpec = morphSpring(spec.curve, reduced, tokens.motionScale),
        label = "fabRadius",
    )
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduced) 0.92f else 1f,
        animationSpec = morphSpring(spec.curve, reduced, tokens.motionScale),
        label = "fabScale",
    )
    val shape = RoundedCornerShape(radius)
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(56.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .semantics { contentDescription = label ?: spec.a11yLabel }
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = {
                    haptics.perform(spec.hapticChannel)
                    onClick()
                },
            ),
        shape = shape,
        color = cs.primary,
        contentColor = cs.onPrimary,
        shadowElevation = 4.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (label != null) 20.dp else 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HabitatMorphIcon(actionId = actionId, active = pressed, tint = cs.onPrimary, size = 22.dp, contentDescription = null)
            if (label != null) {
                Text(label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), maxLines = 1)
            }
        }
    }
}

/** Expressive morphing switch (Squircle thumb -> elongated pill mid-toggle). */
@Composable
fun HabitatMorphSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val tokens = LocalHabitatDesignTokens.current
    val reduced = LocalReducedMotion.current
    val haptics = rememberHabitatHaptics()
    val cs = MaterialTheme.colorScheme
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 4.dp,
        animationSpec = HabitatPageTransitions.springSpec(0.66f, 540f, reduced, tokens.motionScale),
        label = "switchOffset",
    )
    val trackColor by animateColorAsState(
        targetValue = if (checked) cs.primary else cs.surfaceContainerHighest,
        animationSpec = HabitatPageTransitions.floatSpec(160, reduced, tokens.motionScale),
        label = "switchTrack",
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) cs.onPrimary else cs.onSurfaceVariant,
        animationSpec = HabitatPageTransitions.floatSpec(160, reduced, tokens.motionScale),
        label = "switchThumb",
    )
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .width(52.dp)
            .height(32.dp)
            .clip(CircleShape)
            .background(trackColor)
            .clickable(enabled = enabled, role = Role.Switch) {
                haptics.tick()
                onCheckedChange(!checked)
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .padding(start = thumbOffset)
                .size(if (checked) 24.dp else 20.dp)
                .clip(RoundedCornerShape(if (checked) 12.dp else 8.dp))
                .background(thumbColor),
        )
    }
}

/** Expressive morphing checkbox (circle -> filled rounded check) with >= 48.dp touch target. */
@Composable
fun HabitatMorphCheck(
    checked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color? = null,
    contentDescription: String = "Toggle complete",
) {
    HabitatMorphIconButton(
        actionId = HabitatActionId.COMPLETE_TASK,
        onClick = onClick,
        modifier = modifier,
        active = checked,
        tint = tint ?: if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        contentDescription = contentDescription,
        iconSize = 22.dp,
    )
}

/** Quick morphing handle pill for ModalBottomSheets. */
@Composable
fun HabitatMorphSheetHandle(
    modifier: Modifier = Modifier,
    widthDp: Int = 40,
) {
    Box(
        modifier = modifier
            .padding(top = 10.dp, bottom = 6.dp)
            .width(widthDp.dp)
            .height(4.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f)),
    )
}

data class MorphMenuItem(
    val id: String,
    val label: String,
    val actionId: HabitatActionId = HabitatActionId.FILTER_CHIP,
    val selected: Boolean = false,
)

/** Anchored quick-action / filter morph menu. */
@Composable
fun HabitatMorphDragMenu(
    expanded: Boolean,
    items: List<MorphMenuItem>,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column {
            items.forEach { item ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (item.selected) FontWeight.Bold else FontWeight.Normal,
                            ),
                            color = if (item.selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                    },
                    leadingIcon = {
                        HabitatMorphIcon(
                            actionId = item.actionId,
                            active = item.selected,
                            tint = if (item.selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            size = 18.dp,
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        onDismiss()
                        onSelect(item.id)
                    },
                )
            }
        }
    }
}
