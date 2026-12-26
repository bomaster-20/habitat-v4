package com.habitat.companion.v4.core.data.fake

import com.habitat.companion.v4.core.domain.model.AppSettings
import com.habitat.companion.v4.core.domain.model.CelebrationStyle
import com.habitat.companion.v4.core.domain.model.EconomyMode
import com.habitat.companion.v4.core.domain.model.HabitatBaseMode
import com.habitat.companion.v4.core.domain.model.HabitatColorScope
import com.habitat.companion.v4.core.domain.model.HabitatCornerStyle
import com.habitat.companion.v4.core.domain.model.HabitatDensity
import com.habitat.companion.v4.core.domain.model.HabitatFontPairing
import com.habitat.companion.v4.core.domain.model.HabitatNavBarStyle
import com.habitat.companion.v4.core.domain.model.HabitatPresetId
import com.habitat.companion.v4.core.domain.model.HabitatThemeConfig
import com.habitat.companion.v4.core.domain.model.HarmonyStyle
import com.habitat.companion.v4.core.domain.model.ModuleId
import com.habitat.companion.v4.core.domain.model.PageTransitionStyle
import com.habitat.companion.v4.core.domain.model.ThemeRotationMode
import com.habitat.companion.v4.core.domain.proof.ProofStrictness
import com.habitat.companion.v4.core.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** Strictly for Compose @Preview and unit tests — NEVER wired in AppContainer. */
class FakeSettingsRepository(
    initial: AppSettings = AppSettings(),
) : SettingsRepository {
    private val state = MutableStateFlow(initial)
    override val settings: Flow<AppSettings> = state

    override suspend fun setBaseMode(mode: HabitatBaseMode) = updateTheme { it.copy(baseMode = mode) }
    override suspend fun setColorScope(scope: HabitatColorScope) = updateTheme { it.copy(colorScope = scope) }
    override suspend fun setPresetId(preset: HabitatPresetId) = updateTheme { it.copy(presetId = preset) }
    override suspend fun setCornerStyle(style: HabitatCornerStyle) = updateTheme { it.copy(cornerStyle = style) }
    override suspend fun setDensity(density: HabitatDensity) = updateTheme { it.copy(density = density) }
    override suspend fun setFontPairing(pairing: HabitatFontPairing) = updateTheme { it.copy(fontPairing = pairing) }
    override suspend fun setMotionScale(scale: Float) = updateTheme { it.copy(motionScale = scale) }
    override suspend fun setSimpleMode(enabled: Boolean) = updateTheme { it.copy(simpleMode = enabled) }
    override suspend fun setNavBarStyle(style: HabitatNavBarStyle) = updateTheme { it.copy(navBarStyle = style) }
    override suspend fun setCelebrationStyle(style: CelebrationStyle) = updateTheme { it.copy(celebrationStyle = style) }
    override suspend fun setHapticsEnabled(enabled: Boolean) = updateTheme { it.copy(hapticsEnabled = enabled) }
    override suspend fun setPageTransitionStyle(style: PageTransitionStyle) = updateTheme { it.copy(pageTransitionStyle = style) }
    override suspend fun setIconAnimationsEnabled(enabled: Boolean) = updateTheme { it.copy(iconAnimationsEnabled = enabled) }
    override suspend fun setPassiveStatusMorphEnabled(enabled: Boolean) = updateTheme { it.copy(passiveStatusMorphEnabled = enabled) }
    override suspend fun setCustomSeedHex(hex: String?) = updateTheme { it.copy(customSeedHex = hex?.trim()?.takeIf { h -> h.isNotEmpty() }) }
    override suspend fun setHarmonyStyle(style: HarmonyStyle) = updateTheme { it.copy(harmonyStyle = style) }
    override suspend fun setThemeLocked(locked: Boolean) = updateTheme { it.copy(themeLocked = locked) }
    override suspend fun setThemeRotationMode(mode: ThemeRotationMode) = updateTheme { it.copy(themeRotationMode = mode) }
    override suspend fun setAnimatedGradientEnabled(enabled: Boolean) = updateTheme { it.copy(animatedGradientEnabled = enabled) }
    override suspend fun setGradientIntensity(intensity: Float) = updateTheme { it.copy(gradientIntensity = intensity.coerceIn(0f, 1f)) }
    override suspend fun setSmartChromeAutoHide(enabled: Boolean) = updateTheme { it.copy(smartChromeAutoHide = enabled) }
    override suspend fun setEconomyMode(mode: EconomyMode) = state.update { it.copy(economyMode = mode) }
    override suspend fun setOnboardingComplete(complete: Boolean) = state.update { it.copy(onboardingComplete = complete) }
    override suspend fun setGeminiModelId(modelId: String) = state.update { it.copy(geminiModelId = modelId) }
    override suspend fun setProofQuickMinutes(minutes: Int) = state.update { it.copy(proofQuickMinutes = minutes) }
    override suspend fun setProofDeepMinutes(minutes: Int) = state.update { it.copy(proofDeepMinutes = minutes) }
    override suspend fun setProofHeavyMinutes(minutes: Int) = state.update { it.copy(proofHeavyMinutes = minutes) }
    override suspend fun setProofFailMinutes(minutes: Int) = state.update { it.copy(proofFailMinutes = minutes) }
    override suspend fun setProofStrictness(strictness: ProofStrictness) = state.update { it.copy(proofStrictness = strictness) }
    override suspend fun setProofVerificationEnabled(enabled: Boolean) = state.update { it.copy(proofVerificationEnabled = enabled) }
    override suspend fun setModuleEnabled(moduleId: ModuleId, enabled: Boolean) = state.update { current ->
        val next = if (enabled) current.enabledModules + moduleId else current.enabledModules - moduleId
        current.copy(enabledModules = next)
    }
    override suspend fun setSelectedCurboxPackage(packageName: String?) = state.update { it.copy(selectedCurboxPackage = packageName) }
    override suspend fun setEarlyRelockSnapFocusEnabled(enabled: Boolean) = state.update { it.copy(earlyRelockSnapFocusEnabled = enabled) }
    override suspend fun setEarlyRelockFocusGroupId(groupId: String?) = state.update { it.copy(earlyRelockFocusGroupId = groupId) }
    override suspend fun setCompanionHostEnabled(enabled: Boolean) = state.update { it.copy(companionHostEnabled = enabled) }
    override suspend fun setAutoDndOnHardLock(enabled: Boolean) = state.update { it.copy(autoDndOnHardLock = enabled) }
    override suspend fun setTamperNotificationsEnabled(enabled: Boolean) = state.update { it.copy(tamperNotificationsEnabled = enabled) }
    override suspend fun setTasksOrgSyncEnabled(enabled: Boolean) = state.update { it.copy(tasksOrgSyncEnabled = enabled) }
    override suspend fun setVoiceAiRefineEnabled(enabled: Boolean) = state.update { it.copy(voiceAiRefineEnabled = enabled) }
    override suspend fun setSubtaskMicroPayoutEnabled(enabled: Boolean) = state.update { it.copy(subtaskMicroPayoutEnabled = enabled) }
    override suspend fun setSubtaskMicroPayoutMinutes(minutes: Int) = state.update { it.copy(subtaskMicroPayoutMinutes = minutes.coerceIn(0, 15)) }
    override suspend fun setCapLabsMinutes(minutes: Int) = state.update { it.copy(capLabsMinutes = minutes.coerceIn(10, 240)) }
    override suspend fun setCapLecturesMinutes(minutes: Int) = state.update { it.copy(capLecturesMinutes = minutes.coerceIn(10, 240)) }
    override suspend fun setCapTasksMinutes(minutes: Int) = state.update { it.copy(capTasksMinutes = minutes.coerceIn(10, 240)) }
    override suspend fun setCapAnkiMinutes(minutes: Int) = state.update { it.copy(capAnkiMinutes = minutes.coerceIn(10, 240)) }
    override suspend fun replaceAll(settings: AppSettings) { state.value = settings }

    private fun updateTheme(block: (HabitatThemeConfig) -> HabitatThemeConfig) {
        state.update { it.copy(themeConfig = block(it.themeConfig)) }
    }
}
