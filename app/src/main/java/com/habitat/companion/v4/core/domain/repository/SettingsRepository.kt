package com.habitat.companion.v4.core.domain.repository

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
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val settings: Flow<AppSettings>

    suspend fun setBaseMode(mode: HabitatBaseMode)
    suspend fun setColorScope(scope: HabitatColorScope)
    suspend fun setPresetId(preset: HabitatPresetId)
    suspend fun setCornerStyle(style: HabitatCornerStyle)
    suspend fun setDensity(density: HabitatDensity)
    suspend fun setFontPairing(pairing: HabitatFontPairing)
    suspend fun setMotionScale(scale: Float)
    suspend fun setSimpleMode(enabled: Boolean)
    suspend fun setNavBarStyle(style: HabitatNavBarStyle)
    suspend fun setCelebrationStyle(style: CelebrationStyle)
    suspend fun setHapticsEnabled(enabled: Boolean)
    suspend fun setPageTransitionStyle(style: PageTransitionStyle)
    suspend fun setIconAnimationsEnabled(enabled: Boolean)
    suspend fun setPassiveStatusMorphEnabled(enabled: Boolean)
    suspend fun setCustomSeedHex(hex: String?)
    suspend fun setHarmonyStyle(style: HarmonyStyle)
    suspend fun setThemeLocked(locked: Boolean)
    suspend fun setThemeRotationMode(mode: ThemeRotationMode)
    suspend fun setAnimatedGradientEnabled(enabled: Boolean)
    suspend fun setGradientIntensity(intensity: Float)
    suspend fun setSmartChromeAutoHide(enabled: Boolean)
    suspend fun setEconomyMode(mode: EconomyMode)
    suspend fun setOnboardingComplete(complete: Boolean)
    suspend fun setGeminiModelId(modelId: String)
    suspend fun setProofQuickMinutes(minutes: Int)
    suspend fun setProofDeepMinutes(minutes: Int)
    suspend fun setProofHeavyMinutes(minutes: Int)
    suspend fun setProofFailMinutes(minutes: Int)
    suspend fun setProofStrictness(strictness: ProofStrictness)
    suspend fun setProofVerificationEnabled(enabled: Boolean)
    suspend fun setModuleEnabled(moduleId: ModuleId, enabled: Boolean)
    suspend fun setSelectedCurboxPackage(packageName: String?)
    suspend fun setEarlyRelockSnapFocusEnabled(enabled: Boolean)
    suspend fun setEarlyRelockFocusGroupId(groupId: String?)
    suspend fun setCompanionHostEnabled(enabled: Boolean)
    suspend fun setAutoDndOnHardLock(enabled: Boolean)
    suspend fun setTamperNotificationsEnabled(enabled: Boolean)
    suspend fun setTasksOrgSyncEnabled(enabled: Boolean)
    suspend fun setVoiceAiRefineEnabled(enabled: Boolean)
    suspend fun setSubtaskMicroPayoutEnabled(enabled: Boolean)
    suspend fun setSubtaskMicroPayoutMinutes(minutes: Int)
    suspend fun setCapLabsMinutes(minutes: Int)
    suspend fun setCapLecturesMinutes(minutes: Int)
    suspend fun setCapTasksMinutes(minutes: Int)
    suspend fun setCapAnkiMinutes(minutes: Int)
    suspend fun replaceAll(settings: AppSettings)
}
