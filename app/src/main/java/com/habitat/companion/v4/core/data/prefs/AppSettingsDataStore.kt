package com.habitat.companion.v4.core.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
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
import com.habitat.companion.v4.core.domain.model.HabitatWeekday
import com.habitat.companion.v4.core.domain.model.ModuleId
import com.habitat.companion.v4.core.domain.model.ModuleRegistry
import com.habitat.companion.v4.core.domain.model.safeEnumValueOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.habitatAppSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "app_settings",
)

/** Single DataStore ("app_settings") storing only tiny non-secret config flags. */
class AppSettingsDataStore(context: Context) {
    private val dataStore: DataStore<Preferences> = context.applicationContext.habitatAppSettingsDataStore

    val settingsFlow: Flow<AppSettings> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { prefs -> prefs.toAppSettings() }

    suspend fun updateBaseMode(mode: HabitatBaseMode) = putString(KEY_BASE_MODE, mode.name)
    suspend fun updateColorScope(scope: HabitatColorScope) = putString(KEY_COLOR_SCOPE, scope.name)
    suspend fun updatePresetId(preset: HabitatPresetId) = putString(KEY_PRESET_ID, preset.name)
    suspend fun updateCornerStyle(style: HabitatCornerStyle) = putString(KEY_CORNER_STYLE, style.name)
    suspend fun updateDensity(density: HabitatDensity) = putString(KEY_DENSITY, density.name)
    suspend fun updateFontPairing(pairing: HabitatFontPairing) = putString(KEY_FONT_PAIRING, pairing.name)
    suspend fun updateNavBarStyle(style: HabitatNavBarStyle) = putString(KEY_NAV_BAR_STYLE, style.name)
    suspend fun updateCelebrationStyle(style: CelebrationStyle) =
        putString(KEY_CELEBRATION_STYLE, style.name)
    suspend fun updateEconomyMode(mode: EconomyMode) = putString(KEY_ECONOMY_MODE, mode.name)
    suspend fun updateSimpleMode(enabled: Boolean) = putBool(KEY_SIMPLE_MODE, enabled)
    suspend fun updateHapticsEnabled(enabled: Boolean) = putBool(KEY_HAPTICS_ENABLED, enabled)
    suspend fun updateEarlyRelockSnapFocusEnabled(enabled: Boolean) =
        putBool(KEY_EARLY_RELOCK_SNAP, enabled)
    suspend fun updateCompanionHostEnabled(enabled: Boolean) = putBool(KEY_COMPANION_HOST, enabled)
    suspend fun updateAutoDndOnHardLock(enabled: Boolean) = putBool(KEY_AUTO_DND_HARD_LOCK, enabled)
    suspend fun updateTamperNotificationsEnabled(enabled: Boolean) =
        putBool(KEY_TAMPER_NOTIFICATIONS, enabled)

    suspend fun updateMotionScale(scale: Float) {
        val safe = HabitatThemeConfig.SUPPORTED_MOTION_SCALES
            .minByOrNull { kotlin.math.abs(it - scale) } ?: 1.0f
        dataStore.edit { it[KEY_MOTION_SCALE] = safe }
    }

    suspend fun updateSelectedCurboxPackage(pkg: String?) {
        dataStore.edit { prefs ->
            val clean = pkg?.trim()?.takeIf { it.isNotEmpty() }
            if (clean == null) prefs.remove(KEY_SELECTED_CURBOX_PACKAGE)
            else prefs[KEY_SELECTED_CURBOX_PACKAGE] = clean
        }
    }

    suspend fun updateEarlyRelockFocusGroupId(groupId: String?) {
        dataStore.edit { prefs ->
            val clean = groupId?.trim()?.takeIf { it.isNotEmpty() }
            if (clean == null) prefs.remove(KEY_EARLY_RELOCK_GROUP_ID)
            else prefs[KEY_EARLY_RELOCK_GROUP_ID] = clean
        }
    }

    suspend fun updateModuleEnabled(moduleId: ModuleId, enabled: Boolean) {
        dataStore.edit { prefs ->
            val current = parseModules(prefs[KEY_ENABLED_MODULES])
            val updated = if (enabled) current + moduleId else current - moduleId
            prefs[KEY_ENABLED_MODULES] = updated.map { it.name }.toSet()
        }
    }

    suspend fun replaceAll(settings: AppSettings) {
        val t = settings.themeConfig
        dataStore.edit { prefs ->
            prefs[KEY_BASE_MODE] = t.baseMode.name
            prefs[KEY_COLOR_SCOPE] = t.colorScope.name
            prefs[KEY_PRESET_ID] = t.presetId.name
            prefs[KEY_CORNER_STYLE] = t.cornerStyle.name
            prefs[KEY_DENSITY] = t.density.name
            prefs[KEY_FONT_PAIRING] = t.fontPairing.name
            prefs[KEY_MOTION_SCALE] = t.motionScale
            prefs[KEY_SIMPLE_MODE] = t.simpleMode
            prefs[KEY_NAV_BAR_STYLE] = t.navBarStyle.name
            prefs[KEY_CELEBRATION_STYLE] = t.celebrationStyle.name
            prefs[KEY_HAPTICS_ENABLED] = t.hapticsEnabled
            prefs[KEY_ECONOMY_MODE] = settings.economyMode.name
            prefs[KEY_WEEKEND_DAYS] = settings.weekendDays.map { it.name }.toSet()
            prefs[KEY_ONBOARDING_COMPLETE] = settings.onboardingComplete
            prefs[KEY_GEMINI_MODEL_ID] = settings.geminiModelId.ifBlank { AppSettings.DEFAULT_GEMINI_MODEL }
            prefs[KEY_CURBOX_CONDITION_ID] = settings.curboxUnlockConditionId
                .ifBlank { AppSettings.DEFAULT_UNLOCK_CONDITION_ID }
            prefs[KEY_EARLY_RELOCK_SNAP] = settings.earlyRelockSnapFocusEnabled
            prefs[KEY_COMPANION_HOST] = settings.companionHostEnabled
            prefs[KEY_AUTO_DND_HARD_LOCK] = settings.autoDndOnHardLock
            prefs[KEY_TAMPER_NOTIFICATIONS] = settings.tamperNotificationsEnabled
            setOrRemove(prefs, KEY_SELECTED_CURBOX_PACKAGE, settings.selectedCurboxPackage)
            setOrRemove(prefs, KEY_EARLY_RELOCK_GROUP_ID, settings.earlyRelockFocusGroupId)
            prefs[KEY_ENABLED_MODULES] = settings.enabledModules.map { it.name }.toSet()
        }
    }

    private suspend fun putString(key: Preferences.Key<String>, value: String) {
        dataStore.edit { it[key] = value }
    }

    private suspend fun putBool(key: Preferences.Key<Boolean>, value: Boolean) {
        dataStore.edit { it[key] = value }
    }

    companion object {
        private val KEY_BASE_MODE = stringPreferencesKey("theme_base_mode")
        private val KEY_COLOR_SCOPE = stringPreferencesKey("theme_color_scope")
        private val KEY_PRESET_ID = stringPreferencesKey("theme_preset_id")
        private val KEY_CORNER_STYLE = stringPreferencesKey("theme_corner_style")
        private val KEY_DENSITY = stringPreferencesKey("theme_density")
        private val KEY_FONT_PAIRING = stringPreferencesKey("theme_font_pairing")
        private val KEY_MOTION_SCALE = floatPreferencesKey("theme_motion_scale")
        private val KEY_SIMPLE_MODE = booleanPreferencesKey("theme_simple_mode")
        private val KEY_NAV_BAR_STYLE = stringPreferencesKey("theme_nav_bar_style")
        private val KEY_CELEBRATION_STYLE = stringPreferencesKey("theme_celebration_style")
        private val KEY_HAPTICS_ENABLED = booleanPreferencesKey("theme_haptics_enabled")
        private val KEY_ECONOMY_MODE = stringPreferencesKey("economy_mode")
        private val KEY_WEEKEND_DAYS = stringSetPreferencesKey("weekend_days")
        private val KEY_ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")
        private val KEY_GEMINI_MODEL_ID = stringPreferencesKey("gemini_model_id")
        private val KEY_SELECTED_CURBOX_PACKAGE = stringPreferencesKey("selected_curbox_package")
        private val KEY_CURBOX_CONDITION_ID = stringPreferencesKey("curbox_unlock_condition_id")
        private val KEY_EARLY_RELOCK_SNAP = booleanPreferencesKey("early_relock_snap_focus")
        private val KEY_EARLY_RELOCK_GROUP_ID = stringPreferencesKey("early_relock_focus_group_id")
        private val KEY_COMPANION_HOST = booleanPreferencesKey("companion_host_enabled")
        private val KEY_AUTO_DND_HARD_LOCK = booleanPreferencesKey("auto_dnd_on_hard_lock")
        private val KEY_TAMPER_NOTIFICATIONS = booleanPreferencesKey("tamper_notifications_enabled")
        private val KEY_ENABLED_MODULES = stringSetPreferencesKey("enabled_modules")

        fun parseModules(raw: Set<String>?): Set<ModuleId> {
            if (raw == null) return ModuleRegistry.defaultEnabledIds()
            return raw.mapNotNull { name -> ModuleId.entries.firstOrNull { it.name == name } }.toSet()
        }

        private fun setOrRemove(
            prefs: androidx.datastore.preferences.core.MutablePreferences,
            key: Preferences.Key<String>,
            value: String?,
        ) {
            val clean = value?.trim()?.takeIf { it.isNotEmpty() }
            if (clean == null) prefs.remove(key) else prefs[key] = clean
        }

        private fun Preferences.toAppSettings(): AppSettings {
            val rawMotion = this[KEY_MOTION_SCALE] ?: 1.0f
            val safeMotion = HabitatThemeConfig.SUPPORTED_MOTION_SCALES
                .minByOrNull { kotlin.math.abs(it - rawMotion) } ?: 1.0f
            val weekend = this[KEY_WEEKEND_DAYS]
                ?.mapNotNull { name -> HabitatWeekday.entries.firstOrNull { it.name == name } }
                ?.toSet()
                ?.ifEmpty { AppSettings.DEFAULT_WEEKEND_DAYS }
                ?: AppSettings.DEFAULT_WEEKEND_DAYS
            return AppSettings(
                themeConfig = HabitatThemeConfig(
                    baseMode = safeEnumValueOf(this[KEY_BASE_MODE], HabitatBaseMode.SYSTEM),
                    colorScope = safeEnumValueOf(this[KEY_COLOR_SCOPE], HabitatColorScope.UNIFIED),
                    presetId = safeEnumValueOf(this[KEY_PRESET_ID], HabitatPresetId.SLATE_TEAL),
                    cornerStyle = safeEnumValueOf(this[KEY_CORNER_STYLE], HabitatCornerStyle.BALANCED),
                    density = safeEnumValueOf(this[KEY_DENSITY], HabitatDensity.COZY),
                    fontPairing = safeEnumValueOf(this[KEY_FONT_PAIRING], HabitatFontPairing.STANDARD),
                    motionScale = safeMotion,
                    simpleMode = this[KEY_SIMPLE_MODE] ?: false,
                    navBarStyle = safeEnumValueOf(this[KEY_NAV_BAR_STYLE], HabitatNavBarStyle.FLOATING_PILL),
                    celebrationStyle = safeEnumValueOf(
                        this[KEY_CELEBRATION_STYLE],
                        CelebrationStyle.EXPRESSIVE_MASCOT,
                    ),
                    hapticsEnabled = this[KEY_HAPTICS_ENABLED] ?: true,
                ),
                economyMode = safeEnumValueOf(this[KEY_ECONOMY_MODE], EconomyMode.NORMAL),
                weekendDays = weekend,
                onboardingComplete = this[KEY_ONBOARDING_COMPLETE] ?: false,
                geminiModelId = this[KEY_GEMINI_MODEL_ID]?.ifBlank { AppSettings.DEFAULT_GEMINI_MODEL }
                    ?: AppSettings.DEFAULT_GEMINI_MODEL,
                selectedCurboxPackage = this[KEY_SELECTED_CURBOX_PACKAGE]?.takeIf { it.isNotBlank() },
                curboxUnlockConditionId = this[KEY_CURBOX_CONDITION_ID]
                    ?.ifBlank { AppSettings.DEFAULT_UNLOCK_CONDITION_ID }
                    ?: AppSettings.DEFAULT_UNLOCK_CONDITION_ID,
                earlyRelockSnapFocusEnabled = this[KEY_EARLY_RELOCK_SNAP] ?: false,
                earlyRelockFocusGroupId = this[KEY_EARLY_RELOCK_GROUP_ID]?.takeIf { it.isNotBlank() },
                companionHostEnabled = this[KEY_COMPANION_HOST] ?: false,
                autoDndOnHardLock = this[KEY_AUTO_DND_HARD_LOCK] ?: false,
                tamperNotificationsEnabled = this[KEY_TAMPER_NOTIFICATIONS] ?: false,
                enabledModules = parseModules(this[KEY_ENABLED_MODULES]),
            )
        }
    }
}
