package com.habitat.companion.v4.core.data.repository

import com.habitat.companion.v4.core.data.prefs.AppSettingsDataStore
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
import com.habitat.companion.v4.core.domain.model.HarmonyStyle
import com.habitat.companion.v4.core.domain.model.ModuleId
import com.habitat.companion.v4.core.domain.model.PageTransitionStyle
import com.habitat.companion.v4.core.domain.model.ThemeRotationMode
import com.habitat.companion.v4.core.domain.proof.ProofStrictness
import com.habitat.companion.v4.core.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow

class SettingsRepositoryImpl(
    private val dataStore: AppSettingsDataStore,
) : SettingsRepository {
    override val settings: Flow<AppSettings> = dataStore.settingsFlow

    override suspend fun setBaseMode(mode: HabitatBaseMode) = dataStore.updateBaseMode(mode)
    override suspend fun setColorScope(scope: HabitatColorScope) = dataStore.updateColorScope(scope)
    override suspend fun setPresetId(preset: HabitatPresetId) = dataStore.updatePresetId(preset)
    override suspend fun setCornerStyle(style: HabitatCornerStyle) = dataStore.updateCornerStyle(style)
    override suspend fun setDensity(density: HabitatDensity) = dataStore.updateDensity(density)
    override suspend fun setFontPairing(pairing: HabitatFontPairing) = dataStore.updateFontPairing(pairing)
    override suspend fun setMotionScale(scale: Float) = dataStore.updateMotionScale(scale)
    override suspend fun setSimpleMode(enabled: Boolean) = dataStore.updateSimpleMode(enabled)
    override suspend fun setNavBarStyle(style: HabitatNavBarStyle) = dataStore.updateNavBarStyle(style)
    override suspend fun setCelebrationStyle(style: CelebrationStyle) = dataStore.updateCelebrationStyle(style)
    override suspend fun setHapticsEnabled(enabled: Boolean) = dataStore.updateHapticsEnabled(enabled)
    override suspend fun setPageTransitionStyle(style: PageTransitionStyle) = dataStore.updatePageTransitionStyle(style)
    override suspend fun setIconAnimationsEnabled(enabled: Boolean) = dataStore.updateIconAnimationsEnabled(enabled)
    override suspend fun setPassiveStatusMorphEnabled(enabled: Boolean) = dataStore.updatePassiveStatusMorphEnabled(enabled)
    override suspend fun setCustomSeedHex(hex: String?) = dataStore.updateCustomSeedHex(hex)
    override suspend fun setHarmonyStyle(style: HarmonyStyle) = dataStore.updateHarmonyStyle(style)
    override suspend fun setThemeLocked(locked: Boolean) = dataStore.updateThemeLocked(locked)
    override suspend fun setThemeRotationMode(mode: ThemeRotationMode) = dataStore.updateThemeRotationMode(mode)
    override suspend fun setAnimatedGradientEnabled(enabled: Boolean) = dataStore.updateAnimatedGradientEnabled(enabled)
    override suspend fun setGradientIntensity(intensity: Float) = dataStore.updateGradientIntensity(intensity)
    override suspend fun setSmartChromeAutoHide(enabled: Boolean) = dataStore.updateSmartChromeAutoHide(enabled)
    override suspend fun setEconomyMode(mode: EconomyMode) = dataStore.updateEconomyMode(mode)
    override suspend fun setOnboardingComplete(complete: Boolean) = dataStore.updateOnboardingComplete(complete)
    override suspend fun setGeminiModelId(modelId: String) = dataStore.updateGeminiModelId(modelId)
    override suspend fun setProofQuickMinutes(minutes: Int) = dataStore.updateProofQuickMinutes(minutes)
    override suspend fun setProofDeepMinutes(minutes: Int) = dataStore.updateProofDeepMinutes(minutes)
    override suspend fun setProofHeavyMinutes(minutes: Int) = dataStore.updateProofHeavyMinutes(minutes)
    override suspend fun setProofFailMinutes(minutes: Int) = dataStore.updateProofFailMinutes(minutes)
    override suspend fun setProofStrictness(strictness: ProofStrictness) = dataStore.updateProofStrictness(strictness)
    override suspend fun setProofVerificationEnabled(enabled: Boolean) = dataStore.updateProofVerificationEnabled(enabled)
    override suspend fun setModuleEnabled(moduleId: ModuleId, enabled: Boolean) = dataStore.updateModuleEnabled(moduleId, enabled)
    override suspend fun setSelectedCurboxPackage(packageName: String?) = dataStore.updateSelectedCurboxPackage(packageName)
    override suspend fun setEarlyRelockSnapFocusEnabled(enabled: Boolean) = dataStore.updateEarlyRelockSnapFocusEnabled(enabled)
    override suspend fun setEarlyRelockFocusGroupId(groupId: String?) = dataStore.updateEarlyRelockFocusGroupId(groupId)
    override suspend fun setCompanionHostEnabled(enabled: Boolean) = dataStore.updateCompanionHostEnabled(enabled)
    override suspend fun setAutoDndOnHardLock(enabled: Boolean) = dataStore.updateAutoDndOnHardLock(enabled)
    override suspend fun setTamperNotificationsEnabled(enabled: Boolean) = dataStore.updateTamperNotificationsEnabled(enabled)
    override suspend fun setTasksOrgSyncEnabled(enabled: Boolean) = dataStore.updateTasksOrgSyncEnabled(enabled)
    override suspend fun setVoiceAiRefineEnabled(enabled: Boolean) = dataStore.updateVoiceAiRefineEnabled(enabled)
    override suspend fun setSubtaskMicroPayoutEnabled(enabled: Boolean) = dataStore.updateSubtaskMicroPayoutEnabled(enabled)
    override suspend fun setSubtaskMicroPayoutMinutes(minutes: Int) = dataStore.updateSubtaskMicroPayoutMinutes(minutes)
    override suspend fun setCapLabsMinutes(minutes: Int) = dataStore.updateCapLabsMinutes(minutes)
    override suspend fun setCapLecturesMinutes(minutes: Int) = dataStore.updateCapLecturesMinutes(minutes)
    override suspend fun setCapTasksMinutes(minutes: Int) = dataStore.updateCapTasksMinutes(minutes)
    override suspend fun setCapAnkiMinutes(minutes: Int) = dataStore.updateCapAnkiMinutes(minutes)
    override suspend fun replaceAll(settings: AppSettings) = dataStore.replaceAll(settings)
}
