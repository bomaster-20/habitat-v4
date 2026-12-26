package com.habitat.companion.v4.core.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.habitat.companion.v4.core.domain.ai.GeminiModelPresets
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
import com.habitat.companion.v4.core.domain.model.PageTransitionStyle
import com.habitat.companion.v4.core.domain.model.safeEnumValueOf
import com.habitat.companion.v4.core.domain.proof.ProofPayoutConfig
import com.habitat.companion.v4.core.domain.proof.ProofStrictness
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
    suspend fun updateCelebrationStyle(style: CelebrationStyle) = putString(KEY_CELEBRATION_STYLE, style.name)
    suspend fun updateEconomyMode(mode: EconomyMode) = putString(KEY_ECONOMY_MODE, mode.name)
    suspend fun updateGeminiModelId(modelId: String) =
        putString(KEY_GEMINI_MODEL_ID, GeminiModelPresets.sanitizeModelId(modelId))
    suspend fun updateProofQuickMinutes(minutes: Int) = putInt(KEY_PROOF_QUICK_MIN, minutes.coerceIn(0, 180))
    suspend fun updateProofDeepMinutes(minutes: Int) = putInt(KEY_PROOF_DEEP_MIN, minutes.coerceIn(0, 240))
    suspend fun updateProofHeavyMinutes(minutes: Int) = putInt(KEY_PROOF_HEAVY_MIN, minutes.coerceIn(0, 360))
    suspend fun updateProofFailMinutes(minutes: Int) = putInt(KEY_PROOF_FAIL_MIN, minutes.coerceIn(0, 60))
    suspend fun updateProofStrictness(strictness: ProofStrictness) = putString(KEY_PROOF_STRICTNESS, strictness.name)
    suspend fun updateProofVerificationEnabled(enabled: Boolean) = putBool(KEY_PROOF_VERIFY_ENABLED, enabled)
    suspend fun updateSimpleMode(enabled: Boolean) = putBool(KEY_SIMPLE_MODE, enabled)
    suspend fun updateHapticsEnabled(enabled: Boolean) = putBool(KEY_HAPTICS_ENABLED, enabled)
    suspend fun updatePageTransitionStyle(style: PageTransitionStyle) = putString(KEY_PAGE_TRANSITION_STYLE, style.name)
    suspend fun updateIconAnimationsEnabled(enabled: Boolean) = putBool(KEY_ICON_ANIMATIONS_ENABLED, enabled)
    suspend fun updatePassiveStatusMorphEnabled(enabled: Boolean) = putBool(KEY_PASSIVE_STATUS_MORPH, enabled)
    suspend fun updateEarlyRelockSnapFocusEnabled(enabled: Boolean) = putBool(KEY_EARLY_RELOCK_SNAP, enabled)
    suspend fun updateCompanionHostEnabled(enabled: Boolean) = putBool(KEY_COMPANION_HOST, enabled)
    suspend fun updateAutoDndOnHardLock(enabled: Boolean) = putBool(KEY_AUTO_DND_HARD_LOCK, enabled)
    suspend fun updateTamperNotificationsEnabled(enabled: Boolean) = putBool(KEY_TAMPER_NOTIFICATIONS, enabled)
    suspend fun updateTasksOrgSyncEnabled(enabled: Boolean) = putBool(KEY_TASKS_ORG_SYNC, enabled)
    suspend fun updateVoiceAiRefineEnabled(enabled: Boolean) = putBool(KEY_VOICE_AI_REFINE, enabled)
    suspend fun updateSubtaskMicroPayoutEnabled(enabled: Boolean) = putBool(KEY_SUBTASK_PAYOUT_ENABLED, enabled)
    suspend fun updateSubtaskMicroPayoutMinutes(minutes: Int) = putInt(KEY_SUBTASK_PAYOUT_MIN, minutes.coerceIn(0, 15))

    suspend fun updateMotionScale(scale: Float) {
        val safe = HabitatThemeConfig.SUPPORTED_MOTION_SCALES
            .minByOrNull { kotlin.math.abs(it - scale) } ?: 1.0f
        dataStore.edit { it[KEY_MOTION_SCALE] = safe }
    }

    suspend fun updateSelectedCurboxPackage(pkg: String?) {
        dataStore.edit { setOrRemove(it, KEY_SELECTED_CURBOX_PACKAGE, pkg) }
    }

    suspend fun updateEarlyRelockFocusGroupId(groupId: String?) {
        dataStore.edit { setOrRemove(it, KEY_EARLY_RELOCK_GROUP_ID, groupId) }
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
            prefs[KEY_PAGE_TRANSITION_STYLE] = t.pageTransitionStyle.name
            prefs[KEY_ICON_ANIMATIONS_ENABLED] = t.iconAnimationsEnabled
            prefs[KEY_PASSIVE_STATUS_MORPH] = t.passiveStatusMorphEnabled
            prefs[KEY_ECONOMY_MODE] = settings.economyMode.name
            prefs[KEY_WEEKEND_DAYS] = settings.weekendDays.map { it.name }.toSet()
            prefs[KEY_ONBOARDING_COMPLETE] = settings.onboardingComplete
            prefs[KEY_GEMINI_MODEL_ID] = GeminiModelPresets.sanitizeModelId(settings.geminiModelId)
            prefs[KEY_PROOF_QUICK_MIN] = settings.proofQuickMinutes.coerceIn(0, 180)
            prefs[KEY_PROOF_DEEP_MIN] = settings.proofDeepMinutes.coerceIn(0, 240)
            prefs[KEY_PROOF_HEAVY_MIN] = settings.proofHeavyMinutes.coerceIn(0, 360)
            prefs[KEY_PROOF_FAIL_MIN] = settings.proofFailMinutes.coerceIn(0, 60)
            prefs[KEY_PROOF_STRICTNESS] = settings.proofStrictness.name
            prefs[KEY_PROOF_VERIFY_ENABLED] = settings.proofVerificationEnabled
            prefs[KEY_CURBOX_CONDITION_ID] = settings.curboxUnlockConditionId.ifBlank { AppSettings.DEFAULT_UNLOCK_CONDITION_ID }
            prefs[KEY_EARLY_RELOCK_SNAP] = settings.earlyRelockSnapFocusEnabled
            prefs[KEY_COMPANION_HOST] = settings.companionHostEnabled
            prefs[KEY_AUTO_DND_HARD_LOCK] = settings.autoDndOnHardLock
            prefs[KEY_TAMPER_NOTIFICATIONS] = settings.tamperNotificationsEnabled
            prefs[KEY_TASKS_ORG_SYNC] = settings.tasksOrgSyncEnabled
            prefs[KEY_VOICE_AI_REFINE] = settings.voiceAiRefineEnabled
            prefs[KEY_SUBTASK_PAYOUT_ENABLED] = settings.subtaskMicroPayoutEnabled
            prefs[KEY_SUBTASK_PAYOUT_MIN] = settings.subtaskMicroPayoutMinutes.coerceIn(0, 15)
            setOrRemove(prefs, KEY_SELECTED_CURBOX_PACKAGE, settings.selectedCurboxPackage)
            setOrRemove(prefs, KEY_EARLY_RELOCK_GROUP_ID, settings.earlyRelockFocusGroupId)
            prefs[KEY_ENABLED_MODULES] = settings.enabledModules.map { it.name }.toSet()
        }
    }

    private suspend fun putString(key: Preferences.Key<String>, value: String) { dataStore.edit { it[key] = value } }
    private suspend fun putBool(key: Preferences.Key<Boolean>, value: Boolean) { dataStore.edit { it[key] = value } }
    private suspend fun putInt(key: Preferences.Key<Int>, value: Int) { dataStore.edit { it[key] = value } }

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
        private val KEY_PAGE_TRANSITION_STYLE = stringPreferencesKey("theme_page_transition_style")
        private val KEY_ICON_ANIMATIONS_ENABLED = booleanPreferencesKey("theme_icon_animations_enabled")
        private val KEY_PASSIVE_STATUS_MORPH = booleanPreferencesKey("theme_passive_status_morph_enabled")
        private val KEY_ECONOMY_MODE = stringPreferencesKey("economy_mode")
        private val KEY_WEEKEND_DAYS = stringSetPreferencesKey("weekend_days")
        private val KEY_ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")
        private val KEY_GEMINI_MODEL_ID = stringPreferencesKey("gemini_model_id")
        private val KEY_PROOF_QUICK_MIN = intPreferencesKey("proof_quick_minutes")
        private val KEY_PROOF_DEEP_MIN = intPreferencesKey("proof_deep_minutes")
        private val KEY_PROOF_HEAVY_MIN = intPreferencesKey("proof_heavy_minutes")
        private val KEY_PROOF_FAIL_MIN = intPreferencesKey("proof_fail_minutes")
        private val KEY_PROOF_STRICTNESS = stringPreferencesKey("proof_strictness")
        private val KEY_PROOF_VERIFY_ENABLED = booleanPreferencesKey("proof_verification_enabled")
        private val KEY_SELECTED_CURBOX_PACKAGE = stringPreferencesKey("selected_curbox_package")
        private val KEY_CURBOX_CONDITION_ID = stringPreferencesKey("curbox_unlock_condition_id")
        private val KEY_EARLY_RELOCK_SNAP = booleanPreferencesKey("early_relock_snap_focus")
        private val KEY_EARLY_RELOCK_GROUP_ID = stringPreferencesKey("early_relock_focus_group_id")
        private val KEY_COMPANION_HOST = booleanPreferencesKey("companion_host_enabled")
        private val KEY_AUTO_DND_HARD_LOCK = booleanPreferencesKey("auto_dnd_on_hard_lock")
        private val KEY_TAMPER_NOTIFICATIONS = booleanPreferencesKey("tamper_notifications_enabled")
        private val KEY_TASKS_ORG_SYNC = booleanPreferencesKey("tasks_org_sync_enabled")
        private val KEY_VOICE_AI_REFINE = booleanPreferencesKey("voice_ai_refine_enabled")
        private val KEY_SUBTASK_PAYOUT_ENABLED = booleanPreferencesKey("subtask_micro_payout_enabled")
        private val KEY_SUBTASK_PAYOUT_MIN = intPreferencesKey("subtask_micro_payout_minutes")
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
                    celebrationStyle = safeEnumValueOf(this[KEY_CELEBRATION_STYLE], CelebrationStyle.EXPRESSIVE_MASCOT),
                    hapticsEnabled = this[KEY_HAPTICS_ENABLED] ?: true,
                    pageTransitionStyle = PageTransitionStyle.fromStored(this[KEY_PAGE_TRANSITION_STYLE]),
                    iconAnimationsEnabled = this[KEY_ICON_ANIMATIONS_ENABLED] ?: true,
                    passiveStatusMorphEnabled = this[KEY_PASSIVE_STATUS_MORPH] ?: true,
                ),
                economyMode = safeEnumValueOf(this[KEY_ECONOMY_MODE], EconomyMode.NORMAL),
                weekendDays = weekend,
                onboardingComplete = this[KEY_ONBOARDING_COMPLETE] ?: false,
                geminiModelId = GeminiModelPresets.sanitizeModelId(this[KEY_GEMINI_MODEL_ID] ?: AppSettings.DEFAULT_GEMINI_MODEL),
                proofQuickMinutes = (this[KEY_PROOF_QUICK_MIN] ?: ProofPayoutConfig.DEFAULT_QUICK_MINUTES).coerceIn(0, 180),
                proofDeepMinutes = (this[KEY_PROOF_DEEP_MIN] ?: ProofPayoutConfig.DEFAULT_DEEP_MINUTES).coerceIn(0, 240),
                proofHeavyMinutes = (this[KEY_PROOF_HEAVY_MIN] ?: ProofPayoutConfig.DEFAULT_HEAVY_MINUTES).coerceIn(0, 360),
                proofFailMinutes = (this[KEY_PROOF_FAIL_MIN] ?: ProofPayoutConfig.DEFAULT_FAIL_MINUTES).coerceIn(0, 60),
                proofStrictness = safeEnumValueOf(this[KEY_PROOF_STRICTNESS], ProofStrictness.STRICT),
                proofVerificationEnabled = this[KEY_PROOF_VERIFY_ENABLED] ?: true,
                selectedCurboxPackage = this[KEY_SELECTED_CURBOX_PACKAGE]?.takeIf { it.isNotBlank() },
                curboxUnlockConditionId = this[KEY_CURBOX_CONDITION_ID]?.ifBlank { AppSettings.DEFAULT_UNLOCK_CONDITION_ID }
                    ?: AppSettings.DEFAULT_UNLOCK_CONDITION_ID,
                earlyRelockSnapFocusEnabled = this[KEY_EARLY_RELOCK_SNAP] ?: false,
                earlyRelockFocusGroupId = this[KEY_EARLY_RELOCK_GROUP_ID]?.takeIf { it.isNotBlank() },
                companionHostEnabled = this[KEY_COMPANION_HOST] ?: false,
                autoDndOnHardLock = this[KEY_AUTO_DND_HARD_LOCK] ?: false,
                tamperNotificationsEnabled = this[KEY_TAMPER_NOTIFICATIONS] ?: false,
                tasksOrgSyncEnabled = this[KEY_TASKS_ORG_SYNC] ?: false,
                voiceAiRefineEnabled = this[KEY_VOICE_AI_REFINE] ?: true,
                subtaskMicroPayoutEnabled = this[KEY_SUBTASK_PAYOUT_ENABLED] ?: false,
                subtaskMicroPayoutMinutes = (this[KEY_SUBTASK_PAYOUT_MIN] ?: AppSettings.DEFAULT_SUBTASK_MICRO_PAYOUT_MINUTES).coerceIn(0, 15),
                enabledModules = parseModules(this[KEY_ENABLED_MODULES]),
            )
        }
    }
}
