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
import com.habitat.companion.v4.core.domain.model.ModuleId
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
    suspend fun setEconomyMode(mode: EconomyMode)
    suspend fun setModuleEnabled(moduleId: ModuleId, enabled: Boolean)
    suspend fun setSelectedCurboxPackage(packageName: String?)
    suspend fun setEarlyRelockSnapFocusEnabled(enabled: Boolean)
    suspend fun setEarlyRelockFocusGroupId(groupId: String?)
    suspend fun setCompanionHostEnabled(enabled: Boolean)
    suspend fun setAutoDndOnHardLock(enabled: Boolean)
    suspend fun setTamperNotificationsEnabled(enabled: Boolean)
    suspend fun replaceAll(settings: AppSettings)
}
