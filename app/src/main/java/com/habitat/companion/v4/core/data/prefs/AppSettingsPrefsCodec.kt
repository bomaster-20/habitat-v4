package com.habitat.companion.v4.core.data.prefs

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.habitat.companion.v4.core.domain.ai.GeminiModelPresets
import com.habitat.companion.v4.core.domain.copy.HabitatPersonality
import com.habitat.companion.v4.core.domain.model.AppSettings
import com.habitat.companion.v4.core.domain.model.BackdropPattern
import com.habitat.companion.v4.core.domain.model.CelebrationStyle
import com.habitat.companion.v4.core.domain.model.EconomyMode
import com.habitat.companion.v4.core.domain.model.GearGesture
import com.habitat.companion.v4.core.domain.model.HabitatBaseMode
import com.habitat.companion.v4.core.domain.model.HabitatColorScope
import com.habitat.companion.v4.core.domain.model.HabitatCornerStyle
import com.habitat.companion.v4.core.domain.model.HabitatDensity
import com.habitat.companion.v4.core.domain.model.HabitatFontPairing
import com.habitat.companion.v4.core.domain.model.HabitatNavBarStyle
import com.habitat.companion.v4.core.domain.model.HabitatPresetId
import com.habitat.companion.v4.core.domain.model.HabitatProgressStyle
import com.habitat.companion.v4.core.domain.model.HabitatThemeConfig
import com.habitat.companion.v4.core.domain.model.HabitatWeekday
import com.habitat.companion.v4.core.domain.model.HapticStrength
import com.habitat.companion.v4.core.domain.model.HarmonyStyle
import com.habitat.companion.v4.core.domain.model.ModuleId
import com.habitat.companion.v4.core.domain.model.ModuleRegistry
import com.habitat.companion.v4.core.domain.model.PageTransitionStyle
import com.habitat.companion.v4.core.domain.model.SpeechLanguageMode
import com.habitat.companion.v4.core.domain.model.TasksConflictWinner
import com.habitat.companion.v4.core.domain.model.ThemeRotationMode
import com.habitat.companion.v4.core.domain.model.ThemeVibeSnapshot
import com.habitat.companion.v4.core.domain.model.safeEnumValueOf
import com.habitat.companion.v4.core.domain.proof.ProofPayoutConfig
import com.habitat.companion.v4.core.domain.proof.ProofStrictness
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

internal object AppSettingsPrefsCodec {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    val K_BASE_MODE = stringPreferencesKey("theme_base_mode")
    val K_COLOR_SCOPE = stringPreferencesKey("theme_color_scope")
    val K_PRESET_ID = stringPreferencesKey("theme_preset_id")
    val K_CORNER_STYLE = stringPreferencesKey("theme_corner_style")
    val K_DENSITY = stringPreferencesKey("theme_density")
    val K_FONT_PAIRING = stringPreferencesKey("theme_font_pairing")
    val K_TEXT_SCALE = floatPreferencesKey("theme_text_scale")
    val K_LETTER_SPACING = floatPreferencesKey("theme_letter_spacing_delta")
    val K_BOLD_HEADINGS = booleanPreferencesKey("theme_bold_headings")
    val K_HIGH_CONTRAST = booleanPreferencesKey("theme_high_contrast_text")
    val K_CUSTOM_FONT_PATH = stringPreferencesKey("theme_custom_font_path")
    val K_MOTION_SCALE = floatPreferencesKey("theme_motion_scale")
    val K_SIMPLE_MODE = booleanPreferencesKey("theme_simple_mode")
    val K_NAV_BAR_STYLE = stringPreferencesKey("theme_nav_bar_style")
    val K_SHOW_LEDGER_TAB = booleanPreferencesKey("theme_show_ledger_tab")
    val K_GEAR_GESTURE = stringPreferencesKey("theme_gear_gesture")
    val K_PROGRESS_STYLE = stringPreferencesKey("theme_progress_style")
    val K_CELEBRATION_STYLE = stringPreferencesKey("theme_celebration_style")
    val K_HAPTICS = booleanPreferencesKey("theme_haptics_enabled")
    val K_HAPTIC_STRENGTH = stringPreferencesKey("theme_haptic_strength")
    val K_PAGE_TRANSITION = stringPreferencesKey("theme_page_transition_style")
    val K_ICON_ANIM = booleanPreferencesKey("theme_icon_animations_enabled")
    val K_PASSIVE_MORPH = booleanPreferencesKey("theme_passive_status_morph_enabled")
    val K_SEED_HEX = stringPreferencesKey("theme_custom_seed_hex")
    val K_HARMONY = stringPreferencesKey("theme_harmony_style")
    val K_THEME_LOCKED = booleanPreferencesKey("theme_locked")
    val K_THEME_ROTATION = stringPreferencesKey("theme_rotation_mode")
    val K_ANIM_GRADIENT = booleanPreferencesKey("theme_animated_gradient_enabled")
    val K_GRADIENT_INTENSITY = floatPreferencesKey("theme_gradient_intensity")
    val K_BACKDROP_PATTERN = stringPreferencesKey("theme_backdrop_pattern")
    val K_SMART_CHROME = booleanPreferencesKey("theme_smart_chrome_auto_hide")
    val K_AUTO_HIDE_STATUS = booleanPreferencesKey("theme_auto_hide_status")
    val K_AUTO_HIDE_NAV = booleanPreferencesKey("theme_auto_hide_nav")
    val K_VIBE_SNAPSHOTS = stringPreferencesKey("theme_vibe_snapshots_json")
    val K_ECONOMY_MODE = stringPreferencesKey("economy_mode")
    val K_PERSONALITY = stringPreferencesKey("habitat_personality")
    val K_WEEKEND_DAYS = stringSetPreferencesKey("weekend_days")
    val K_ONBOARDING = booleanPreferencesKey("onboarding_complete")
    val K_GEMINI_MODEL = stringPreferencesKey("gemini_model_id")
    val K_PROOF_QUICK = intPreferencesKey("proof_quick_minutes")
    val K_PROOF_DEEP = intPreferencesKey("proof_deep_minutes")
    val K_PROOF_HEAVY = intPreferencesKey("proof_heavy_minutes")
    val K_PROOF_FAIL = intPreferencesKey("proof_fail_minutes")
    val K_PROOF_STRICT = stringPreferencesKey("proof_strictness")
    val K_PROOF_VERIFY = booleanPreferencesKey("proof_verification_enabled")
    val K_CURBOX_PKG = stringPreferencesKey("selected_curbox_package")
    val K_CURBOX_COND = stringPreferencesKey("curbox_unlock_condition_id")
    val K_EARLY_RELOCK_SNAP = booleanPreferencesKey("early_relock_snap_focus")
    val K_EARLY_GROUP = stringPreferencesKey("early_relock_focus_group_id")
    val K_COMPANION_HOST = booleanPreferencesKey("companion_host_enabled")
    val K_AUTO_DND = booleanPreferencesKey("auto_dnd_on_hard_lock")
    val K_TAMPER_NOTIF = booleanPreferencesKey("tamper_notifications_enabled")
    val K_TASKS_SYNC = booleanPreferencesKey("tasks_org_sync_enabled")
    val K_TASKS_PROVIDERS = stringSetPreferencesKey("tasks_selected_providers")
    val K_TASKS_CONFLICT = stringPreferencesKey("tasks_conflict_winner")
    val K_VOICE_AI = booleanPreferencesKey("voice_ai_refine_enabled")
    val K_SPEECH_LANG = stringPreferencesKey("speech_language_mode")
    val K_SPEECH_RESTART = booleanPreferencesKey("speech_auto_restart")
    val K_DIAL_CAP = intPreferencesKey("dial_cap_minutes")
    val K_DIAL_TICK = intPreferencesKey("dial_tick_step_minutes")
    val K_SUBTASK_PAY_ON = booleanPreferencesKey("subtask_micro_payout_enabled")
    val K_SUBTASK_PAY_MIN = intPreferencesKey("subtask_micro_payout_minutes")
    val K_CAP_LABS = intPreferencesKey("cap_labs_minutes")
    val K_CAP_LECTURES = intPreferencesKey("cap_lectures_minutes")
    val K_CAP_TASKS = intPreferencesKey("cap_tasks_minutes")
    val K_CAP_ANKI = intPreferencesKey("cap_anki_minutes")
    val K_MODULES = stringSetPreferencesKey("enabled_modules")

    fun parseModules(raw: Set<String>?): Set<ModuleId> =
        if (raw == null) ModuleRegistry.defaultEnabledIds()
        else raw.mapNotNull { n -> ModuleId.entries.firstOrNull { it.name == n } }.toSet()

    fun setOrRemove(p: MutablePreferences, k: Preferences.Key<String>, v: String?) {
        val clean = v?.trim()?.takeIf { it.isNotEmpty() }
        if (clean == null) p.remove(k) else p[k] = clean
    }

    fun encodeSnapshots(items: List<ThemeVibeSnapshot>): String =
        json.encodeToString(ListSerializer(ThemeVibeSnapshot.serializer()), items.take(HabitatThemeConfig.MAX_VIBE_SNAPSHOTS))

    private fun decodeSnapshots(raw: String?): List<ThemeVibeSnapshot> =
        if (raw.isNullOrBlank()) emptyList()
        else runCatching {
            json.decodeFromString(ListSerializer(ThemeVibeSnapshot.serializer()), raw)
        }.getOrDefault(emptyList()).take(HabitatThemeConfig.MAX_VIBE_SNAPSHOTS)

    fun writeAll(p: MutablePreferences, settings: AppSettings) {
        val t = settings.themeConfig
        p[K_BASE_MODE] = t.baseMode.name; p[K_COLOR_SCOPE] = t.colorScope.name
        p[K_PRESET_ID] = t.presetId.name; p[K_CORNER_STYLE] = t.cornerStyle.name
        p[K_DENSITY] = t.density.name; p[K_FONT_PAIRING] = t.fontPairing.name
        p[K_TEXT_SCALE] = t.textScale.coerceIn(0.85f, 1.30f)
        p[K_LETTER_SPACING] = t.letterSpacingDelta.coerceIn(-0.04f, 0.12f)
        p[K_BOLD_HEADINGS] = t.boldHeadings; p[K_HIGH_CONTRAST] = t.highContrastText
        setOrRemove(p, K_CUSTOM_FONT_PATH, t.customFontPath)
        p[K_MOTION_SCALE] = t.motionScale; p[K_SIMPLE_MODE] = t.simpleMode
        p[K_NAV_BAR_STYLE] = t.navBarStyle.name; p[K_SHOW_LEDGER_TAB] = t.showLedgerTab
        p[K_GEAR_GESTURE] = t.gearGesture.name; p[K_PROGRESS_STYLE] = t.progressStyle.name
        p[K_CELEBRATION_STYLE] = t.celebrationStyle.name
        p[K_HAPTICS] = t.hapticsEnabled; p[K_HAPTIC_STRENGTH] = t.hapticStrength.name
        p[K_PAGE_TRANSITION] = t.pageTransitionStyle.name
        p[K_ICON_ANIM] = t.iconAnimationsEnabled; p[K_PASSIVE_MORPH] = t.passiveStatusMorphEnabled
        setOrRemove(p, K_SEED_HEX, t.customSeedHex)
        p[K_HARMONY] = t.harmonyStyle.name; p[K_THEME_LOCKED] = t.themeLocked
        p[K_THEME_ROTATION] = t.themeRotationMode.name
        p[K_ANIM_GRADIENT] = t.animatedGradientEnabled
        p[K_GRADIENT_INTENSITY] = t.gradientIntensity.coerceIn(0f, 1f)
        p[K_BACKDROP_PATTERN] = t.backdropPattern.name
        p[K_SMART_CHROME] = t.smartChromeAutoHide
        p[K_AUTO_HIDE_STATUS] = t.autoHideStatusCluster
        p[K_AUTO_HIDE_NAV] = t.autoHideBottomNav
        p[K_VIBE_SNAPSHOTS] = encodeSnapshots(t.vibeSnapshots)
        p[K_ECONOMY_MODE] = settings.economyMode.name
        p[K_PERSONALITY] = settings.personality.name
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
        p[K_TASKS_PROVIDERS] = settings.tasksSelectedProviders
        p[K_TASKS_CONFLICT] = settings.tasksConflictWinner.name
        p[K_VOICE_AI] = settings.voiceAiRefineEnabled
        p[K_SPEECH_LANG] = settings.speechLanguageMode.name
        p[K_SPEECH_RESTART] = settings.speechAutoRestart
        p[K_DIAL_CAP] = settings.dialCapMinutes
        p[K_DIAL_TICK] = settings.dialTickStepMinutes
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

    fun decode(prefs: Preferences): AppSettings {
        val rawMotion = prefs[K_MOTION_SCALE] ?: 1.0f
        val safeMotion = HabitatThemeConfig.SUPPORTED_MOTION_SCALES.minByOrNull { kotlin.math.abs(it - rawMotion) } ?: 1.0f
        val weekend = prefs[K_WEEKEND_DAYS]
            ?.mapNotNull { n -> HabitatWeekday.entries.firstOrNull { it.name == n } }
            ?.toSet()?.ifEmpty { AppSettings.DEFAULT_WEEKEND_DAYS }
            ?: AppSettings.DEFAULT_WEEKEND_DAYS
        return AppSettings(
            themeConfig = HabitatThemeConfig(
                baseMode = safeEnumValueOf(prefs[K_BASE_MODE], HabitatBaseMode.AMOLED_DARK),
                colorScope = safeEnumValueOf(prefs[K_COLOR_SCOPE], HabitatColorScope.UNIFIED),
                presetId = safeEnumValueOf(prefs[K_PRESET_ID], HabitatPresetId.FOREST_SAGE),
                cornerStyle = safeEnumValueOf(prefs[K_CORNER_STYLE], HabitatCornerStyle.BALANCED),
                density = safeEnumValueOf(prefs[K_DENSITY], HabitatDensity.COZY),
                fontPairing = safeEnumValueOf(prefs[K_FONT_PAIRING], HabitatFontPairing.STANDARD),
                textScale = (prefs[K_TEXT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.30f),
                letterSpacingDelta = (prefs[K_LETTER_SPACING] ?: 0f).coerceIn(-0.04f, 0.12f),
                boldHeadings = prefs[K_BOLD_HEADINGS] ?: false,
                highContrastText = prefs[K_HIGH_CONTRAST] ?: false,
                customFontPath = prefs[K_CUSTOM_FONT_PATH]?.takeIf { it.isNotBlank() },
                motionScale = safeMotion,
                simpleMode = prefs[K_SIMPLE_MODE] ?: false,
                navBarStyle = safeEnumValueOf(prefs[K_NAV_BAR_STYLE], HabitatNavBarStyle.DETACHED_FLOATING_PILL),
                showLedgerTab = prefs[K_SHOW_LEDGER_TAB] ?: false,
                gearGesture = safeEnumValueOf(prefs[K_GEAR_GESTURE], GearGesture.DOUBLE_TAP_SEARCH),
                progressStyle = safeEnumValueOf(prefs[K_PROGRESS_STYLE], HabitatProgressStyle.WAVY_EXPRESSIVE),
                celebrationStyle = safeEnumValueOf(prefs[K_CELEBRATION_STYLE], CelebrationStyle.EXPRESSIVE_MASCOT),
                hapticsEnabled = prefs[K_HAPTICS] ?: true,
                hapticStrength = safeEnumValueOf(prefs[K_HAPTIC_STRENGTH], HapticStrength.MEDIUM),
                pageTransitionStyle = PageTransitionStyle.fromStored(prefs[K_PAGE_TRANSITION]),
                iconAnimationsEnabled = prefs[K_ICON_ANIM] ?: true,
                passiveStatusMorphEnabled = prefs[K_PASSIVE_MORPH] ?: true,
                customSeedHex = prefs[K_SEED_HEX]?.takeIf { it.isNotBlank() },
                harmonyStyle = safeEnumValueOf(prefs[K_HARMONY], HarmonyStyle.SAGE_V2),
                themeLocked = prefs[K_THEME_LOCKED] ?: false,
                themeRotationMode = safeEnumValueOf(prefs[K_THEME_ROTATION], ThemeRotationMode.LOCKED_CUSTOM),
                animatedGradientEnabled = prefs[K_ANIM_GRADIENT] ?: true,
                gradientIntensity = (prefs[K_GRADIENT_INTENSITY] ?: 0.65f).coerceIn(0f, 1f),
                backdropPattern = safeEnumValueOf(prefs[K_BACKDROP_PATTERN], BackdropPattern.RADIAL_ORBS),
                smartChromeAutoHide = prefs[K_SMART_CHROME] ?: true,
                autoHideStatusCluster = prefs[K_AUTO_HIDE_STATUS] ?: true,
                autoHideBottomNav = prefs[K_AUTO_HIDE_NAV] ?: true,
                vibeSnapshots = decodeSnapshots(prefs[K_VIBE_SNAPSHOTS]),
            ),
            economyMode = safeEnumValueOf(prefs[K_ECONOMY_MODE], EconomyMode.NORMAL),
            personality = safeEnumValueOf(prefs[K_PERSONALITY], HabitatPersonality.PLAYFUL_BUM_TIME),
            weekendDays = weekend,
            onboardingComplete = prefs[K_ONBOARDING] ?: false,
            geminiModelId = GeminiModelPresets.sanitizeModelId(prefs[K_GEMINI_MODEL] ?: AppSettings.DEFAULT_GEMINI_MODEL),
            proofQuickMinutes = (prefs[K_PROOF_QUICK] ?: ProofPayoutConfig.DEFAULT_QUICK_MINUTES).coerceIn(0, 180),
            proofDeepMinutes = (prefs[K_PROOF_DEEP] ?: ProofPayoutConfig.DEFAULT_DEEP_MINUTES).coerceIn(0, 240),
            proofHeavyMinutes = (prefs[K_PROOF_HEAVY] ?: ProofPayoutConfig.DEFAULT_HEAVY_MINUTES).coerceIn(0, 360),
            proofFailMinutes = (prefs[K_PROOF_FAIL] ?: ProofPayoutConfig.DEFAULT_FAIL_MINUTES).coerceIn(0, 60),
            proofStrictness = safeEnumValueOf(prefs[K_PROOF_STRICT], ProofStrictness.STRICT),
            proofVerificationEnabled = prefs[K_PROOF_VERIFY] ?: true,
            selectedCurboxPackage = prefs[K_CURBOX_PKG]?.takeIf { it.isNotBlank() },
            curboxUnlockConditionId = prefs[K_CURBOX_COND]?.ifBlank { AppSettings.DEFAULT_UNLOCK_CONDITION_ID } ?: AppSettings.DEFAULT_UNLOCK_CONDITION_ID,
            earlyRelockSnapFocusEnabled = prefs[K_EARLY_RELOCK_SNAP] ?: false,
            earlyRelockFocusGroupId = prefs[K_EARLY_GROUP]?.takeIf { it.isNotBlank() },
            companionHostEnabled = prefs[K_COMPANION_HOST] ?: false,
            autoDndOnHardLock = prefs[K_AUTO_DND] ?: false,
            tamperNotificationsEnabled = prefs[K_TAMPER_NOTIF] ?: false,
            tasksOrgSyncEnabled = prefs[K_TASKS_SYNC] ?: false,
            tasksSelectedProviders = prefs[K_TASKS_PROVIDERS] ?: emptySet(),
            tasksConflictWinner = safeEnumValueOf(prefs[K_TASKS_CONFLICT], TasksConflictWinner.NEWER_TIMESTAMP),
            voiceAiRefineEnabled = prefs[K_VOICE_AI] ?: true,
            speechLanguageMode = safeEnumValueOf(prefs[K_SPEECH_LANG], SpeechLanguageMode.AUTO),
            speechAutoRestart = prefs[K_SPEECH_RESTART] ?: true,
            dialCapMinutes = (prefs[K_DIAL_CAP] ?: AppSettings.DEFAULT_DIAL_CAP_MINUTES).coerceIn(60, 120),
            dialTickStepMinutes = (prefs[K_DIAL_TICK] ?: AppSettings.DEFAULT_DIAL_TICK_STEP).coerceIn(1, 15),
            subtaskMicroPayoutEnabled = prefs[K_SUBTASK_PAY_ON] ?: false,
            subtaskMicroPayoutMinutes = (prefs[K_SUBTASK_PAY_MIN] ?: AppSettings.DEFAULT_SUBTASK_MICRO_PAYOUT_MINUTES).coerceIn(0, 15),
            capLabsMinutes = (prefs[K_CAP_LABS] ?: AppSettings.DEFAULT_CAP_LABS_MINUTES).coerceIn(10, 240),
            capLecturesMinutes = (prefs[K_CAP_LECTURES] ?: AppSettings.DEFAULT_CAP_LECTURES_MINUTES).coerceIn(10, 240),
            capTasksMinutes = (prefs[K_CAP_TASKS] ?: AppSettings.DEFAULT_CAP_TASKS_MINUTES).coerceIn(10, 240),
            capAnkiMinutes = (prefs[K_CAP_ANKI] ?: AppSettings.DEFAULT_CAP_ANKI_MINUTES).coerceIn(10, 240),
            enabledModules = parseModules(prefs[K_MODULES]),
        )
    }
}
