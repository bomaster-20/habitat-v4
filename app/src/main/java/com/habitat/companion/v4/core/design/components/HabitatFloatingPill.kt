package com.habitat.companion.v4.core.design.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.motion.HabitatExpressiveMotion
import com.habitat.companion.v4.core.design.motion.HabitatPageTransitions
import com.habitat.companion.v4.core.design.motion.rememberHabitatHaptics
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion
import com.habitat.companion.v4.core.domain.chrome.HabitatNavMath
import com.habitat.companion.v4.core.domain.model.TabGestureAction
import com.habitat.companion.v4.core.domain.model.TabGestureMap
import kotlin.math.abs

/**
 * Smart Floating Navigation Pill:
 * - Icon-only inactive -> horizontally expanding active [Icon + Label]
 * - Signed directional capsule stretch & lean (L->R leans +dir, R->L leans -dir)
 * - Scroll-DOWN morphs smoothly into a sleek ~5dp slim bottom indicator bar inside a >=48dp tap zone
 * - Tap anywhere in slim zone OR flick up morphs pill right back!
 * - Detached precision Settings gear never expands into text.
 */
@Composable
internal fun HabitatFloatingPillBar(
    items: List<NavChromeItem>,
    selectedId: String,
    detachedSettingsItem: NavChromeItem?,
    gearOnLeft: Boolean = false,
    tabGestures: TabGestureMap = TabGestureMap(),
    onSelect: (String) -> Unit,
    onGestureAction: (TabGestureAction) -> Unit,
    onOpenSearch: () -> Unit,
    onSettingsRoot: () -> Unit = { onSelect("settings") },
    onRevealFromSlim: () -> Unit = {},
    visible: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalHabitatDesignTokens.current
    val reduced = LocalReducedMotion.current
    val density = LocalDensity.current
    val haptics = rememberHabitatHaptics()
    val selectedIndex = items.indexOfFirst { it.id == selectedId }
    val showIndicator = selectedIndex >= 0

    var prevIndex by remember { mutableIntStateOf(selectedIndex.coerceAtLeast(0)) }
    var travelDir by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(selectedIndex) {
        if (selectedIndex >= 0 && selectedIndex != prevIndex) {
            travelDir = HabitatNavMath.travelDirection(prevIndex, selectedIndex)
            prevIndex = selectedIndex
        }
    }

    val animatedIndex = animateFloatAsState(
        targetValue = selectedIndex.coerceAtLeast(0).toFloat(),
        animationSpec = HabitatPageTransitions.springSpec(0.84f, 520f, reduced, tokens.motionScale),
        label = "floating_pill_indicator_index",
    )
    val morphFraction by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = HabitatPageTransitions.springSpec(0.82f, 460f, reduced, tokens.motionScale),
        label = "floating_pill_slim_morph",
    )
    val cs = MaterialTheme.colorScheme
    val borderColor = if (tokens.isAmoled) cs.outline.copy(alpha = 0.55f) else cs.outlineVariant.copy(alpha = 0.72f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("nav_chrome_container"),
        contentAlignment = Alignment.BottomCenter,
    ) {
        // Slim bottom morph bar (>= 48dp invisible tap & flick-up reveal zone!)
        if (morphFraction < 0.85f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() },
                        onClick = { haptics.click(); onRevealFromSlim() },
                    )
                    .pointerInput(onRevealFromSlim) {
                        detectVerticalDragGestures { _, dragAmount ->
                            if (dragAmount < -6f) {
                                haptics.click()
                                onRevealFromSlim()
                            }
                        }
                    }
                    .semantics { contentDescription = "Show navigation bar" }
                    .testTag("nav_slim_reveal_zone"),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Box(
                    modifier = Modifier
                        .padding(bottom = 10.dp)
                        .width(108.dp)
                        .height(5.dp)
                        .graphicsLayer {
                            alpha = (1f - morphFraction).coerceIn(0f, 1f)
                            scaleX = 0.75f + (1f - morphFraction) * 0.25f
                        }
                        .clip(CircleShape)
                        .background(cs.primary.copy(alpha = 0.78f))
                        .testTag("nav_slim_indicator_bar"),
                )
            }
        }

        // Full floating pill + detached gear
        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .graphicsLayer {
                    alpha = morphFraction.coerceIn(0f, 1f)
                    scaleX = 0.68f + morphFraction * 0.32f
                    scaleY = 0.24f + morphFraction * 0.76f
                    translationY = (1f - morphFraction) * (size.height * 0.65f + 22f)
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        ) {
            if (detachedSettingsItem != null && gearOnLeft) {
                HabitatDetachedGearButton(
                    item = detachedSettingsItem, selected = selectedId == detachedSettingsItem.id,
                    visible = visible, borderColor = borderColor, onSelect = onSelect,
                    onDoubleTapRoot = onSettingsRoot, onLongPressSearch = onOpenSearch,
                )
            }

            Surface(
                modifier = Modifier.weight(1f).height(58.dp).testTag("nav_floating_pill"),
                shape = CircleShape,
                color = cs.surfaceContainerHigh.copy(alpha = if (tokens.isAmoled) 0.96f else 0.94f),
                border = BorderStroke(tokens.hairlineWidth, borderColor),
                tonalElevation = 6.dp,
                shadowElevation = 10.dp,
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth().fillMaxHeight().padding(5.dp)) {
                    val count = items.size.coerceAtLeast(1)
                    val activeWeight = 1.65f
                    val inactiveWeight = 1.0f
                    val totalWeight = if (showIndicator) activeWeight + (count - 1) * inactiveWeight else count * inactiveWeight
                    val unitPx = with(density) { (maxWidth / totalWeight).toPx() }
                    val indicatorWidthDp = if (showIndicator) maxWidth * (activeWeight / totalWeight) else maxWidth / count
                    val effectiveIndex = if (reduced) selectedIndex.coerceAtLeast(0).toFloat() else animatedIndex.value
                    val dist = abs(effectiveIndex - selectedIndex.coerceAtLeast(0))
                    val flightProgress = (1f - dist.coerceIn(0f, 1f))
                    val stretchX = if (reduced) 1f else HabitatNavMath.indicatorStretchX(flightProgress)
                    val leanSkewDeg = if (reduced) 0f else HabitatNavMath.indicatorSkewDegrees(travelDir, flightProgress, tokens.iconMorphSkewStrength)
                    val midFlight = (1f - abs(flightProgress * 2f - 1f)).coerceIn(0f, 1f)
                    val squashY = if (reduced) 1f else 1f - (0.09f * midFlight)

                    if (showIndicator) {
                        Box(
                            modifier = Modifier
                                .width(indicatorWidthDp)
                                .fillMaxHeight()
                                .graphicsLayer {
                                    translationX = effectiveIndex * unitPx
                                    scaleX = stretchX
                                    scaleY = squashY
                                    rotationZ = leanSkewDeg * 0.22f
                                }
                                .clip(CircleShape)
                                .background(cs.primaryContainer),
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth().fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
                        items.forEach { item ->
                            val isSel = item.id == selectedId
                            HabitatNavPillTabSlot(
                                item = item,
                                selected = isSel,
                                visible = visible,
                                doubleTapAction = tabGestures.doubleTapFor(item.id),
                                longPressAction = tabGestures.longPressFor(item.id),
                                onSelect = onSelect,
                                onGestureAction = { action ->
                                    when (action) {
                                        TabGestureAction.GLOBAL_SEARCH -> onOpenSearch()
                                        TabGestureAction.SETTINGS_ROOT -> onSettingsRoot()
                                        else -> onGestureAction(action)
                                    }
                                },
                                modifier = Modifier.weight(if (isSel) activeWeight else inactiveWeight),
                            )
                        }
                    }
                }
            }

            if (detachedSettingsItem != null && !gearOnLeft) {
                HabitatDetachedGearButton(
                    item = detachedSettingsItem, selected = selectedId == detachedSettingsItem.id,
                    visible = visible, borderColor = borderColor, onSelect = onSelect,
                    onDoubleTapRoot = onSettingsRoot, onLongPressSearch = onOpenSearch,
                )
            }
        }
    }
}
