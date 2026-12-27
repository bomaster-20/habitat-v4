package com.habitat.companion.v4.core.data.fake

import com.habitat.companion.v4.core.domain.model.AppSettings
import com.habitat.companion.v4.core.domain.model.HabitatThemeConfig
import com.habitat.companion.v4.core.domain.model.ModuleId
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

    override suspend fun updateTheme(transform: (HabitatThemeConfig) -> HabitatThemeConfig) =
        state.update { it.copy(themeConfig = transform(it.themeConfig)) }

    override suspend fun updateSettings(transform: (AppSettings) -> AppSettings) =
        state.update(transform)

    override suspend fun setModuleEnabled(moduleId: ModuleId, enabled: Boolean) = state.update { current ->
        val next = if (enabled) current.enabledModules + moduleId else current.enabledModules - moduleId
        current.copy(enabledModules = next)
    }

    override suspend fun replaceAll(settings: AppSettings) {
        state.value = settings
    }
}
