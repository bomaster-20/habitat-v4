package com.habitat.companion.v4.core.domain.model

import com.habitat.companion.v4.core.domain.proof.ProofPayoutConfig
import com.habitat.companion.v4.core.domain.proof.ProofStrictness
import kotlinx.serialization.Serializable

/**
 * Allow-listed non-secret backup payload (schemaVersion = 1, Slice 0/1/2 compatible).
 * Optional defaulted fields keep older backups importable.
 * Zero API key, token, or credential fields exist here — not even nullable.
 */
@Serializable
data class BackupPayload(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val baseMode: String = HabitatBaseMode.SYSTEM.name,
    val colorScope: String = HabitatColorScope.UNIFIED.name,
    val presetId: String = HabitatPresetId.SLATE_TEAL.name,
    val cornerStyle: String = HabitatCornerStyle.BALANCED.name,
    val density: String = HabitatDensity.COZY.name,
    val fontPairing: String = HabitatFontPairing.STANDARD.name,
    val motionScale: Float = 1.0f,
    val simpleMode: Boolean = false,
    val navBarStyle: String = HabitatNavBarStyle.DETACHED_FLOATING_PILL.name,
    val celebrationStyle: String = CelebrationStyle.EXPRESSIVE_MASCOT.name,
    val hapticsEnabled: Boolean = true,
    val pageTransitionStyle: String = PageTransitionStyle.SHARED_AXIS_DEPTH.name,
    val iconAnimationsEnabled: Boolean = true,
    val passiveStatusMorphEnabled: Boolean = true,
    val customSeedHex: String? = null,
    val harmonyStyle: String = HarmonyStyle.SAGE_V2.name,
    val themeLocked: Boolean = false,
    val themeRotationMode: String = ThemeRotationMode.LOCKED_CUSTOM.name,
    val animatedGradientEnabled: Boolean = true,
    val gradientIntensity: Float = 0.55f,
    val smartChromeAutoHide: Boolean = true,
    val economyMode: String = EconomyMode.NORMAL.name,
    val weekendDays: List<String> = AppSettings.DEFAULT_WEEKEND_DAYS.map { it.name },
    val onboardingComplete: Boolean = false,
    val geminiModelId: String = AppSettings.DEFAULT_GEMINI_MODEL,
    val proofQuickMinutes: Int = ProofPayoutConfig.DEFAULT_QUICK_MINUTES,
    val proofDeepMinutes: Int = ProofPayoutConfig.DEFAULT_DEEP_MINUTES,
    val proofHeavyMinutes: Int = ProofPayoutConfig.DEFAULT_HEAVY_MINUTES,
    val proofFailMinutes: Int = ProofPayoutConfig.DEFAULT_FAIL_MINUTES,
    val proofStrictness: String = ProofStrictness.STRICT.name,
    val proofVerificationEnabled: Boolean = true,
    val selectedCurboxPackage: String? = null,
    val curboxUnlockConditionId: String = AppSettings.DEFAULT_UNLOCK_CONDITION_ID,
    val earlyRelockSnapFocusEnabled: Boolean = false,
    val earlyRelockFocusGroupId: String? = null,
    val companionHostEnabled: Boolean = false,
    val autoDndOnHardLock: Boolean = false,
    val tamperNotificationsEnabled: Boolean = false,
    val tasksOrgSyncEnabled: Boolean = false,
    val voiceAiRefineEnabled: Boolean = true,
    val subtaskMicroPayoutEnabled: Boolean = false,
    val subtaskMicroPayoutMinutes: Int = AppSettings.DEFAULT_SUBTASK_MICRO_PAYOUT_MINUTES,
    val capLabsMinutes: Int = AppSettings.DEFAULT_CAP_LABS_MINUTES,
    val capLecturesMinutes: Int = AppSettings.DEFAULT_CAP_LECTURES_MINUTES,
    val capTasksMinutes: Int = AppSettings.DEFAULT_CAP_TASKS_MINUTES,
    val capAnkiMinutes: Int = AppSettings.DEFAULT_CAP_ANKI_MINUTES,
    val enabledModules: List<String> = ModuleRegistry.defaultEnabledIds().map { it.name },
) {
    fun toAppSettings(): AppSettings {
        val parsedWeekend = weekendDays
            .mapNotNull { raw -> HabitatWeekday.entries.firstOrNull { it.name == raw } }
            .toSet()
            .ifEmpty { AppSettings.DEFAULT_WEEKEND_DAYS }
        val parsedModules = enabledModules
            .mapNotNull { raw -> ModuleId.entries.firstOrNull { it.name == raw } }
            .toSet()
        val safeMotion = HabitatThemeConfig.SUPPORTED_MOTION_SCALES
            .minByOrNull { kotlin.math.abs(it - motionScale) } ?: 1.0f
        return AppSettings(
            themeConfig = HabitatThemeConfig(
                baseMode = safeEnumValueOf(baseMode, HabitatBaseMode.AMOLED_DARK),
                colorScope = safeEnumValueOf(colorScope, HabitatColorScope.UNIFIED),
                presetId = safeEnumValueOf(presetId, HabitatPresetId.FOREST_SAGE),
                cornerStyle = safeEnumValueOf(cornerStyle, HabitatCornerStyle.BALANCED),
                density = safeEnumValueOf(density, HabitatDensity.COZY),
                fontPairing = safeEnumValueOf(fontPairing, HabitatFontPairing.STANDARD),
                motionScale = safeMotion,
                simpleMode = simpleMode,
                navBarStyle = safeEnumValueOf(navBarStyle, HabitatNavBarStyle.DETACHED_FLOATING_PILL),
                celebrationStyle = safeEnumValueOf(celebrationStyle, CelebrationStyle.EXPRESSIVE_MASCOT),
                hapticsEnabled = hapticsEnabled,
                pageTransitionStyle = PageTransitionStyle.fromStored(pageTransitionStyle),
                iconAnimationsEnabled = iconAnimationsEnabled,
                passiveStatusMorphEnabled = passiveStatusMorphEnabled,
                customSeedHex = customSeedHex?.trim()?.takeIf { it.isNotEmpty() },
                harmonyStyle = safeEnumValueOf(harmonyStyle, HarmonyStyle.SAGE_V2),
                themeLocked = themeLocked,
                themeRotationMode = safeEnumValueOf(themeRotationMode, ThemeRotationMode.LOCKED_CUSTOM),
                animatedGradientEnabled = animatedGradientEnabled,
                gradientIntensity = gradientIntensity.coerceIn(0f, 1f),
                smartChromeAutoHide = smartChromeAutoHide,
            ),
            economyMode = safeEnumValueOf(economyMode, EconomyMode.NORMAL),
            weekendDays = parsedWeekend,
            onboardingComplete = onboardingComplete,
            geminiModelId = geminiModelId.trim().ifBlank { AppSettings.DEFAULT_GEMINI_MODEL },
            proofQuickMinutes = proofQuickMinutes.coerceIn(0, 180),
            proofDeepMinutes = proofDeepMinutes.coerceIn(0, 240),
            proofHeavyMinutes = proofHeavyMinutes.coerceIn(0, 360),
            proofFailMinutes = proofFailMinutes.coerceIn(0, 60),
            proofStrictness = safeEnumValueOf(proofStrictness, ProofStrictness.STRICT),
            proofVerificationEnabled = proofVerificationEnabled,
            selectedCurboxPackage = selectedCurboxPackage?.trim()?.takeIf { it.isNotEmpty() },
            curboxUnlockConditionId = curboxUnlockConditionId.trim()
                .ifBlank { AppSettings.DEFAULT_UNLOCK_CONDITION_ID },
            earlyRelockSnapFocusEnabled = earlyRelockSnapFocusEnabled,
            earlyRelockFocusGroupId = earlyRelockFocusGroupId?.trim()?.takeIf { it.isNotEmpty() },
            companionHostEnabled = companionHostEnabled,
            autoDndOnHardLock = autoDndOnHardLock,
            tamperNotificationsEnabled = tamperNotificationsEnabled,
            tasksOrgSyncEnabled = tasksOrgSyncEnabled,
            voiceAiRefineEnabled = voiceAiRefineEnabled,
            subtaskMicroPayoutEnabled = subtaskMicroPayoutEnabled,
            subtaskMicroPayoutMinutes = subtaskMicroPayoutMinutes.coerceIn(0, 15),
            capLabsMinutes = capLabsMinutes.coerceIn(10, 240),
            capLecturesMinutes = capLecturesMinutes.coerceIn(10, 240),
            capTasksMinutes = capTasksMinutes.coerceIn(10, 240),
            capAnkiMinutes = capAnkiMinutes.coerceIn(10, 240),
            enabledModules = parsedModules,
        )
    }

    companion object {
        const val CURRENT_SCHEMA_VERSION = 1

        fun fromAppSettings(settings: AppSettings): BackupPayload {
            val t = settings.themeConfig
            return BackupPayload(
                schemaVersion = CURRENT_SCHEMA_VERSION,
                baseMode = t.baseMode.name,
                colorScope = t.colorScope.name,
                presetId = t.presetId.name,
                cornerStyle = t.cornerStyle.name,
                density = t.density.name,
                fontPairing = t.fontPairing.name,
                motionScale = t.motionScale,
                simpleMode = t.simpleMode,
                navBarStyle = t.navBarStyle.name,
                celebrationStyle = t.celebrationStyle.name,
                hapticsEnabled = t.hapticsEnabled,
                pageTransitionStyle = t.pageTransitionStyle.name,
                iconAnimationsEnabled = t.iconAnimationsEnabled,
                passiveStatusMorphEnabled = t.passiveStatusMorphEnabled,
                customSeedHex = t.customSeedHex,
                harmonyStyle = t.harmonyStyle.name,
                themeLocked = t.themeLocked,
                themeRotationMode = t.themeRotationMode.name,
                animatedGradientEnabled = t.animatedGradientEnabled,
                gradientIntensity = t.gradientIntensity,
                smartChromeAutoHide = t.smartChromeAutoHide,
                economyMode = settings.economyMode.name,
                weekendDays = settings.weekendDays.map { it.name }.sorted(),
                onboardingComplete = settings.onboardingComplete,
                geminiModelId = settings.geminiModelId,
                proofQuickMinutes = settings.proofQuickMinutes,
                proofDeepMinutes = settings.proofDeepMinutes,
                proofHeavyMinutes = settings.proofHeavyMinutes,
                proofFailMinutes = settings.proofFailMinutes,
                proofStrictness = settings.proofStrictness.name,
                proofVerificationEnabled = settings.proofVerificationEnabled,
                selectedCurboxPackage = settings.selectedCurboxPackage,
                curboxUnlockConditionId = settings.curboxUnlockConditionId,
                earlyRelockSnapFocusEnabled = settings.earlyRelockSnapFocusEnabled,
                earlyRelockFocusGroupId = settings.earlyRelockFocusGroupId,
                companionHostEnabled = settings.companionHostEnabled,
                autoDndOnHardLock = settings.autoDndOnHardLock,
                tamperNotificationsEnabled = settings.tamperNotificationsEnabled,
                tasksOrgSyncEnabled = settings.tasksOrgSyncEnabled,
                voiceAiRefineEnabled = settings.voiceAiRefineEnabled,
                subtaskMicroPayoutEnabled = settings.subtaskMicroPayoutEnabled,
                subtaskMicroPayoutMinutes = settings.subtaskMicroPayoutMinutes,
                capLabsMinutes = settings.capLabsMinutes,
                capLecturesMinutes = settings.capLecturesMinutes,
                capTasksMinutes = settings.capTasksMinutes,
                capAnkiMinutes = settings.capAnkiMinutes,
                enabledModules = settings.enabledModules.map { it.name }.sorted(),
            )
        }
    }
}
