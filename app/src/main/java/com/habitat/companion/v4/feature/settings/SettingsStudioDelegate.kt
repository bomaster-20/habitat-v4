package com.habitat.companion.v4.feature.settings

import com.habitat.companion.v4.core.domain.model.BackdropPattern
import com.habitat.companion.v4.core.domain.model.BoatTiltStrength
import com.habitat.companion.v4.core.domain.model.CameraSnapDetent
import com.habitat.companion.v4.core.domain.model.CelebrationStyle
import com.habitat.companion.v4.core.domain.model.GearGesture
import com.habitat.companion.v4.core.domain.model.HabitatBaseMode
import com.habitat.companion.v4.core.domain.model.HabitatColorScope
import com.habitat.companion.v4.core.domain.model.HabitatCornerStyle
import com.habitat.companion.v4.core.domain.model.HabitatDensity
import com.habitat.companion.v4.core.domain.model.HabitatFontPairing
import com.habitat.companion.v4.core.domain.model.HabitatNavBarStyle
import com.habitat.companion.v4.core.domain.model.HabitatPresetId
import com.habitat.companion.v4.core.domain.model.HabitatProgressStyle
import com.habitat.companion.v4.core.domain.model.HabitatThemeConfig
import com.habitat.companion.v4.core.domain.model.HapticChannelConfig
import com.habitat.companion.v4.core.domain.model.HapticStrength
import com.habitat.companion.v4.core.domain.model.HarmonyStyle
import com.habitat.companion.v4.core.domain.model.HeroCardPreset
import com.habitat.companion.v4.core.domain.model.IconMorphCurve
import com.habitat.companion.v4.core.domain.model.PageTransitionStyle
import com.habitat.companion.v4.core.domain.model.SeasonalEffectMode
import com.habitat.companion.v4.core.domain.model.StatusClusterMode
import com.habitat.companion.v4.core.domain.model.TabGestureMap
import com.habitat.companion.v4.core.domain.model.TaskCelebrationMode
import com.habitat.companion.v4.core.domain.model.ThemeRotationMode
import com.habitat.companion.v4.core.domain.model.ThemeVibeSnapshot
import com.habitat.companion.v4.core.domain.repository.SettingsRepository
import com.habitat.companion.v4.core.domain.theme.CuratedThemeSpec
import com.habitat.companion.v4.core.domain.theme.HabitatSeedPaletteGenerator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import java.util.UUID

/**
 * Extracted delegate owning all Theme Studio appearance, typography, motion,
 * progress style, 24-vibe preset, snapshot & Vibe Code JSON operations.
 */
class SettingsStudioDelegate(
    private val settingsRepository: SettingsRepository,
    private val scope: CoroutineScope,
    private val currentConfig: () -> HabitatThemeConfig,
    private val pushUndo: (String, HarmonyStyle) -> Unit,
    private val popUndo: () -> Pair<String, HarmonyStyle>?,
    private val onStatus: (String, Boolean) -> Unit,
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun setBaseMode(mode: HabitatBaseMode) = mutate { it.copy(baseMode = mode) }
    fun setColorScope(scope: HabitatColorScope) = mutate { it.copy(colorScope = scope) }
    fun setPresetId(preset: HabitatPresetId) = mutate { it.copy(presetId = preset) }
    fun setCornerStyle(style: HabitatCornerStyle) = mutate { it.copy(cornerStyle = style) }
    fun setDensity(density: HabitatDensity) = mutate { it.copy(density = density) }
    fun setFontPairing(pairing: HabitatFontPairing) = mutate { it.copy(fontPairing = pairing) }
    fun setTextScale(scale: Float) = mutate { it.copy(textScale = scale.coerceIn(0.85f, 1.30f)) }
    fun setLetterSpacingDelta(delta: Float) = mutate { it.copy(letterSpacingDelta = delta.coerceIn(-0.04f, 0.12f)) }
    fun setBoldHeadings(enabled: Boolean) = mutate { it.copy(boldHeadings = enabled) }
    fun setHighContrastText(enabled: Boolean) = mutate { it.copy(highContrastText = enabled) }
    fun setCustomFontPath(path: String?) = mutate { it.copy(customFontPath = path) }
    fun setHeroCardPreset(preset: HeroCardPreset) = mutate { it.copy(heroCardPreset = preset) }
    fun setMotionScale(scale: Float) = mutate { it.copy(motionScale = scale) }
    fun setSimpleMode(enabled: Boolean) = mutate { it.copy(simpleMode = enabled) }
    fun setIconMorphCurve(curve: IconMorphCurve) = mutate { it.copy(iconMorphCurve = curve) }
    fun setIconMorphSkewStrength(strength: Float) = mutate { it.copy(iconMorphSkewStrength = strength.coerceIn(0f, 1.5f)) }
    fun setBoatTiltStrength(strength: BoatTiltStrength) = mutate { it.copy(boatTiltStrength = strength) }
    fun setNavBarStyle(style: HabitatNavBarStyle) = mutate { it.copy(navBarStyle = style) }
    fun setGearOnLeft(left: Boolean) = mutate { it.copy(gearOnLeft = left) }
    fun setShowLedgerTab(show: Boolean) = mutate { it.copy(showLedgerTab = show) }
    fun setStatusClusterMode(mode: StatusClusterMode) = mutate { it.copy(statusClusterMode = mode) }
    fun setGearGesture(gesture: GearGesture) = mutate { it.copy(gearGesture = gesture) }
    fun setTabGestures(map: TabGestureMap) = mutate { it.copy(tabGestures = map) }
    fun setCameraDoubleTapFlipEnabled(enabled: Boolean) = mutate { it.copy(cameraDoubleTapFlipEnabled = enabled) }
    fun setCameraDefaultDetent(detent: CameraSnapDetent) = mutate { it.copy(cameraDefaultDetent = detent) }
    fun setProgressStyle(style: HabitatProgressStyle) = mutate { it.copy(progressStyle = style) }
    fun setTaskCelebrationMode(mode: TaskCelebrationMode) = mutate { it.copy(taskCelebrationMode = mode) }
    fun setCelebrationStyle(style: CelebrationStyle) = mutate { it.copy(celebrationStyle = style) }
    fun setTaskCollapseDelayMs(delayMs: Int) = mutate { it.copy(taskCollapseDelayMs = delayMs.coerceIn(0, 1200)) }
    fun setPageTransitionStyle(style: PageTransitionStyle) = mutate { it.copy(pageTransitionStyle = style) }
    fun setPassiveStatusMorphEnabled(enabled: Boolean) = mutate { it.copy(passiveStatusMorphEnabled = enabled) }
    fun setHapticsEnabled(enabled: Boolean) = mutate { it.copy(hapticsEnabled = enabled) }
    fun setHapticStrength(strength: HapticStrength) = mutate { it.copy(hapticStrength = strength, hapticsEnabled = strength != HapticStrength.OFF) }
    fun setHapticChannels(channels: HapticChannelConfig) = mutate { it.copy(hapticChannels = channels) }
    fun setThemeRotationMode(mode: ThemeRotationMode) = mutate { it.copy(themeRotationMode = mode) }
    fun setCornerMeshEnabled(enabled: Boolean) = mutate { it.copy(cornerMeshEnabled = enabled) }
    fun setCornerMeshIntensity(value: Float) = mutate { it.copy(cornerMeshIntensity = value.coerceIn(0f, 1f)) }
    fun setAuroraEnabled(enabled: Boolean) = mutate { it.copy(auroraEnabled = enabled) }
    fun setAuroraIntensity(value: Float) = mutate { it.copy(auroraIntensity = value.coerceIn(0f, 1f)) }
    fun setAuroraSpeed(value: Float) = mutate { it.copy(auroraSpeed = value.coerceIn(0.25f, 2.0f)) }
    fun setCardOpacity(value: Float) = mutate { it.copy(cardOpacity = value.coerceIn(0.55f, 1.0f)) }
    fun setSeasonalEffectMode(mode: SeasonalEffectMode) = mutate { it.copy(seasonalEffectMode = mode) }
    fun setSeasonalIntensity(value: Float) = mutate { it.copy(seasonalIntensity = value.coerceIn(0f, 1f)) }
    fun setAnimatedGradientEnabled(enabled: Boolean) = mutate { it.copy(cornerMeshEnabled = enabled, auroraEnabled = enabled) }
    fun setGradientIntensity(percent: Int) {
        val v = (percent / 100f).coerceIn(0f, 1f)
        mutate { it.copy(cornerMeshIntensity = v, auroraIntensity = (v * 0.85f).coerceIn(0f, 1f)) }
    }
    fun setBackdropPattern(pattern: BackdropPattern) = mutate {
        when (pattern) {
            BackdropPattern.RADIAL_ORBS -> it.copy(cornerMeshEnabled = true, auroraEnabled = false)
            BackdropPattern.AURORA_SWEEP -> it.copy(cornerMeshEnabled = false, auroraEnabled = true)
            BackdropPattern.BLENDED -> it.copy(cornerMeshEnabled = true, auroraEnabled = true)
            BackdropPattern.FLAT_CLEAN -> it.copy(cornerMeshEnabled = false, auroraEnabled = false)
        }
    }
    fun setSmartChromeAutoHide(enabled: Boolean) = mutate { it.copy(smartChromeAutoHide = enabled) }
    fun setAutoHideStatusCluster(enabled: Boolean) = mutate { it.copy(autoHideStatusCluster = enabled) }
    fun setAutoHideBottomNav(enabled: Boolean) = mutate { it.copy(autoHideBottomNav = enabled) }
    fun setPlayfulVibesEnabled(enabled: Boolean) = mutate { it.copy(playfulVibesEnabled = enabled) }
    fun setSelectedAppIconId(iconId: String) = scope.launch { settingsRepository.setSelectedAppIconId(iconId) }
    fun toggleThemeLocked() = mutate { it.copy(themeLocked = !it.themeLocked) }

    fun applyCuratedVibe(vibe: CuratedThemeSpec) {
        val current = currentConfig()
        val activeHex = current.customSeedHex ?: HabitatSeedPaletteGenerator.presetSeedHex(current.presetId)
        pushUndo(activeHex, current.harmonyStyle)
        mutate {
            it.copy(
                customSeedHex = vibe.seedHex,
                harmonyStyle = vibe.harmony,
                fontPairing = vibe.fontPairing,
                cornerStyle = vibe.cornerStyle,
                density = vibe.density,
                progressStyle = vibe.progressStyle,
                cornerMeshIntensity = vibe.gradientIntensity.coerceIn(0f, 1f),
                auroraIntensity = (vibe.gradientIntensity * 0.80f).coerceIn(0f, 1f),
                presetId = vibe.presetId ?: it.presetId,
            )
        }
    }

    fun setCustomSeedHex(hex: String) {
        val current = currentConfig()
        val activeHex = current.customSeedHex ?: HabitatSeedPaletteGenerator.presetSeedHex(current.presetId)
        val normalized = HabitatSeedPaletteGenerator.parseHex(hex)?.let(HabitatSeedPaletteGenerator::formatHex) ?: return
        if (normalized == activeHex) return
        pushUndo(activeHex, current.harmonyStyle)
        mutate { it.copy(customSeedHex = normalized) }
    }

    fun setHarmonyStyle(style: HarmonyStyle) {
        val current = currentConfig()
        if (style == current.harmonyStyle) return
        pushUndo(current.customSeedHex ?: HabitatSeedPaletteGenerator.presetSeedHex(current.presetId), current.harmonyStyle)
        mutate { it.copy(harmonyStyle = style) }
    }

    fun rerollTheme() {
        val current = currentConfig()
        if (current.themeLocked) return
        val activeHex = current.customSeedHex ?: HabitatSeedPaletteGenerator.presetSeedHex(current.presetId)
        pushUndo(activeHex, current.harmonyStyle)
        mutate { it.copy(customSeedHex = HabitatSeedPaletteGenerator.rerollSeedHex(activeHex)) }
    }

    fun undoTheme() {
        val last = popUndo() ?: return
        mutate { it.copy(customSeedHex = last.first, harmonyStyle = last.second) }
    }

    fun saveVibeSnapshot(name: String) {
        val clean = name.trim().take(28).ifEmpty { "My Vibe" }
        val current = currentConfig()
        val encoded = json.encodeToString(HabitatThemeConfig.serializer(), current.copy(vibeSnapshots = emptyList()))
        val snap = ThemeVibeSnapshot(UUID.randomUUID().toString().take(8), clean, encoded)
        mutate { it.copy(vibeSnapshots = (listOf(snap) + it.vibeSnapshots).take(HabitatThemeConfig.MAX_VIBE_SNAPSHOTS)) }
        onStatus("Saved snapshot \"$clean\".", false)
    }

    fun applyVibeSnapshot(snapshot: ThemeVibeSnapshot) {
        runCatching {
            val decoded = json.decodeFromString(HabitatThemeConfig.serializer(), snapshot.configJson)
            mutate { current -> decoded.copy(vibeSnapshots = current.vibeSnapshots) }
            onStatus("Applied \"${snapshot.name}\".", false)
        }.onFailure {
            onStatus("Snapshot could not be decoded.", true)
        }
    }

    fun deleteVibeSnapshot(id: String) = mutate {
        it.copy(vibeSnapshots = it.vibeSnapshots.filterNot { s -> s.id == id })
    }

    fun exportVibeCode(): String =
        json.encodeToString(HabitatThemeConfig.serializer(), currentConfig().copy(vibeSnapshots = emptyList()))

    fun importVibeCode(rawJson: String) {
        runCatching {
            val decoded = json.decodeFromString(HabitatThemeConfig.serializer(), rawJson.trim())
            mutate { current -> decoded.copy(vibeSnapshots = current.vibeSnapshots) }
            onStatus("Vibe Code imported.", false)
        }.onFailure {
            onStatus("Invalid Vibe Code JSON.", true)
        }
    }

    fun resetAppearance() {
        mutate { current -> HabitatThemeConfig(vibeSnapshots = current.vibeSnapshots) }
        onStatus("Studio appearance reset to default.", false)
    }

    fun resetSection(sectionKey: String) {
        val d = HabitatThemeConfig()
        mutate {
            when (sectionKey) {
                "theme" -> it.copy(baseMode = d.baseMode, colorScope = d.colorScope, presetId = d.presetId, customSeedHex = d.customSeedHex, harmonyStyle = d.harmonyStyle, themeRotationMode = d.themeRotationMode)
                "backdrop" -> it.copy(cornerMeshEnabled = d.cornerMeshEnabled, cornerMeshIntensity = d.cornerMeshIntensity, auroraEnabled = d.auroraEnabled, auroraIntensity = d.auroraIntensity, auroraSpeed = d.auroraSpeed, cardOpacity = d.cardOpacity, seasonalEffectMode = d.seasonalEffectMode, seasonalIntensity = d.seasonalIntensity)
                "typography" -> it.copy(fontPairing = d.fontPairing, textScale = d.textScale, letterSpacingDelta = d.letterSpacingDelta, boldHeadings = d.boldHeadings, highContrastText = d.highContrastText, customFontPath = null, heroCardPreset = d.heroCardPreset, cornerStyle = d.cornerStyle, density = d.density)
                "navigation" -> it.copy(navBarStyle = d.navBarStyle, gearOnLeft = d.gearOnLeft, showLedgerTab = d.showLedgerTab, statusClusterMode = d.statusClusterMode, gearGesture = d.gearGesture, tabGestures = d.tabGestures, cameraDoubleTapFlipEnabled = d.cameraDoubleTapFlipEnabled, cameraDefaultDetent = d.cameraDefaultDetent, autoHideBottomNav = d.autoHideBottomNav, autoHideStatusCluster = d.autoHideStatusCluster)
                "motion" -> it.copy(motionScale = d.motionScale, simpleMode = d.simpleMode, iconMorphCurve = d.iconMorphCurve, iconMorphSkewStrength = d.iconMorphSkewStrength, boatTiltStrength = d.boatTiltStrength, progressStyle = d.progressStyle, pageTransitionStyle = d.pageTransitionStyle, hapticsEnabled = d.hapticsEnabled, hapticStrength = d.hapticStrength, hapticChannels = d.hapticChannels)
                "celebrations" -> it.copy(taskCelebrationMode = d.taskCelebrationMode, celebrationStyle = d.celebrationStyle, taskCollapseDelayMs = d.taskCollapseDelayMs)
                else -> it
            }
        }
        onStatus("Reset $sectionKey section.", false)
    }

    fun resetTypography() = resetSection("typography")

    private fun mutate(transform: (HabitatThemeConfig) -> HabitatThemeConfig) {
        scope.launch { settingsRepository.updateTheme(transform) }
    }
}
