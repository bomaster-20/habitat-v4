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
import com.habitat.companion.v4.core.domain.model.ModuleId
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
    override suspend fun setCelebrationStyle(style: CelebrationStyle) =
        dataStore.updateCelebrationStyle(style)
    override suspend fun setHapticsEnabled(enabled: Boolean) = dataStore.updateHapticsEnabled(enabled)
    override suspend fun setEconomyMode(mode: EconomyMode) = dataStore.updateEconomyMode(mode)
    override suspend fun setModuleEnabled(moduleId: ModuleId, enabled: Boolean) =
        dataStore.updateModuleEnabled(moduleId, enabled)
    override suspend fun setSelectedCurboxPackage(packageName: String?) =
        dataStore.updateSelectedCurboxPackage(packageName)
    override suspend fun setEarlyRelockSnapFocusEnabled(enabled: Boolean) =
        dataStore.updateEarlyRelockSnapFocusEnabled(enabled)
    override suspend fun setEarlyRelockFocusGroupId(groupId: String?) =
        dataStore.updateEarlyRelockFocusGroupId(groupId)
    override suspend fun setCompanionHostEnabled(enabled: Boolean) =
        dataStore.updateCompanionHostEnabled(enabled)
    override suspend fun setAutoDndOnHardLock(enabled: Boolean) =
        dataStore.updateAutoDndOnHardLock(enabled)
    override suspend fun setTamperNotificationsEnabled(enabled: Boolean) =
        dataStore.updateTamperNotificationsEnabled(enabled)
    override suspend fun replaceAll(settings: AppSettings) = dataStore.replaceAll(settings)
}
