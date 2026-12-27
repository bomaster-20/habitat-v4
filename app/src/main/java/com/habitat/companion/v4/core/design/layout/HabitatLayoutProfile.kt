package com.habitat.companion.v4.core.design.layout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class HabitatWidthClass { COMPACT, MEDIUM, EXPANDED }

@Immutable
data class HabitatLayoutProfile(
    val widthClass: HabitatWidthClass = HabitatWidthClass.COMPACT,
    val widthDp: Dp = 412.dp,
    val heightDp: Dp = 915.dp,
    val isLandscape: Boolean = false,
) {
    val isTwoPane: Boolean get() = widthClass != HabitatWidthClass.COMPACT
    val isExpanded: Boolean get() = widthClass == HabitatWidthClass.EXPANDED

    companion object {
        fun fromConstraints(maxWidth: Dp, maxHeight: Dp): HabitatLayoutProfile {
            val widthClass = when {
                maxWidth >= 840.dp -> HabitatWidthClass.EXPANDED
                maxWidth >= 600.dp -> HabitatWidthClass.MEDIUM
                else -> HabitatWidthClass.COMPACT
            }
            return HabitatLayoutProfile(
                widthClass = widthClass,
                widthDp = maxWidth,
                heightDp = maxHeight,
                isLandscape = maxWidth > maxHeight,
            )
        }
    }
}

val LocalHabitatLayout = compositionLocalOf { HabitatLayoutProfile() }

/** Shared adaptive 2-pane layout driven strictly by LocalHabitatLayout (zero scattered 600.dp checks). */
@Composable
fun AdaptiveTwoPaneLayout(
    modifier: Modifier = Modifier,
    leadingPaneWidth: Dp = 330.dp,
    paneGap: Dp = 16.dp,
    leading: @Composable () -> Unit,
    trailing: @Composable () -> Unit,
) {
    val layout = LocalHabitatLayout.current
    if (layout.isTwoPane) {
        Row(modifier = modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(paneGap)) {
            Box(modifier = Modifier.width(if (layout.isExpanded) leadingPaneWidth + 32.dp else leadingPaneWidth).fillMaxHeight()) {
                leading()
            }
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                trailing()
            }
        }
    } else {
        Box(modifier = modifier.fillMaxSize()) { trailing() }
    }
}
