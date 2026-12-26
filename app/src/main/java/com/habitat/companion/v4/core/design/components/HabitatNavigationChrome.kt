package com.habitat.companion.v4.core.design.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.R
import com.habitat.companion.v4.core.design.motion.HabitatExpressiveMotion
import com.habitat.companion.v4.core.design.motion.rememberHabitatHapticSnap
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion
import com.habitat.companion.v4.core.domain.model.HabitatNavBarStyle

data class NavChromeItem(
    val id: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

@Composable
fun HabitatBottomNavigation(
    items: List<NavChromeItem>,
    selectedId: String,
    style: HabitatNavBarStyle,
    onSelect: (String) -> Unit,
    onOpenSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hapticSnap = rememberHabitatHapticSnap()
    if (style == HabitatNavBarStyle.DOCKED) {
        NavigationBar(
            modifier = modifier.fillMaxWidth(),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 0.dp,
            windowInsets = WindowInsets.navigationBars,
        ) {
            items.forEach { item ->
                val selected = item.id == selectedId
                NavigationBarItem(
                    selected = selected,
                    onClick = {
                        hapticSnap()
                        onSelect(item.id)
                    },
                    modifier = Modifier.testTag(item.testTag),
                    icon = {
                        MorphingNavIcon(
                            icon = if (selected) item.selectedIcon else item.unselectedIcon,
                            contentDescription = item.label,
                            selected = selected,
                        )
                    },
                    label = {
                        Text(item.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                )
            }
        }
    } else {
        val tokens = LocalHabitatDesignTokens.current
        Box(
            modifier = modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(onOpenSearch) {
                        detectTapGestures(onDoubleTap = { onOpenSearch() })
                    }
                    .testTag("nav_floating_pill"),
                shape = RoundedCornerShape(tokens.pillCornerRadius),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(tokens.hairlineWidth, MaterialTheme.colorScheme.outlineVariant),
                tonalElevation = 3.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    items.forEach { item ->
                        val selected = item.id == selectedId
                        val bgColor by animateColorAsState(
                            targetValue = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0f)
                            },
                            animationSpec = HabitatExpressiveMotion.effectsFast(),
                            label = "pill_bg",
                        )
                        val contentColor by animateColorAsState(
                            targetValue = if (selected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            animationSpec = HabitatExpressiveMotion.effectsFast(),
                            label = "pill_content",
                        )
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(tokens.pillCornerRadius))
                                .background(bgColor)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) {
                                    hapticSnap()
                                    onSelect(item.id)
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .height(28.dp)
                                .testTag(item.testTag),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            MorphingNavIcon(
                                icon = if (selected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = item.label,
                                selected = selected,
                            )
                            if (selected) {
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = contentColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HabitatSideNavigationRail(
    items: List<NavChromeItem>,
    selectedId: String,
    extendedLabels: Boolean,
    onSelect: (String) -> Unit,
    onOpenSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hapticSnap = rememberHabitatHapticSnap()
    NavigationRail(
        modifier = modifier
            .fillMaxHeight()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        header = {
            IconButton(
                onClick = {
                    hapticSnap()
                    onOpenSearch()
                },
                modifier = Modifier.testTag("rail_command_search"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = stringResource(R.string.cd_command_search),
                )
            }
        },
    ) {
        Spacer(Modifier.height(8.dp))
        items.forEach { item ->
            val selected = item.id == selectedId
            NavigationRailItem(
                selected = selected,
                onClick = {
                    hapticSnap()
                    onSelect(item.id)
                },
                modifier = Modifier.testTag(item.testTag),
                icon = {
                    MorphingNavIcon(
                        icon = if (selected) item.selectedIcon else item.unselectedIcon,
                        contentDescription = item.label,
                        selected = selected,
                    )
                },
                label = if (extendedLabels) {
                    { Text(item.label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                } else {
                    null
                },
                alwaysShowLabel = extendedLabels,
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
        }
    }
}

@Composable
private fun MorphingNavIcon(
    icon: ImageVector,
    contentDescription: String,
    selected: Boolean,
) {
    val reduced = LocalReducedMotion.current
    val scale by animateFloatAsState(
        targetValue = if (selected && !reduced) 1.12f else 1f,
        animationSpec = HabitatExpressiveMotion.spatialFast(),
        label = "nav_icon_morph",
    )
    Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        modifier = Modifier
            .size(22.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
    )
}
