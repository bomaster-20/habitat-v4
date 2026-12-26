package com.habitat.companion.v4.core.design.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.BuildConfig
import com.habitat.companion.v4.core.design.motion.habitatStylusHoverLift
import com.habitat.companion.v4.core.design.motion.habitatTactilePress
import com.habitat.companion.v4.core.design.theme.HabitatPalette
import com.habitat.companion.v4.core.design.theme.LocalHabitatCardNestingDepth
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens

/**
 * Shared tonal surface card tracking LocalHabitatCardNestingDepth.
 * Strictly in debug builds, nesting depth >= 2 draws a subtle warning outline.
 */
@Composable
fun HabitatSurfaceCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    useContainerHigh: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val tokens = LocalHabitatDesignTokens.current
    val depth = LocalHabitatCardNestingDepth.current
    val isNestedWarning = BuildConfig.DEBUG && depth >= 1
    var hovered by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }

    val borderColor = when {
        isNestedWarning -> HabitatPalette.NestingWarning
        hovered -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    val borderWidth = if (isNestedWarning) 1.5.dp else tokens.hairlineWidth
    val containerColor = if (useContainerHigh) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val shape = RoundedCornerShape(tokens.cardCornerRadius)

    val cardModifier = modifier
        .fillMaxWidth()
        .habitatStylusHoverLift { hovered = it }
        .let { base ->
            if (onClick != null) base.habitatTactilePress(interactionSource) else base
        }

    CompositionLocalProvider(LocalHabitatCardNestingDepth provides depth + 1) {
        if (onClick != null) {
            Surface(
                onClick = onClick,
                modifier = cardModifier,
                shape = shape,
                color = containerColor,
                border = BorderStroke(borderWidth, borderColor),
                interactionSource = interactionSource,
            ) {
                Column(
                    modifier = Modifier.padding(tokens.cardPadding),
                    content = content,
                )
            }
        } else {
            Surface(
                modifier = cardModifier,
                shape = shape,
                color = containerColor,
                border = BorderStroke(borderWidth, borderColor),
            ) {
                Column(
                    modifier = Modifier.padding(tokens.cardPadding),
                    content = content,
                )
            }
        }
    }
}
