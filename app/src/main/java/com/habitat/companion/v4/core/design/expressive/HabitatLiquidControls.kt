package com.habitat.companion.v4.core.design.expressive

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.motion.HabitatExpressiveMotion
import com.habitat.companion.v4.core.design.motion.HabitatPageTransitions
import com.habitat.companion.v4.core.design.motion.rememberHabitatHaptics
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion

/** Liquid pill-to-squircle expressive button synchronized to master MotionScale & LocalReducedMotion. */
@Composable
fun HabitatLiquidButton(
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
    val cs = MaterialTheme.colorScheme
    val tokens = LocalHabitatDesignTokens.current
    val reduced = LocalReducedMotion.current
    val haptics = rememberHabitatHaptics()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    val radius by animateDpAsState(
        targetValue = if (pressed || busy) 12.dp else 26.dp,
        animationSpec = HabitatExpressiveMotion.spatialFast(),
        label = "liquid_btn_radius",
    )
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduced) 0.94f else 1f,
        animationSpec = HabitatExpressiveMotion.spatialFast(),
        label = "liquid_btn_scale",
    )
    val bg = containerColor ?: when {
        !enabled -> cs.surfaceContainerHighest.copy(alpha = 0.55f)
        outlined -> Color.Transparent
        tonal -> cs.secondaryContainer
        else -> cs.primary
    }
    val fg = contentColor ?: when {
        !enabled -> cs.onSurfaceVariant.copy(alpha = 0.6f)
        outlined -> cs.primary
        tonal -> cs.onSecondaryContainer
        else -> cs.onPrimary
    }
    val animBg by animateColorAsState(
        targetValue = if (pressed && !outlined && enabled) bg.copy(alpha = 0.88f) else bg,
        animationSpec = HabitatPageTransitions.floatSpec(130, reduced, tokens.motionScale),
        label = "liquid_btn_bg",
    )
    val shape = RoundedCornerShape(radius)
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .defaultMinSize(minHeight = 48.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled && !busy,
                role = Role.Button,
                onClick = { haptics.click(); onClick() },
            ),
        shape = shape,
        color = animBg,
        contentColor = fg,
        border = if (outlined) BorderStroke(tokens.hairlineWidth, cs.outline) else null,
    ) {
        CompositionLocalProvider(LocalContentColor provides fg) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (busy) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = fg)
                else content()
            }
        }
    }
}

/** Connected liquid pill toggle group (Material 3 Expressive button group feel). */
@Composable
fun HabitatLiquidButtonGroup(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val tokens = LocalHabitatDesignTokens.current
    val haptics = rememberHabitatHaptics()
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        options.forEachIndexed { idx, label ->
            val selected = idx == selectedIndex
            val shape = when {
                selected -> RoundedCornerShape(14.dp)
                idx == 0 -> RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp, topEnd = 8.dp, bottomEnd = 8.dp)
                idx == options.lastIndex -> RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 24.dp, bottomEnd = 24.dp)
                else -> RoundedCornerShape(8.dp)
            }
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .defaultMinSize(minHeight = 42.dp)
                    .clip(shape)
                    .clickable { haptics.tick(); onSelect(idx) },
                shape = shape,
                color = if (selected) cs.primaryContainer else cs.surfaceContainerHigh,
                border = BorderStroke(tokens.hairlineWidth, if (selected) cs.primary else cs.outlineVariant),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun HabitatLiquidToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val haptics = rememberHabitatHaptics()
    Switch(
        checked = checked,
        onCheckedChange = { next -> haptics.tick(); onCheckedChange(next) },
        enabled = enabled,
        modifier = modifier,
    )
}

@Composable
fun HabitatLiquidSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    modifier: Modifier = Modifier,
) {
    Slider(value = value, onValueChange = onValueChange, valueRange = valueRange, steps = steps, modifier = modifier)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HabitatLiquidWavyProgress(
    progress: Float,
    modifier: Modifier = Modifier,
) {
    val reduced = LocalReducedMotion.current
    LinearWavyProgressIndicator(
        progress = { progress.coerceIn(0f, 1f) },
        amplitude = { if (reduced) 0f else 1f },
        modifier = modifier.fillMaxWidth().height(10.dp),
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HabitatLiquidLoadingIndicator(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
) {
    LoadingIndicator(modifier = modifier.size(size))
}
