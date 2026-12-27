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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.habitat.companion.v4.core.design.motion.HabitatExpressiveMotion
import com.habitat.companion.v4.core.design.motion.HabitatMorphIcon
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.design.motion.rememberHabitatHapticSnap
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion
import com.habitat.companion.v4.core.domain.model.GearGesture
import kotlinx.coroutines.delay

/**
 * Floating navigation pill overlaid directly over scrolling content.
 * Default DETACHED mode renders 3-tab pill (Home | Tasks | Proofs) + detached circular Settings gear.
 * Double-tapping (or long-pressing per gearGesture) the gear morphs it into Search and opens Global Search.
 */
@Composable
internal fun HabitatFloatingPillBar(
    items: List<NavChromeItem>,
    selectedId: String,
    detachedSettingsItem: NavChromeItem?,
    gearGesture: GearGesture = GearGesture.DOUBLE_TAP_SEARCH,
    onSelect: (String) -> Unit,
    onOpenSearch: () -> Unit,
    visible: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalHabitatDesignTokens.current
    val reduced = LocalReducedMotion.current
    val hapticSnap = rememberHabitatHapticSnap()
    val density = LocalDensity.current
    val selectedIndex = items.indexOfFirst { it.id == selectedId }
    val showIndicator = selectedIndex >= 0
    var navTapTrigger by remember { mutableIntStateOf(0) }
    var gearMorphToSearch by remember { mutableStateOf(false) }
    var gearMorphTrigger by remember { mutableIntStateOf(0) }

    LaunchedEffect(gearMorphToSearch) {
        if (gearMorphToSearch) {
            delay(420L)
            gearMorphToSearch = false
        }
    }

    val animatedIndex by animateFloatAsState(
        targetValue = selectedIndex.coerceAtLeast(0).toFloat(),
        animationSpec = HabitatExpressiveMotion.spatialStandard(),
        label = "floating_pill_indicator_index",
    )
    val chromeAlpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = HabitatExpressiveMotion.effectsFast(),
        label = "floating_pill_alpha",
    )
    val chromeSlide by animateFloatAsState(
        targetValue = if (visible) 0f else 1f,
        animationSpec = HabitatExpressiveMotion.spatialFast(),
        label = "floating_pill_slide",
    )

    val borderColor = if (tokens.isAmoled) {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .graphicsLayer {
                alpha = chromeAlpha
                translationY = chromeSlide * (size.height + 40f)
            },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(62.dp)
                    .pointerInput(onOpenSearch) {
                        detectTapGestures(onDoubleTap = { onOpenSearch() })
                    }
                    .testTag("nav_floating_pill"),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(
                    alpha = if (tokens.isAmoled) 0.96f else 0.94f,
                ),
                border = BorderStroke(tokens.hairlineWidth, borderColor),
                tonalElevation = 6.dp,
                shadowElevation = 10.dp,
            ) {
                BoxWithConstraints(
                    modifier = Modifier.fillMaxWidth().fillMaxHeight().padding(5.dp),
                ) {
                    val count = items.size.coerceAtLeast(1)
                    val slotWidthDp = maxWidth / count
                    val slotWidthPx = with(density) { slotWidthDp.toPx() }
                    val effectiveIndex = if (reduced) selectedIndex.coerceAtLeast(0).toFloat() else animatedIndex

                    if (showIndicator) {
                        Box(
                            modifier = Modifier
                                .width(slotWidthDp)
                                .fillMaxHeight()
                                .graphicsLayer { translationX = effectiveIndex * slotWidthPx }
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().fillMaxHeight(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        items.forEach { item ->
                            val selected = item.id == selectedId
                            val tint by animateColorAsState(
                                targetValue = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                animationSpec = HabitatExpressiveMotion.effectsFast(),
                                label = "floating_pill_item_tint",
                            )
                            val iconScale by animateFloatAsState(
                                targetValue = if (selected && !reduced) 1.08f else 1f,
                                animationSpec = HabitatExpressiveMotion.spatialFast(),
                                label = "floating_pill_item_scale",
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .clickable(
                                        enabled = visible,
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                    ) {
                                        hapticSnap()
                                        navTapTrigger++
                                        onSelect(item.id)
                                    }
                                    .testTag(item.testTag),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                HabitatMorphIcon(
                                    idleIcon = item.unselectedIcon,
                                    activeIcon = item.selectedIcon,
                                    contentDescription = item.label,
                                    active = selected,
                                    trigger = if (selected) navTapTrigger else 0,
                                    passiveKey = selected,
                                    motionKind = item.motionKind,
                                    tint = tint,
                                    iconSize = 21.dp,
                                    modifier = Modifier.graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    },
                                )
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    ),
                                    color = tint,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            if (detachedSettingsItem != null) {
                val gearSelected = selectedId == detachedSettingsItem.id
                val triggerSearchMorph = {
                    hapticSnap()
                    gearMorphToSearch = true
                    gearMorphTrigger++
                    onOpenSearch()
                }
                Surface(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .pointerInput(gearGesture, visible, detachedSettingsItem.id, onOpenSearch, onSelect) {
                            detectTapGestures(
                                onTap = {
                                    if (visible) {
                                        hapticSnap()
                                        gearMorphTrigger++
                                        onSelect(detachedSettingsItem.id)
                                    }
                                },
                                onDoubleTap = if (gearGesture == GearGesture.DOUBLE_TAP_SEARCH) {
                                    { if (visible) triggerSearchMorph() }
                                } else null,
                                onLongPress = if (gearGesture == GearGesture.LONG_PRESS_SEARCH) {
                                    { if (visible) triggerSearchMorph() }
                                } else null,
                            )
                        }
                        .testTag(detachedSettingsItem.testTag),
                    shape = CircleShape,
                    color = if (gearMorphToSearch || gearSelected) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (tokens.isAmoled) 0.96f else 0.94f),
                    border = BorderStroke(tokens.hairlineWidth, borderColor),
                    tonalElevation = 6.dp,
                    shadowElevation = 10.dp,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        HabitatMorphIcon(
                            idleIcon = if (gearSelected) Icons.Filled.Settings else Icons.Outlined.Settings,
                            activeIcon = Icons.Outlined.Search,
                            active = gearMorphToSearch,
                            trigger = gearMorphTrigger,
                            passiveKey = gearSelected to gearMorphToSearch,
                            motionKind = if (gearMorphToSearch) IconMotionKind.LENS_CLICK else IconMotionKind.SPIN_SETTLE,
                            tint = if (gearMorphToSearch || gearSelected) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            contentDescription = if (gearMorphToSearch) "Global Search" else detachedSettingsItem.label,
                            iconSize = 24.dp,
                        )
                    }
                }
            }
        }
    }
}
