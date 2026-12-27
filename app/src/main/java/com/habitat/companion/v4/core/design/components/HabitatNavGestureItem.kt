package com.habitat.companion.v4.core.design.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.habitat.companion.v4.core.design.motion.HabitatExpressiveMotion
import com.habitat.companion.v4.core.design.motion.HabitatGearSearchGlyph
import com.habitat.companion.v4.core.design.motion.HabitatMorphIcon
import com.habitat.companion.v4.core.design.motion.HabitatPageTransitions
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.design.motion.rememberHabitatHaptics
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion
import com.habitat.companion.v4.core.domain.model.TabGestureAction
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Icon-only inactive -> horizontally expanding active [Icon + Label] nav tab slot.
 * Zero label text when inactive; full contentDescription preserved for accessibility.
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
    val tokens = LocalHabitatDesignTokens.current
    val haptics = rememberHabitatHaptics()
    var tapTrigger by remember { mutableIntStateOf(0) }

    val tint by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = HabitatExpressiveMotion.effectsFast(),
        label = "floating_pill_item_tint",
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected && !reduced) 1.06f else 1f,
        animationSpec = HabitatExpressiveMotion.spatialFast(),
        label = "floating_pill_item_scale",
    )

    Row(
        modifier = modifier
            .fillMaxHeight()
            .clip(CircleShape)
            .semantics { contentDescription = item.label }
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
            .padding(horizontal = if (selected) 10.dp else 4.dp)
            .testTag(item.testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (selected) 6.dp else 0.dp, Alignment.CenterHorizontally),
    ) {
        HabitatMorphIcon(
            idleIcon = item.unselectedIcon,
            activeIcon = item.selectedIcon,
            contentDescription = null,
            active = selected,
            trigger = tapTrigger,
            passiveKey = selected,
            motionKind = IconMotionKind.NAV_TAB_POP,
            tint = tint,
            iconSize = 21.dp,
            modifier = Modifier.graphicsLayer { scaleX = iconScale; scaleY = iconScale },
        )
        AnimatedVisibility(
            visible = selected,
            enter = expandHorizontally(HabitatPageTransitions.intSizeSpringSpec(0.84f, 520f, reduced, tokens.motionScale)) + fadeIn(HabitatExpressiveMotion.effectsFast()),
            exit = shrinkHorizontally(HabitatPageTransitions.intSizeSpringSpec(0.88f, 560f, reduced, tokens.motionScale)) + fadeOut(HabitatExpressiveMotion.effectsFast()),
        ) {
            Text(
                text = item.label,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                color = tint,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Detached circular precision Settings gear button (NO text expansion!).
 * - Click: mechanical 52° rotational morph + detent haptic; re-tapping inside Settings sub-pages returns to Settings root.
 * - Long-press: teeth retract into lens morph + circular hold-progress ring -> Global Command Search.
 */
@Composable
internal fun HabitatDetachedGearButton(
    item: NavChromeItem,
    selected: Boolean,
    visible: Boolean,
    borderColor: Color,
    onSelect: (String) -> Unit,
    onDoubleTapRoot: () -> Unit,
    onLongPressSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalHabitatDesignTokens.current
    val haptics = rememberHabitatHaptics()
    val scope = rememberCoroutineScope()
    var morphToSearch by remember { mutableStateOf(false) }
    var tabSwitchTrigger by remember { mutableIntStateOf(0) }
    val holdProgress = remember { Animatable(0f) }

    LaunchedEffect(morphToSearch) {
        if (morphToSearch) {
            delay(520L)
            morphToSearch = false
        }
    }

    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
            .size(58.dp)
            .clip(CircleShape)
            .semantics { contentDescription = "Settings. Hold for Search." }
            .pointerInput(visible, item.id, onSelect, onDoubleTapRoot, onLongPressSearch) {
                detectTapGestures(
                    onPress = {
                        if (!visible) return@detectTapGestures
                        val animJob = scope.launch {
                            holdProgress.snapTo(0f)
                            holdProgress.animateTo(1f, HabitatPageTransitions.floatSpec(480, false, tokens.motionScale))
                        }
                        tryAwaitRelease()
                        animJob.cancel()
                        scope.launch { holdProgress.snapTo(0f) }
                    },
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
                holdProgress = holdProgress.value,
            )
        }
    }
}
