package com.habitat.companion.v4.core.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import com.habitat.companion.v4.core.domain.model.AppSettings
import com.habitat.companion.v4.core.domain.model.HabitatThemeConfig
import com.habitat.companion.v4.core.domain.model.ModuleId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.habitatAppSettingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "app_settings")

/** Single DataStore ("app_settings") storing only tiny non-secret config flags. */
class AppSettingsDataStore(context: Context) {
    private val dataStore: DataStore<Preferences> = context.applicationContext.habitatAppSettingsDataStore

    val settingsFlow: Flow<AppSettings> = dataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map(AppSettingsPrefsCodec::decode)

    suspend fun mutate(transform: (AppSettings) -> AppSettings) {
        dataStore.edit { prefs ->
            val updated = transform(AppSettingsPrefsCodec.decode(prefs))
            AppSettingsPrefsCodec.writeAll(prefs, updated)
        }
    }

    suspend fun mutateTheme(transform: (HabitatThemeConfig) -> HabitatThemeConfig) =
        mutate { current -> current.copy(themeConfig = transform(current.themeConfig)) }

    suspend fun updateModuleEnabled(moduleId: ModuleId, enabled: Boolean) {
        dataStore.edit { prefs ->
            val current = AppSettingsPrefsCodec.parseModules(prefs[AppSettingsPrefsCodec.K_MODULES])
            prefs[AppSettingsPrefsCodec.K_MODULES] =
                (if (enabled) current + moduleId else current - moduleId).map { it.name }.toSet()
        }
    }

    suspend fun replaceAll(settings: AppSettings) {
        dataStore.edit { p -> AppSettingsPrefsCodec.writeAll(p, settings) }
    }
}
