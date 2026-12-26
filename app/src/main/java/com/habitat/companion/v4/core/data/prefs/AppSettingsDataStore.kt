package com.habitat.companion.v4.core.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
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
import com.habitat.companion.v4.core.domain.model.HarmonyStyle
import com.habitat.companion.v4.core.domain.model.ModuleId
import com.habitat.companion.v4.core.domain.model.ModuleRegistry
import com.habitat.companion.v4.core.domain.model.PageTransitionStyle
import com.habitat.companion.v4.core.domain.model.ThemeRotationMode
import com.habitat.companion.v4.core.domain.model.safeEnumValueOf
import com.habitat.companion.v4.core.domain.proof.ProofPayoutConfig
import com.habitat.companion.v4.core.domain.proof.ProofStrictness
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
        .map { prefs -> prefs.toAppSettings() }

    suspend fun updateBaseMode(mode: HabitatBaseMode) = put(K_BASE_MODE, mode.name)
    suspend fun updateColorScope(scope: HabitatColorScope) = put(K_COLOR_SCOPE, scope.name)
    suspend fun updatePresetId(preset: HabitatPresetId) = put(K_PRESET_ID, preset.name)
    suspend fun updateCornerStyle(style: HabitatCornerStyle) = put(K_CORNER_STYLE, style.name)
    suspend fun updateDensity(density: HabitatDensity) = put(K_DENSITY, density.name)
    suspend fun updateFontPairing(pairing: HabitatFontPairing) = put(K_FONT_PAIRING, pairing.name)
    suspend fun updateNavBarStyle(style: HabitatNavBarStyle) = put(K_NAV_BAR_STYLE, style.name)
    suspend fun updateCelebrationStyle(style: CelebrationStyle) = put(K_CELEBRATION_STYLE, style.name)
    suspend fun updateEconomyMode(mode: EconomyMode) = put(K_ECONOMY_MODE, mode.name)
    suspend fun updateOnboardingComplete(complete: Boolean) = put(K_ONBOARDING, complete)
    suspend fun updateGeminiModelId(id: String) = put(K_GEMINI_MODEL, GeminiModelPresets.sanitizeModelId(id))
    suspend fun updateProofQuickMinutes(m: Int) = put(K_PROOF_QUICK, m.coerceIn(0, 180))
    suspend fun updateProofDeepMinutes(m: Int) = put(K_PROOF_DEEP, m.coerceIn(0, 240))
    suspend fun updateProofHeavyMinutes(m: Int) = put(K_PROOF_HEAVY, m.coerceIn(0, 360))
    suspend fun updateProofFailMinutes(m: Int) = put(K_PROOF_FAIL, m.coerceIn(0, 60))
    suspend fun updateProofStrictness(s: ProofStrictness) = put(K_PROOF_STRICT, s.name)
    suspend fun updateProofVerificationEnabled(e: Boolean) = put(K_PROOF_VERIFY, e)
    suspend fun updateSimpleMode(e: Boolean) = put(K_SIMPLE_MODE, e)
    suspend fun updateHapticsEnabled(e: Boolean) = put(K_HAPTICS, e)
    suspend fun updatePageTransitionStyle(s: PageTransitionStyle) = put(K_PAGE_TRANSITION, s.name)
    suspend fun updateIconAnimationsEnabled(e: Boolean) = put(K_ICON_ANIM, e)
    suspend fun updatePassiveStatusMorphEnabled(e: Boolean) = put(K_PASSIVE_MORPH, e)
    suspend fun updateHarmonyStyle(s: HarmonyStyle) = put(K_HARMONY, s.name)
    suspend fun updateThemeLocked(locked: Boolean) = put(K_THEME_LOCKED, locked)
    suspend fun updateThemeRotationMode(m: ThemeRotationMode) = put(K_THEME_ROTATION, m.name)
    suspend fun updateAnimatedGradientEnabled(e: Boolean) = put(K_ANIM_GRADIENT, e)
    suspend fun updateGradientIntensity(v: Float) = put(K_GRADIENT_INTENSITY, v.coerceIn(0f, 1f))
    suspend fun updateSmartChromeAutoHide(e: Boolean) = put(K_SMART_CHROME, e)
    suspend fun updateEarlyRelockSnapFocusEnabled(e: Boolean) = put(K_EARLY_RELOCK_SNAP, e)
    suspend fun updateCompanionHostEnabled(e: Boolean) = put(K_COMPANION_HOST, e)
    suspend fun updateAutoDndOnHardLock(e: Boolean) = put(K_AUTO_DND, e)
    suspend fun updateTamperNotificationsEnabled(e: Boolean) = put(K_TAMPER_NOTIF, e)
    suspend fun updateTasksOrgSyncEnabled(e: Boolean) = put(K_TASKS_SYNC, e)
    suspend fun updateVoiceAiRefineEnabled(e: Boolean) = put(K_VOICE_AI, e)
    suspend fun updateSubtaskMicroPayoutEnabled(e: Boolean) = put(K_SUBTASK_PAY_ON, e)
    suspend fun updateSubtaskMicroPayoutMinutes(m: Int) = put(K_SUBTASK_PAY_MIN, m.coerceIn(0, 15))
    suspend fun updateCapLabsMinutes(m: Int) = put(K_CAP_LABS, m.coerceIn(10, 240))
    suspend fun updateCapLecturesMinutes(m: Int) = put(K_CAP_LECTURES, m.coerceIn(10, 240))
    suspend fun updateCapTasksMinutes(m: Int) = put(K_CAP_TASKS, m.coerceIn(10, 240))
    suspend fun updateCapAnkiMinutes(m: Int) = put(K_CAP_ANKI, m.coerceIn(10, 240))
    suspend fun updateCustomSeedHex(hex: String?) { dataStore.edit { setOrRemove(it, K_SEED_HEX, hex) } }
    suspend fun updateSelectedCurboxPackage(pkg: String?) { dataStore.edit { setOrRemove(it, K_CURBOX_PKG, pkg) } }
    suspend fun updateEarlyRelockFocusGroupId(id: String?) { dataStore.edit { setOrRemove(it, K_EARLY_GROUP, id) } }

    suspend fun updateMotionScale(scale: Float) {
        val safe = HabitatThemeConfig.SUPPORTED_MOTION_SCALES.minByOrNull { kotlin.math.abs(it - scale) } ?: 1.0f
        dataStore.edit { it[K_MOTION_SCALE] = safe }
    }

    suspend fun updateModuleEnabled(moduleId: ModuleId, enabled: Boolean) {
        dataStore.edit { prefs ->
            val current = parseModules(prefs[K_MODULES])
            prefs[K_MODULES] = (if (enabled) current + moduleId else current - moduleId).map { it.name }.toSet()
        }
    }

    suspend fun replaceAll(settings: AppSettings) {
        val t = settings.themeConfig
        dataStore.edit { p ->
            p[K_BASE_MODE] = t.baseMode.name; p[K_COLOR_SCOPE] = t.colorScope.name
            p[K_PRESET_ID] = t.presetId.name; p[K_CORNER_STYLE] = t.cornerStyle.name
            p[K_DENSITY] = t.density.name; p[K_FONT_PAIRING] = t.fontPairing.name
            p[K_MOTION_SCALE] = t.motionScale; p[K_SIMPLE_MODE] = t.simpleMode
            p[K_NAV_BAR_STYLE] = t.navBarStyle.name; p[K_CELEBRATION_STYLE] = t.celebrationStyle.name
            p[K_HAPTICS] = t.hapticsEnabled; p[K_PAGE_TRANSITION] = t.pageTransitionStyle.name
            p[K_ICON_ANIM] = t.iconAnimationsEnabled; p[K_PASSIVE_MORPH] = t.passiveStatusMorphEnabled
            setOrRemove(p, K_SEED_HEX, t.customSeedHex)
            p[K_HARMONY] = t.harmonyStyle.name; p[K_THEME_LOCKED] = t.themeLocked
            p[K_THEME_ROTATION] = t.themeRotationMode.name
            p[K_ANIM_GRADIENT] = t.animatedGradientEnabled
            p[K_GRADIENT_INTENSITY] = t.gradientIntensity.coerceIn(0f, 1f)
            p[K_SMART_CHROME] = t.smartChromeAutoHide
            p[K_ECONOMY_MODE] = settings.economyMode.name
            p[K_WEEKEND_DAYS] = settings.weekendDays.map { it.name }.toSet()
            p[K_ONBOARDING] = settings.onboardingComplete
            p[K_GEMINI_MODEL] = GeminiModelPresets.sanitizeModelId(settings.geminiModelId)
            p[K_PROOF_QUICK] = settings.proofQuickMinutes.coerceIn(0, 180)
            p[K_PROOF_DEEP] = settings.proofDeepMinutes.coerceIn(0, 240)
            p[K_PROOF_HEAVY] = settings.proofHeavyMinutes.coerceIn(0, 360)
            p[K_PROOF_FAIL] = settings.proofFailMinutes.coerceIn(0, 60)
            p[K_PROOF_STRICT] = settings.proofStrictness.name
            p[K_PROOF_VERIFY] = settings.proofVerificationEnabled
            p[K_CURBOX_COND] = settings.curboxUnlockConditionId.ifBlank { AppSettings.DEFAULT_UNLOCK_CONDITION_ID }
            p[K_EARLY_RELOCK_SNAP] = settings.earlyRelockSnapFocusEnabled
            p[K_COMPANION_HOST] = settings.companionHostEnabled
            p[K_AUTO_DND] = settings.autoDndOnHardLock
            p[K_TAMPER_NOTIF] = settings.tamperNotificationsEnabled
            p[K_TASKS_SYNC] = settings.tasksOrgSyncEnabled
            p[K_VOICE_AI] = settings.voiceAiRefineEnabled
            p[K_SUBTASK_PAY_ON] = settings.subtaskMicroPayoutEnabled
            p[K_SUBTASK_PAY_MIN] = settings.subtaskMicroPayoutMinutes.coerceIn(0, 15)
            p[K_CAP_LABS] = settings.capLabsMinutes.coerceIn(10, 240)
            p[K_CAP_LECTURES] = settings.capLecturesMinutes.coerceIn(10, 240)
            p[K_CAP_TASKS] = settings.capTasksMinutes.coerceIn(10, 240)
            p[K_CAP_ANKI] = settings.capAnkiMinutes.coerceIn(10, 240)
            setOrRemove(p, K_CURBOX_PKG, settings.selectedCurboxPackage)
            setOrRemove(p, K_EARLY_GROUP, settings.earlyRelockFocusGroupId)
            p[K_MODULES] = settings.enabledModules.map { it.name }.toSet()
        }
    }

    private suspend fun <T> put(key: Preferences.Key<T>, value: T) { dataStore.edit { it[key] = value } }

    companion object {
        private val K_BASE_MODE = stringPreferencesKey("theme_base_mode")
        private val K_COLOR_SCOPE = stringPreferencesKey("theme_color_scope")
        private val K_PRESET_ID = stringPreferencesKey("theme_preset_id")
        private val K_CORNER_STYLE = stringPreferencesKey("theme_corner_style")
        private val K_DENSITY = stringPreferencesKey("theme_density")
        private val K_FONT_PAIRING = stringPreferencesKey("theme_font_pairing")
        private val K_MOTION_SCALE = floatPreferencesKey("theme_motion_scale")
        private val K_SIMPLE_MODE = booleanPreferencesKey("theme_simple_mode")
        private val K_NAV_BAR_STYLE = stringPreferencesKey("theme_nav_bar_style")
        private val K_CELEBRATION_STYLE = stringPreferencesKey("theme_celebration_style")
        private val K_HAPTICS = booleanPreferencesKey("theme_haptics_enabled")
        private val K_PAGE_TRANSITION = stringPreferencesKey("theme_page_transition_style")
        private val K_ICON_ANIM = booleanPreferencesKey("theme_icon_animations_enabled")
        private val K_PASSIVE_MORPH = booleanPreferencesKey("theme_passive_status_morph_enabled")
        private val K_SEED_HEX = stringPreferencesKey("theme_custom_seed_hex")
        private val K_HARMONY = stringPreferencesKey("theme_harmony_style")
        private val K_THEME_LOCKED = booleanPreferencesKey("theme_locked")
        private val K_THEME_ROTATION = stringPreferencesKey("theme_rotation_mode")
        private val K_ANIM_GRADIENT = booleanPreferencesKey("theme_animated_gradient_enabled")
        private val K_GRADIENT_INTENSITY = floatPreferencesKey("theme_gradient_intensity")
        private val K_SMART_CHROME = booleanPreferencesKey("theme_smart_chrome_auto_hide")
        private val K_ECONOMY_MODE = stringPreferencesKey("economy_mode")
        private val K_WEEKEND_DAYS = stringSetPreferencesKey("weekend_days")
        private val K_ONBOARDING = booleanPreferencesKey("onboarding_complete")
        private val K_GEMINI_MODEL = stringPreferencesKey("gemini_model_id")
        private val K_PROOF_QUICK = intPreferencesKey("proof_quick_minutes")
        private val K_PROOF_DEEP = intPreferencesKey("proof_deep_minutes")
        private val K_PROOF_HEAVY = intPreferencesKey("proof_heavy_minutes")
        private val K_PROOF_FAIL = intPreferencesKey("proof_fail_minutes")
        private val K_PROOF_STRICT = stringPreferencesKey("proof_strictness")
        private val K_PROOF_VERIFY = booleanPreferencesKey("proof_verification_enabled")
        private val K_CURBOX_PKG = stringPreferencesKey("selected_curbox_package")
        private val K_CURBOX_COND = stringPreferencesKey("curbox_unlock_condition_id")
        private val K_EARLY_RELOCK_SNAP = booleanPreferencesKey("early_relock_snap_focus")
        private val K_EARLY_GROUP = stringPreferencesKey("early_relock_focus_group_id")
        private val K_COMPANION_HOST = booleanPreferencesKey("companion_host_enabled")
        private val K_AUTO_DND = booleanPreferencesKey("auto_dnd_on_hard_lock")
        private val K_TAMPER_NOTIF = booleanPreferencesKey("tamper_notifications_enabled")
        private val K_TASKS_SYNC = booleanPreferencesKey("tasks_org_sync_enabled")
        private val K_VOICE_AI = booleanPreferencesKey("voice_ai_refine_enabled")
        private val K_SUBTASK_PAY_ON = booleanPreferencesKey("subtask_micro_payout_enabled")
        private val K_SUBTASK_PAY_MIN = intPreferencesKey("subtask_micro_payout_minutes")
        private val K_CAP_LABS = intPreferencesKey("cap_labs_minutes")
        private val K_CAP_LECTURES = intPreferencesKey("cap_lectures_minutes")
        private val K_CAP_TASKS = intPreferencesKey("cap_tasks_minutes")
        private val K_CAP_ANKI = intPreferencesKey("cap_anki_minutes")
        private val K_MODULES = stringSetPreferencesKey("enabled_modules")

        fun parseModules(raw: Set<String>?): Set<ModuleId> =
            if (raw == null) ModuleRegistry.defaultEnabledIds()
            else raw.mapNotNull { n -> ModuleId.entries.firstOrNull { it.name == n } }.toSet()

        private fun setOrRemove(p: MutablePreferences, k: Preferences.Key<String>, v: String?) {
            val clean = v?.trim()?.takeIf { it.isNotEmpty() }
            if (clean == null) p.remove(k) else p[k] = clean
        }

        private fun Preferences.toAppSettings(): AppSettings {
            val rawMotion = this[K_MOTION_SCALE] ?: 1.0f
            val safeMotion = HabitatThemeConfig.SUPPORTED_MOTION_SCALES.minByOrNull { kotlin.math.abs(it - rawMotion) } ?: 1.0f
            val weekend = this[K_WEEKEND_DAYS]
                ?.mapNotNull { n -> HabitatWeekday.entries.firstOrNull { it.name == n } }
                ?.toSet()?.ifEmpty { AppSettings.DEFAULT_WEEKEND_DAYS }
                ?: AppSettings.DEFAULT_WEEKEND_DAYS
            return AppSettings(
                themeConfig = HabitatThemeConfig(
                    baseMode = safeEnumValueOf(this[K_BASE_MODE], HabitatBaseMode.AMOLED_DARK),
                    colorScope = safeEnumValueOf(this[K_COLOR_SCOPE], HabitatColorScope.UNIFIED),
                    presetId = safeEnumValueOf(this[K_PRESET_ID], HabitatPresetId.FOREST_SAGE),
                    cornerStyle = safeEnumValueOf(this[K_CORNER_STYLE], HabitatCornerStyle.BALANCED),
                    density = safeEnumValueOf(this[K_DENSITY], HabitatDensity.COZY),
                    fontPairing = safeEnumValueOf(this[K_FONT_PAIRING], HabitatFontPairing.STANDARD),
                    motionScale = safeMotion,
                    simpleMode = this[K_SIMPLE_MODE] ?: false,
                    navBarStyle = safeEnumValueOf(this[K_NAV_BAR_STYLE], HabitatNavBarStyle.DETACHED_FLOATING_PILL),
                    celebrationStyle = safeEnumValueOf(this[K_CELEBRATION_STYLE], CelebrationStyle.EXPRESSIVE_MASCOT),
                    hapticsEnabled = this[K_HAPTICS] ?: true,
                    pageTransitionStyle = PageTransitionStyle.fromStored(this[K_PAGE_TRANSITION]),
                    iconAnimationsEnabled = this[K_ICON_ANIM] ?: true,
                    passiveStatusMorphEnabled = this[K_PASSIVE_MORPH] ?: true,
                    customSeedHex = this[K_SEED_HEX]?.takeIf { it.isNotBlank() },
                    harmonyStyle = safeEnumValueOf(this[K_HARMONY], HarmonyStyle.SAGE_V2),
                    themeLocked = this[K_THEME_LOCKED] ?: false,
                    themeRotationMode = safeEnumValueOf(this[K_THEME_ROTATION], ThemeRotationMode.LOCKED_CUSTOM),
                    animatedGradientEnabled = this[K_ANIM_GRADIENT] ?: true,
                    gradientIntensity = (this[K_GRADIENT_INTENSITY] ?: 0.55f).coerceIn(0f, 1f),
                    smartChromeAutoHide = this[K_SMART_CHROME] ?: true,
                ),
                economyMode = safeEnumValueOf(this[K_ECONOMY_MODE], EconomyMode.NORMAL),
                weekendDays = weekend,
                onboardingComplete = this[K_ONBOARDING] ?: false,
                geminiModelId = GeminiModelPresets.sanitizeModelId(this[K_GEMINI_MODEL] ?: AppSettings.DEFAULT_GEMINI_MODEL),
                proofQuickMinutes = (this[K_PROOF_QUICK] ?: ProofPayoutConfig.DEFAULT_QUICK_MINUTES).coerceIn(0, 180),
                proofDeepMinutes = (this[K_PROOF_DEEP] ?: ProofPayoutConfig.DEFAULT_DEEP_MINUTES).coerceIn(0, 240),
                proofHeavyMinutes = (this[K_PROOF_HEAVY] ?: ProofPayoutConfig.DEFAULT_HEAVY_MINUTES).coerceIn(0, 360),
                proofFailMinutes = (this[K_PROOF_FAIL] ?: ProofPayoutConfig.DEFAULT_FAIL_MINUTES).coerceIn(0, 60),
                proofStrictness = safeEnumValueOf(this[K_PROOF_STRICT], ProofStrictness.STRICT),
                proofVerificationEnabled = this[K_PROOF_VERIFY] ?: true,
                selectedCurboxPackage = this[K_CURBOX_PKG]?.takeIf { it.isNotBlank() },
                curboxUnlockConditionId = this[K_CURBOX_COND]?.ifBlank { AppSettings.DEFAULT_UNLOCK_CONDITION_ID } ?: AppSettings.DEFAULT_UNLOCK_CONDITION_ID,
                earlyRelockSnapFocusEnabled = this[K_EARLY_RELOCK_SNAP] ?: false,
                earlyRelockFocusGroupId = this[K_EARLY_GROUP]?.takeIf { it.isNotBlank() },
                companionHostEnabled = this[K_COMPANION_HOST] ?: false,
                autoDndOnHardLock = this[K_AUTO_DND] ?: false,
                tamperNotificationsEnabled = this[K_TAMPER_NOTIF] ?: false,
                tasksOrgSyncEnabled = this[K_TASKS_SYNC] ?: false,
                voiceAiRefineEnabled = this[K_VOICE_AI] ?: true,
                subtaskMicroPayoutEnabled = this[K_SUBTASK_PAY_ON] ?: false,
                subtaskMicroPayoutMinutes = (this[K_SUBTASK_PAY_MIN] ?: AppSettings.DEFAULT_SUBTASK_MICRO_PAYOUT_MINUTES).coerceIn(0, 15),
                capLabsMinutes = (this[K_CAP_LABS] ?: AppSettings.DEFAULT_CAP_LABS_MINUTES).coerceIn(10, 240),
                capLecturesMinutes = (this[K_CAP_LECTURES] ?: AppSettings.DEFAULT_CAP_LECTURES_MINUTES).coerceIn(10, 240),
                capTasksMinutes = (this[K_CAP_TASKS] ?: AppSettings.DEFAULT_CAP_TASKS_MINUTES).coerceIn(10, 240),
                capAnkiMinutes = (this[K_CAP_ANKI] ?: AppSettings.DEFAULT_CAP_ANKI_MINUTES).coerceIn(10, 240),
                enabledModules = parseModules(this[K_MODULES]),
            )
        }
    }
}
