package com.habitat.companion.v4.core.domain.repository

import com.habitat.companion.v4.core.domain.copy.HabitatPersonality
import com.habitat.companion.v4.core.domain.curbox.CurboxMode
import com.habitat.companion.v4.core.domain.curbox.RealTeethPolicy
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
import com.habitat.companion.v4.core.domain.model.HarmonyStyle
import com.habitat.companion.v4.core.domain.model.ModuleId
import com.habitat.companion.v4.core.domain.model.PageTransitionStyle
import com.habitat.companion.v4.core.domain.model.SpeechLanguageMode
import com.habitat.companion.v4.core.domain.model.TasksConflictWinner
import com.habitat.companion.v4.core.domain.model.ThemeRotationMode
import com.habitat.companion.v4.core.domain.proof.ProofStrictness
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val settings: Flow<AppSettings>

    suspend fun updateTheme(transform: (HabitatThemeConfig) -> HabitatThemeConfig)
    suspend fun updateSettings(transform: (AppSettings) -> AppSettings)

    suspend fun setBaseMode(mode: HabitatBaseMode) = updateTheme { it.copy(baseMode = mode) }
    suspend fun setColorScope(scope: HabitatColorScope) = updateTheme { it.copy(colorScope = scope) }
    suspend fun setPresetId(preset: HabitatPresetId) = updateTheme { it.copy(presetId = preset) }
    suspend fun setCornerStyle(style: HabitatCornerStyle) = updateTheme { it.copy(cornerStyle = style) }
    suspend fun setDensity(density: HabitatDensity) = updateTheme { it.copy(density = density) }
    suspend fun setFontPairing(pairing: HabitatFontPairing) = updateTheme { it.copy(fontPairing = pairing) }
    suspend fun setMotionScale(scale: Float) = updateTheme { it.copy(motionScale = scale) }
    suspend fun setSimpleMode(enabled: Boolean) = updateTheme { it.copy(simpleMode = enabled) }
    suspend fun setNavBarStyle(style: HabitatNavBarStyle) = updateTheme { it.copy(navBarStyle = style) }
    suspend fun setCelebrationStyle(style: CelebrationStyle) = updateTheme { it.copy(celebrationStyle = style) }
    suspend fun setHapticsEnabled(enabled: Boolean) = updateTheme { it.copy(hapticsEnabled = enabled) }
    suspend fun setPageTransitionStyle(style: PageTransitionStyle) = updateTheme { it.copy(pageTransitionStyle = style) }
    suspend fun setPassiveStatusMorphEnabled(enabled: Boolean) = updateTheme { it.copy(passiveStatusMorphEnabled = enabled) }
    suspend fun setCustomSeedHex(hex: String?) = updateTheme { it.copy(customSeedHex = hex?.trim()?.takeIf(String::isNotEmpty)) }
    suspend fun setHarmonyStyle(style: HarmonyStyle) = updateTheme { it.copy(harmonyStyle = style) }
    suspend fun setThemeLocked(locked: Boolean) = updateTheme { it.copy(themeLocked = locked) }
    suspend fun setThemeRotationMode(mode: ThemeRotationMode) = updateTheme { it.copy(themeRotationMode = mode) }
    suspend fun setAnimatedGradientEnabled(enabled: Boolean) = updateTheme { it.copy(cornerMeshEnabled = enabled, auroraEnabled = enabled) }
    suspend fun setGradientIntensity(intensity: Float) = updateTheme {
        val v = intensity.coerceIn(0f, 1f)
        it.copy(cornerMeshIntensity = v, auroraIntensity = (v * 0.85f).coerceIn(0f, 1f))
    }
    suspend fun setSmartChromeAutoHide(enabled: Boolean) = updateTheme { it.copy(smartChromeAutoHide = enabled) }
    suspend fun setEconomyMode(mode: EconomyMode) = updateSettings { it.copy(economyMode = mode) }
    suspend fun setPersonality(personality: HabitatPersonality) = updateSettings { it.copy(personality = personality) }
    suspend fun setOnboardingComplete(complete: Boolean) = updateSettings { it.copy(onboardingComplete = complete) }
    suspend fun setGeminiModelId(modelId: String) = updateSettings { it.copy(geminiModelId = modelId) }
    suspend fun setGeminiOcrHighDetail(enabled: Boolean) = updateSettings { it.copy(geminiOcrHighDetail = enabled) }
    suspend fun setGeminiRpdBudget(budget: Int) = updateSettings {
        it.copy(geminiRpdBudget = budget.coerceIn(com.habitat.companion.v4.core.domain.ai.GeminiQuotaState.MIN_RPD_BUDGET, com.habitat.companion.v4.core.domain.ai.GeminiQuotaState.MAX_RPD_BUDGET))
    }
    suspend fun setGeminiQuotaState(state: com.habitat.companion.v4.core.domain.ai.GeminiQuotaState) = updateSettings {
        it.copy(
            geminiUsedToday = state.usedToday,
            geminiRpdBudget = state.rpdBudget,
            geminiQuotaResetDatePt = state.lastResetDatePt,
            geminiQuotaExhausted429 = state.exhaustedUntilReset,
        )
    }
    suspend fun setGeminiLastPing(ok: Boolean?, summary: String) = updateSettings {
        it.copy(geminiLastPingOk = ok, geminiLastPingSummary = summary.take(180))
    }
    suspend fun setProofQuickMinutes(minutes: Int) = updateSettings { it.copy(proofQuickMinutes = minutes.coerceIn(0, 180)) }
    suspend fun setProofDeepMinutes(minutes: Int) = updateSettings { it.copy(proofDeepMinutes = minutes.coerceIn(0, 240)) }
    suspend fun setProofHeavyMinutes(minutes: Int) = updateSettings { it.copy(proofHeavyMinutes = minutes.coerceIn(0, 360)) }
    suspend fun setProofFailMinutes(minutes: Int) = updateSettings { it.copy(proofFailMinutes = minutes.coerceIn(0, 60)) }
    suspend fun setProofStrictness(strictness: ProofStrictness) = updateSettings { it.copy(proofStrictness = strictness) }
    suspend fun setProofVerificationEnabled(enabled: Boolean) = updateSettings { it.copy(proofVerificationEnabled = enabled) }
    suspend fun setModuleEnabled(moduleId: ModuleId, enabled: Boolean)
    suspend fun setSelectedCurboxPackage(packageName: String?) = updateSettings { it.copy(selectedCurboxPackage = packageName) }
    suspend fun setCurboxMode(mode: CurboxMode) = updateSettings { it.copy(curboxMode = mode) }
    suspend fun setBackupFocusGroupId(groupId: String?) = updateSettings { it.copy(backupFocusGroupId = groupId) }
    suspend fun setWatchedAppBlockerGroupId(groupId: String?) = updateSettings { it.copy(watchedAppBlockerGroupId = groupId) }
    suspend fun setRealTeethTransition(active: RealTeethPolicy, pending: RealTeethPolicy?, effectiveAtMs: Long) =
        updateSettings {
            it.copy(
                realTeethPolicy = active,
                pendingRealTeethPolicy = pending,
                pendingRealTeethEffectiveAtMs = effectiveAtMs,
            )
        }
    suspend fun setRolloverHour(hour: Int) = updateSettings { it.copy(rolloverHour = hour.coerceIn(0, 23)) }
    suspend fun setUsageToleranceMinutes(minutes: Int) = updateSettings { it.copy(usageToleranceMinutes = minutes.coerceIn(0, 30)) }
    suspend fun setEarlyRelockSnapFocusEnabled(enabled: Boolean) = updateSettings { it.copy(earlyRelockSnapFocusEnabled = enabled) }
    suspend fun setEarlyRelockFocusGroupId(groupId: String?) = updateSettings { it.copy(earlyRelockFocusGroupId = groupId) }
    suspend fun setCompanionHostEnabled(enabled: Boolean) = updateSettings { it.copy(companionHostEnabled = enabled) }
    suspend fun setAutoDndOnHardLock(enabled: Boolean) = updateSettings { it.copy(autoDndOnHardLock = enabled) }
    suspend fun setTamperNotificationsEnabled(enabled: Boolean) = updateSettings { it.copy(tamperNotificationsEnabled = enabled) }
    suspend fun setTasksOrgSyncEnabled(enabled: Boolean) = updateSettings { it.copy(tasksOrgSyncEnabled = enabled) }
    suspend fun setTasksSelectedProviders(providers: Set<String>) = updateSettings { it.copy(tasksSelectedProviders = providers) }
    suspend fun setTasksConflictWinner(winner: TasksConflictWinner) = updateSettings { it.copy(tasksConflictWinner = winner) }
    suspend fun setVoiceAiRefineEnabled(enabled: Boolean) = updateSettings { it.copy(voiceAiRefineEnabled = enabled) }
    suspend fun setSpeechLanguageMode(mode: SpeechLanguageMode) = updateSettings { it.copy(speechLanguageMode = mode) }
    suspend fun setSpeechAutoRestart(enabled: Boolean) = updateSettings { it.copy(speechAutoRestart = enabled) }
    suspend fun setDialCapMinutes(minutes: Int) = updateSettings { it.copy(dialCapMinutes = minutes.coerceIn(60, 120)) }
    suspend fun setDialTickStepMinutes(step: Int) = updateSettings { it.copy(dialTickStepMinutes = step.coerceIn(1, 15)) }
    suspend fun setSubtaskMicroPayoutEnabled(enabled: Boolean) = updateSettings { it.copy(subtaskMicroPayoutEnabled = enabled) }
    suspend fun setSubtaskMicroPayoutMinutes(minutes: Int) = updateSettings { it.copy(subtaskMicroPayoutMinutes = minutes.coerceIn(0, 15)) }
    suspend fun setCapLabsMinutes(minutes: Int) = updateSettings { it.copy(capLabsMinutes = minutes.coerceIn(10, 240)) }
    suspend fun setCapLecturesMinutes(minutes: Int) = updateSettings { it.copy(capLecturesMinutes = minutes.coerceIn(10, 240)) }
    suspend fun setCapTasksMinutes(minutes: Int) = updateSettings { it.copy(capTasksMinutes = minutes.coerceIn(10, 240)) }
    suspend fun setCapAnkiMinutes(minutes: Int) = updateSettings { it.copy(capAnkiMinutes = minutes.coerceIn(10, 240)) }
    suspend fun setCalendarEnabled(enabled: Boolean) = updateSettings { it.copy(calendarEnabled = enabled) }
    suspend fun setSelectedReadCalendarIds(ids: Set<Long>) = updateSettings { it.copy(selectedReadCalendarIds = ids) }
    suspend fun setDefaultWriteCalendarId(id: Long?) = updateSettings { it.copy(defaultWriteCalendarId = id) }
    suspend fun setFocusLogCalendarId(id: Long?) = updateSettings { it.copy(focusLogCalendarId = id) }
    suspend fun setTaskListCalendarRoutes(routes: Map<String, Long>) = updateSettings { it.copy(taskListCalendarRoutes = routes) }
    suspend fun setCalendarHorizonDays(days: Int) = updateSettings { it.copy(calendarHorizonDays = days) }
    suspend fun setShowAllDayEvents(show: Boolean) = updateSettings { it.copy(showAllDayEvents = show) }
    suspend fun setShowCalendarOnHome(show: Boolean) = updateSettings { it.copy(showCalendarOnHome = show) }
    suspend fun setAutoLogFocusSessionsToCalendar(enabled: Boolean) = updateSettings { it.copy(autoLogFocusSessionsToCalendar = enabled) }
    suspend fun setSelectedAppIconId(aliasId: String) = updateSettings { it.copy(selectedAppIconId = aliasId) }
    suspend fun dismissWrappedOccasion(key: String) = updateSettings { it.copy(dismissedWrappedKeys = it.dismissedWrappedKeys + key) }
    suspend fun replaceAll(settings: AppSettings)
}
