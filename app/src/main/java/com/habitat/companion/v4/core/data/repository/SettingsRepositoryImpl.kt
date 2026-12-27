package com.habitat.companion.v4.core.data.repository

import com.habitat.companion.v4.core.data.prefs.AppSettingsDataStore
import com.habitat.companion.v4.core.domain.model.AppSettings
import com.habitat.companion.v4.core.domain.model.HabitatThemeConfig
import com.habitat.companion.v4.core.domain.model.ModuleId
import com.habitat.companion.v4.core.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow

class SettingsRepositoryImpl(
    private val dataStore: AppSettingsDataStore,
) : SettingsRepository {
    override val settings: Flow<AppSettings> = dataStore.settingsFlow
    override suspend fun updateTheme(transform: (HabitatThemeConfig) -> HabitatThemeConfig) = dataStore.mutateTheme(transform)
    override suspend fun updateSettings(transform: (AppSettings) -> AppSettings) = dataStore.mutate(transform)
    override suspend fun setModuleEnabled(moduleId: ModuleId, enabled: Boolean) = dataStore.updateModuleEnabled(moduleId, enabled)
    override suspend fun replaceAll(settings: AppSettings) = dataStore.replaceAll(settings)
}
