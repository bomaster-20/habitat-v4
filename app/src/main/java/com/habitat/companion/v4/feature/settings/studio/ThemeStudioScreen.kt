package com.habitat.companion.v4.feature.settings.studio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.feature.settings.SettingsUiState
import com.habitat.companion.v4.feature.settings.SettingsViewModel

/**
 * Unified Theme Studio replacing SettingsThemeStudioCard + SettingsMotionPlaygroundCard.
 * Features a pinned hideable Live Preview Card and 14 collapsed-by-default expandable M3E sections.
 */
@Composable
internal fun ThemeStudioScreen(
    state: SettingsUiState,
    viewModel: SettingsViewModel,
    modifier: Modifier = Modifier,
) {
    val config = state.settings.themeConfig
    var previewVisible by remember { mutableStateOf(true) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        StudioLivePreviewCard(
            config = config,
            visible = previewVisible,
            onToggleVisible = { previewVisible = !previewVisible },
        )

        StudioVibeGallerySection(
            config = config,
            canUndo = state.canUndoTheme,
            onApplyVibe = viewModel.studio::applyCuratedVibe,
            onColorScope = viewModel.studio::setColorScope,
            onReroll = viewModel.studio::rerollTheme,
            onUndo = viewModel.studio::undoTheme,
            onToggleLock = viewModel.studio::toggleThemeLocked,
        )

        StudioColorTypographySection(
            config = config,
            onBaseMode = viewModel.studio::setBaseMode,
            onHarmony = viewModel.studio::setHarmonyStyle,
            onSeedHex = viewModel.studio::setCustomSeedHex,
            onCornerStyle = viewModel.studio::setCornerStyle,
            onDensity = viewModel.studio::setDensity,
            onFontPairing = viewModel.studio::setFontPairing,
            onTextScale = viewModel.studio::setTextScale,
            onLetterSpacing = viewModel.studio::setLetterSpacingDelta,
            onBoldHeadings = viewModel.studio::setBoldHeadings,
            onHighContrastText = viewModel.studio::setHighContrastText,
            onCustomFontPath = viewModel.studio::setCustomFontPath,
        )

        StudioBackdropNavMotionSection(
            config = config,
            onAnimatedGradient = viewModel.studio::setAnimatedGradientEnabled,
            onGradientIntensity = viewModel.studio::setGradientIntensity,
            onBackdropPattern = viewModel.studio::setBackdropPattern,
            onNavBarStyle = viewModel.studio::setNavBarStyle,
            onShowLedgerTab = viewModel.studio::setShowLedgerTab,
            onGearGesture = viewModel.studio::setGearGesture,
            onAutoHideStatus = viewModel.studio::setAutoHideStatusCluster,
            onAutoHideBottomNav = viewModel.studio::setAutoHideBottomNav,
            onMotionScale = viewModel.studio::setMotionScale,
            onSimpleMode = viewModel.studio::setSimpleMode,
            onHapticStrength = viewModel.studio::setHapticStrength,
            onPageTransition = viewModel.studio::setPageTransitionStyle,
            onIconAnimations = viewModel.studio::setIconAnimationsEnabled,
        )

        StudioPlaygroundsSection(
            config = config,
            onProgressStyle = viewModel.studio::setProgressStyle,
            onCelebrationStyle = viewModel.studio::setCelebrationStyle,
            onPreviewCelebration = viewModel::triggerCelebrationPreview,
        )

        StudioBehaviorSnapshotsSection(
            settings = state.settings,
            onDialCap = viewModel.modules::setDialCapMinutes,
            onDialTick = viewModel.modules::setDialTickStepMinutes,
            onSpeechLang = viewModel.modules::setSpeechLanguageMode,
            onSpeechAutoRestart = viewModel.modules::setSpeechAutoRestart,
            onPersonality = viewModel.modules::setPersonality,
            onSaveSnapshot = viewModel.studio::saveVibeSnapshot,
            onApplySnapshot = viewModel.studio::applyVibeSnapshot,
            onDeleteSnapshot = viewModel.studio::deleteVibeSnapshot,
            onExportVibeCode = viewModel.studio::exportVibeCode,
            onImportVibeCode = viewModel.studio::importVibeCode,
            onResetTypography = viewModel.studio::resetTypography,
            onResetAll = viewModel.studio::resetAppearance,
        )
    }
}
