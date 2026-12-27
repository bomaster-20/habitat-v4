package com.habitat.companion.v4.core.design.components.morph

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.motion.HabitatActionId
import com.habitat.companion.v4.core.design.motion.HabitatMorphRegistry
import com.habitat.companion.v4.core.design.motion.HabitatPageTransitions
import com.habitat.companion.v4.core.design.motion.rememberHabitatHaptics
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion

/**
 * Neighbor-pushing morph chip (`>= 48.dp` touch target via minimumInteractiveComponentSize).
 * Selected chip swells into a squircle while immediate neighbors gently compress & dim on GPU layer.
 */
@Composable
fun HabitatMorphChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    actionId: HabitatActionId = HabitatActionId.FILTER_CHIP,
    neighborDistance: Int = 99,
    dotColor: Color? = null,
    testTag: String? = null,
    leading: (@Composable () -> Unit)? = null,
) {
    val spec = remember(actionId) { HabitatMorphRegistry.specFor(actionId) }
    val tokens = LocalHabitatDesignTokens.current
    val reduced = LocalReducedMotion.current
    val haptics = rememberHabitatHaptics()
    val cs = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    val radius by animateDpAsState(
        targetValue = if (selected || pressed) 12.dp else 20.dp,
        animationSpec = morphSpring(spec.curve, reduced, tokens.motionScale),
        label = "chipRadius",
    )
    val scaleTarget = when {
        reduced -> 1f
        pressed -> 0.92f
        selected -> 1.04f
        neighborDistance == 1 -> 0.95f
        else -> 1f
    }
    val alphaTarget = when {
        reduced -> 1f
        selected -> 1f
        neighborDistance == 1 -> 0.88f
        else -> 0.96f
    }
    val scale by animateFloatAsState(
        targetValue = scaleTarget,
        animationSpec = morphSpring(spec.curve, reduced, tokens.motionScale),
        label = "chipScale",
    )
    val alpha by animateFloatAsState(
        targetValue = alphaTarget,
        animationSpec = HabitatPageTransitions.floatSpec(150, reduced, tokens.motionScale),
        label = "chipAlpha",
    )
    val bg by animateColorAsState(
        targetValue = if (selected) cs.primaryContainer else cs.surfaceContainerHigh,
        animationSpec = HabitatPageTransitions.floatSpec(160, reduced, tokens.motionScale),
        label = "chipBg",
    )
    val fg by animateColorAsState(
        targetValue = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
        animationSpec = HabitatPageTransitions.floatSpec(160, reduced, tokens.motionScale),
        label = "chipFg",
    )
    val borderColor = if (selected) (dotColor ?: cs.primary).copy(alpha = 0.7f) else cs.outlineVariant.copy(alpha = 0.55f)
    val shape = RoundedCornerShape(radius)

    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(38.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            }
            .clip(shape)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.RadioButton,
                onClick = {
                    haptics.perform(spec.hapticChannel)
                    onClick()
                },
            ),
        shape = shape,
        color = bg,
        contentColor = fg,
        border = BorderStroke(if (selected) 1.2.dp else 0.75.dp, borderColor),
    ) {
        CompositionLocalProvider(LocalContentColor provides fg) {
            Row(
                modifier = Modifier.padding(horizontal = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (dotColor != null) {
                    Surface(
                        modifier = Modifier.graphicsLayer { }.height(8.dp).padding(end = 0.dp),
                        shape = RoundedCornerShape(4.dp),
                        color = dotColor,
                    ) {
                        androidx.compose.foundation.layout.Spacer(Modifier.padding(horizontal = 4.dp))
                    }
                }
                if (leading != null) leading()
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = fg,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

/** Horizontally scrollable row computing neighborDistance automatically for morph push-away feel. */
@Composable
fun <T> HabitatMorphChipRow(
    items: List<T>,
    selectedItem: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    actionId: HabitatActionId = HabitatActionId.FILTER_CHIP,
    dotColorOf: ((T) -> Color?)? = null,
    tagOf: ((T) -> String)? = null,
) {
    val selectedIndex = remember(items, selectedItem) { items.indexOf(selectedItem) }
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEachIndexed { idx, item ->
            val distance = if (selectedIndex >= 0) kotlin.math.abs(idx - selectedIndex) else 99
            HabitatMorphChip(
                label = labelOf(item),
                selected = item == selectedItem,
                onClick = { onSelect(item) },
                actionId = actionId,
                neighborDistance = distance,
                dotColor = dotColorOf?.invoke(item),
                testTag = tagOf?.invoke(item),
            )
        }
    }
}
