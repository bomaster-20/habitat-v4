package com.habitat.companion.v4.core.design.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.habitat.companion.v4.core.design.motion.HabitatExpressiveMotion
import com.habitat.companion.v4.core.design.motion.HabitatGearSearchGlyph
import com.habitat.companion.v4.core.design.motion.HabitatMorphIcon
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.design.motion.rememberHabitatHaptics
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion
import com.habitat.companion.v4.core.domain.model.TabGestureAction
import kotlinx.coroutines.delay

/**
 * Reusable gesture-enabled navigation tab slot supporting tap, customizable double-tap,
 * and long-press with immediate haptics.tabGesture() + NAV_TAB_POP squash/skewX.
 */
@Composable
internal fun HabitatNavPillTabSlot(
    item: NavChromeItem,
    selected: Boolean,
    visible: Boolean,
    doubleTapAction: TabGestureAction,
    longPressAction: TabGestureAction,
    onSelect: (String) -> Unit,
    onGestureAction: (TabGestureAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduced = LocalReducedMotion.current
    val haptics = rememberHabitatHaptics()
    var tapTrigger by remember { mutableIntStateOf(0) }

    val tint by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = HabitatExpressiveMotion.effectsFast(),
        label = "floating_pill_item_tint",
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected && !reduced) 1.08f else 1f,
        animationSpec = HabitatExpressiveMotion.spatialFast(),
        label = "floating_pill_item_scale",
    )

    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(CircleShape)
            .pointerInput(visible, item.id, doubleTapAction, longPressAction, onSelect, onGestureAction) {
                detectTapGestures(
                    onTap = {
                        if (visible) {
                            haptics.click()
                            tapTrigger++
                            onSelect(item.id)
                        }
                    },
                    onDoubleTap = if (doubleTapAction != TabGestureAction.NONE) {
                        {
                            if (visible) {
                                haptics.tabGesture()
                                tapTrigger++
                                onGestureAction(doubleTapAction)
                            }
                        }
                    } else null,
                    onLongPress = if (longPressAction != TabGestureAction.NONE) {
                        {
                            if (visible) {
                                haptics.tabGesture()
                                tapTrigger++
                                onGestureAction(longPressAction)
                            }
                        }
                    } else null,
                )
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
            trigger = tapTrigger,
            passiveKey = selected,
            motionKind = IconMotionKind.NAV_TAB_POP,
            tint = tint,
            iconSize = 21.dp,
            modifier = Modifier.graphicsLayer { scaleX = iconScale; scaleY = iconScale },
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

/**
 * Detached circular Settings button locked to Double-Tap -> Settings Root,
 * Long-Press -> Global Search with real geometric gear-to-lens Canvas morph.
 */
@Composable
internal fun HabitatDetachedGearButton(
    item: NavChromeItem,
    selected: Boolean,
    visible: Boolean,
    borderColor: androidx.compose.ui.graphics.Color,
    onSelect: (String) -> Unit,
    onDoubleTapRoot: () -> Unit,
    onLongPressSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalHabitatDesignTokens.current
    val haptics = rememberHabitatHaptics()
    var morphToSearch by remember { mutableStateOf(false) }
    var tabSwitchTrigger by remember { mutableIntStateOf(0) }

    LaunchedEffect(morphToSearch) {
        if (morphToSearch) {
            delay(520L)
            morphToSearch = false
        }
    }

    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
            .size(62.dp)
            .clip(CircleShape)
            .pointerInput(visible, item.id, onSelect, onDoubleTapRoot, onLongPressSearch) {
                detectTapGestures(
                    onTap = {
                        if (visible) {
                            haptics.click()
                            tabSwitchTrigger++
                            onSelect(item.id)
                        }
                    },
                    onDoubleTap = {
                        if (visible) {
                            haptics.tabGesture()
                            tabSwitchTrigger++
                            onDoubleTapRoot()
                        }
                    },
                    onLongPress = {
                        if (visible) {
                            haptics.tabGesture()
                            morphToSearch = true
                            onLongPressSearch()
                        }
                    },
                )
            }
            .testTag(item.testTag),
        shape = CircleShape,
        color = if (morphToSearch || selected) cs.primaryContainer else cs.surfaceContainerHigh.copy(alpha = if (tokens.isAmoled) 0.96f else 0.94f),
        border = BorderStroke(tokens.hairlineWidth, borderColor),
        tonalElevation = 6.dp,
        shadowElevation = 10.dp,
    ) {
        Box(contentAlignment = Alignment.Center) {
            HabitatGearSearchGlyph(
                isSearch = morphToSearch,
                color = if (morphToSearch || selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                size = 24.dp,
                isSelected = selected,
                tabSwitchTrigger = tabSwitchTrigger,
            )
        }
    }
}
