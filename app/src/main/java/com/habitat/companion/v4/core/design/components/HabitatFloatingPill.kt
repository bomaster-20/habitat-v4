package com.habitat.companion.v4.core.design.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.motion.HabitatExpressiveMotion
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion
import com.habitat.companion.v4.core.domain.model.TabGestureAction
import com.habitat.companion.v4.core.domain.model.TabGestureMap

/**
 * Floating navigation pill overlaid directly over scrolling content.
 * Supports left/right detached Settings gear (real gear->lens morph) and customizable
 * double-tap & long-press actions on every tab.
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
    visible: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalHabitatDesignTokens.current
    val reduced = LocalReducedMotion.current
    val density = LocalDensity.current
    val selectedIndex = items.indexOfFirst { it.id == selectedId }
    val showIndicator = selectedIndex >= 0

    val animatedIndex = animateFloatAsState(
        targetValue = selectedIndex.coerceAtLeast(0).toFloat(),
        animationSpec = HabitatExpressiveMotion.spatialStandard(),
        label = "floating_pill_indicator_index",
    )
    val chromeAlpha = animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = HabitatExpressiveMotion.effectsFast(),
        label = "floating_pill_alpha",
    )
    val chromeSlide = animateFloatAsState(
        targetValue = if (visible) 0f else 1f,
        animationSpec = HabitatExpressiveMotion.spatialFast(),
        label = "floating_pill_slide",
    )

    val cs = MaterialTheme.colorScheme
    val borderColor = if (tokens.isAmoled) cs.outline.copy(alpha = 0.55f) else cs.outlineVariant.copy(alpha = 0.72f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .graphicsLayer {
                alpha = chromeAlpha.value
                translationY = chromeSlide.value * (size.height + 40f)
            },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        ) {
            if (detachedSettingsItem != null && gearOnLeft) {
                HabitatDetachedGearButton(
                    item = detachedSettingsItem,
                    selected = selectedId == detachedSettingsItem.id,
                    visible = visible,
                    borderColor = borderColor,
                    onSelect = onSelect,
                    onDoubleTapRoot = onSettingsRoot,
                    onLongPressSearch = onOpenSearch,
                )
            }

            Surface(
                modifier = Modifier.weight(1f).height(62.dp).testTag("nav_floating_pill"),
                shape = CircleShape,
                color = cs.surfaceContainerHigh.copy(alpha = if (tokens.isAmoled) 0.96f else 0.94f),
                border = BorderStroke(tokens.hairlineWidth, borderColor),
                tonalElevation = 6.dp,
                shadowElevation = 10.dp,
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth().fillMaxHeight().padding(5.dp)) {
                    val count = items.size.coerceAtLeast(1)
                    val slotWidthDp = maxWidth / count
                    val slotWidthPx = with(density) { slotWidthDp.toPx() }
                    val effectiveIndex = if (reduced) selectedIndex.coerceAtLeast(0).toFloat() else animatedIndex.value

                    if (showIndicator) {
                        Box(
                            modifier = Modifier
                                .width(slotWidthDp)
                                .fillMaxHeight()
                                .graphicsLayer { translationX = effectiveIndex * slotWidthPx }
                                .clip(CircleShape)
                                .background(cs.primaryContainer),
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth().fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
                        items.forEach { item ->
                            HabitatNavPillTabSlot(
                                item = item,
                                selected = item.id == selectedId,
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
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            if (detachedSettingsItem != null && !gearOnLeft) {
                HabitatDetachedGearButton(
                    item = detachedSettingsItem,
                    selected = selectedId == detachedSettingsItem.id,
                    visible = visible,
                    borderColor = borderColor,
                    onSelect = onSelect,
                    onDoubleTapRoot = onSettingsRoot,
                    onLongPressSearch = onOpenSearch,
                )
            }
        }
    }
}
