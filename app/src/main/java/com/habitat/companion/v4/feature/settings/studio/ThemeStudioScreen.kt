package com.habitat.companion.v4.feature.settings.studio

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.layout.AdaptiveTwoPaneLayout
import com.habitat.companion.v4.core.design.motion.HabitatHapticKind
import com.habitat.companion.v4.core.design.motion.rememberHabitatHaptics
import com.habitat.companion.v4.core.domain.model.HeroCardPreset
import com.habitat.companion.v4.feature.settings.SettingsUiState
import com.habitat.companion.v4.feature.settings.SettingsViewModel
import kotlinx.coroutines.delay

private enum class StudioDeckTab(val label: String) {
    VIBE("Colors & Vibes"),
    SCENE("Background & Season"),
    TYPE("Fonts & Reading"),
    HERO("Hero & Card Style"),
    ICON("App Icon & Morphs"),
    CHROME("Bars & Gestures"),
    FEEL("Motion, Haptics & Sound"),
}

/**
 * Slice 4 Studio Workbench (<= 240 lines):
 * - AdaptiveTwoPaneLayout: pinned Canvas top on phone (w/ Hide), left on tablet.
 * - 7-tab Deck Rail: Vibe · Scene · Type · Hero · Icon · Chrome · Feel & Juice.
 * - Sticky bottom dock: Gallery (24) · Undo · Reset.
 */
@Composable
internal fun ThemeStudioScreen(
    state: SettingsUiState,
    viewModel: SettingsViewModel,
    modifier: Modifier = Modifier,
) {
    val config = state.settings.themeConfig
    val haptics = rememberHabitatHaptics()
    var previewVisible by remember { mutableStateOf(true) }
    var galleryOpen by remember { mutableStateOf(false) }
    var cardPulseActive by remember { mutableStateOf(false) }
    var activeDeck by remember { mutableStateOf(StudioDeckTab.VIBE) }

    LaunchedEffect(cardPulseActive) {
        if (cardPulseActive) { delay(650L); cardPulseActive = false }
    }

    val previewBlock: @Composable () -> Unit = {
        StudioLivePreviewCard(
            config = config,
            visible = previewVisible,
            pulseActive = cardPulseActive,
            onToggleVisible = { previewVisible = !previewVisible },
        )
    }

    val workbenchBlock: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StudioDeckTab.entries.forEach { tab ->
                    FilterChip(
                        selected = activeDeck == tab,
                        onClick = { haptics.click(); activeDeck = tab },
                        label = { Text(tab.label, maxLines = 1, softWrap = false) },
                        modifier = Modifier.testTag("studio_deck_${tab.name.lowercase()}"),
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
            ) {
                item(key = "deck_${activeDeck.name}") {
                    when (activeDeck) {
                        StudioDeckTab.VIBE -> StudioThemeColorsSection(
                            config = config, canUndo = state.canUndoTheme,
                            onOpenGallery = { galleryOpen = true },
                            onBaseMode = viewModel.studio::setBaseMode, onColorScope = viewModel.studio::setColorScope,
                            onRotationMode = viewModel.studio::setThemeRotationMode, onHarmony = viewModel.studio::setHarmonyStyle,
                            onSeedHex = viewModel.studio::setCustomSeedHex, onReroll = viewModel.studio::rerollTheme,
                            onUndo = viewModel.studio::undoTheme, onToggleLock = viewModel.studio::toggleThemeLocked,
                            onReset = { viewModel.studio.resetSection("theme") },
                        )
                        StudioDeckTab.SCENE -> StudioBackdropSeasonalSection(
                            config = config,
                            onCornerMeshEnabled = viewModel.studio::setCornerMeshEnabled,
                            onCornerMeshIntensity = viewModel.studio::setCornerMeshIntensity,
                            onAuroraEnabled = viewModel.studio::setAuroraEnabled,
                            onAuroraIntensity = viewModel.studio::setAuroraIntensity,
                            onAuroraSpeed = viewModel.studio::setAuroraSpeed,
                            onCardOpacity = viewModel.studio::setCardOpacity,
                            onSeasonalMode = viewModel.studio::setSeasonalEffectMode,
                            onSeasonalIntensity = viewModel.studio::setSeasonalIntensity,
                            onReset = { viewModel.studio.resetSection("backdrop") },
                        )
                        StudioDeckTab.TYPE -> StudioTypographyCardsSection(
                            config = config, onFontPairing = viewModel.studio::setFontPairing,
                            onTextScale = viewModel.studio::setTextScale, onLetterSpacing = viewModel.studio::setLetterSpacingDelta,
                            onBoldHeadings = viewModel.studio::setBoldHeadings, onHighContrastText = viewModel.studio::setHighContrastText,
                            onCustomFontPath = viewModel.studio::setCustomFontPath, onHeroCardPreset = viewModel.studio::setHeroCardPreset,
                            onCornerStyle = viewModel.studio::setCornerStyle, onDensity = viewModel.studio::setDensity,
                            onReset = { viewModel.studio.resetSection("typography") },
                        )
                        StudioDeckTab.HERO -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Hero Card Preset", style = MaterialTheme.typography.titleMedium)
                            HeroCardPreset.entries.forEach { preset ->
                                FilterChip(
                                    selected = config.heroCardPreset == preset,
                                    onClick = { viewModel.studio.setHeroCardPreset(preset) },
                                    label = { Text(preset.label) },
                                    modifier = Modifier.testTag("studio_hero_${preset.name.lowercase()}"),
                                )
                            }
                        }
                        StudioDeckTab.ICON -> StudioAppIconSection(
                            selectedIconId = state.settings.selectedAppIconId,
                            onIconSelected = viewModel.studio::setSelectedAppIconId,
                        )
                        StudioDeckTab.CHROME -> StudioNavGesturesSection(
                            config = config, onNavBarStyle = viewModel.studio::setNavBarStyle,
                            onGearOnLeft = viewModel.studio::setGearOnLeft, onShowLedgerTab = viewModel.studio::setShowLedgerTab,
                            onStatusClusterMode = viewModel.studio::setStatusClusterMode, onTabGestures = viewModel.studio::setTabGestures,
                            onCameraDoubleTapFlip = viewModel.studio::setCameraDoubleTapFlipEnabled,
                            onCameraDefaultDetent = viewModel.studio::setCameraDefaultDetent,
                            onAutoHideBottomNav = viewModel.studio::setAutoHideBottomNav,
                            onAutoHideStatus = viewModel.studio::setAutoHideStatusCluster,
                            onReset = { viewModel.studio.resetSection("navigation") },
                        )
                        StudioDeckTab.FEEL -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            StudioMotionHapticsSection(
                                config = config, dialCapMinutes = state.settings.dialCapMinutes,
                                dialTickStepMinutes = state.settings.dialTickStepMinutes,
                                onIconMorphCurve = viewModel.studio::setIconMorphCurve,
                                onIconMorphSkew = viewModel.studio::setIconMorphSkewStrength,
                                onProgressStyle = viewModel.studio::setProgressStyle,
                                onDialCap = viewModel.modules::setDialCapMinutes, onDialTick = viewModel.modules::setDialTickStepMinutes,
                                onBoatTilt = viewModel.studio::setBoatTiltStrength, onMotionScale = viewModel.studio::setMotionScale,
                                onSimpleMode = viewModel.studio::setSimpleMode, onPageTransition = viewModel.studio::setPageTransitionStyle,
                                onHapticStrength = viewModel.studio::setHapticStrength, onHapticChannels = viewModel.studio::setHapticChannels,
                                onReset = { viewModel.studio.resetSection("motion") },
                            )
                            StudioCelebrationsPresetsSection(
                                settings = state.settings,
                                onTaskCelebrationMode = viewModel.studio::setTaskCelebrationMode,
                                onCelebrationStyle = viewModel.studio::setCelebrationStyle,
                                onCollapseDelayMs = viewModel.studio::setTaskCollapseDelayMs,
                                onPreviewCardPop = {
                                    previewVisible = true; cardPulseActive = true
                                    haptics.perform(HabitatHapticKind.TASK_COMPLETE, forceTest = true)
                                },
                                onPreviewKineticBurst = viewModel::triggerCelebrationPreview,
                                onPersonality = viewModel.modules::setPersonality,
                                onPlayfulVibesEnabled = viewModel.studio::setPlayfulVibesEnabled,
                                onSaveSnapshot = viewModel.studio::saveVibeSnapshot,
                                onApplySnapshot = viewModel.studio::applyVibeSnapshot,
                                onDeleteSnapshot = viewModel.studio::deleteVibeSnapshot,
                                onExportVibeCode = viewModel.studio::exportVibeCode,
                                onImportVibeCode = viewModel.studio::importVibeCode,
                                onResetSection = { viewModel.studio.resetSection("celebrations") },
                                onResetAll = viewModel.studio::resetAppearance,
                            )
                        }
                    }
                }
                item(key = "studio_bottom_pad") { Spacer(Modifier.height(12.dp)) }
            }

            // Sticky Bottom Workbench Dock (no double nav bar inside Studio!)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { galleryOpen = true }, shape = CircleShape, modifier = Modifier.weight(1.2f).testTag("studio_dock_gallery")) {
                    Text("Gallery (24)", maxLines = 1, softWrap = false)
                }
                OutlinedButton(onClick = viewModel.studio::undoTheme, enabled = state.canUndoTheme, shape = CircleShape, modifier = Modifier.weight(0.9f)) {
                    Text("Undo", maxLines = 1, softWrap = false)
                }
                OutlinedButton(onClick = { viewModel.studio.resetAppearance() }, shape = CircleShape, modifier = Modifier.weight(0.9f)) {
                    Text("Reset", maxLines = 1, softWrap = false)
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }

    val layout = com.habitat.companion.v4.core.design.layout.LocalHabitatLayout.current
    if (layout.isTwoPane) {
        AdaptiveTwoPaneLayout(
            modifier = modifier.fillMaxSize(),
            leadingPaneWidth = 310.dp,
            leading = { previewBlock() },
            trailing = { workbenchBlock() },
        )
    } else {
        Column(modifier = modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            previewBlock()
            androidx.compose.foundation.layout.Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                workbenchBlock()
            }
        }
    }

    if (galleryOpen) {
        StudioThemeGallerySheet(config = config, onSelectTheme = viewModel.studio::applyCuratedVibe, onDismiss = { galleryOpen = false })
    }
}
