package com.habitat.companion.v4.core.domain.model

import com.habitat.companion.v4.core.domain.copy.HabitatPersonality
import com.habitat.companion.v4.core.domain.curbox.CurboxMode
import com.habitat.companion.v4.core.domain.curbox.RealTeethPolicy
import com.habitat.companion.v4.core.domain.proof.ProofPayoutConfig
import com.habitat.companion.v4.core.domain.proof.ProofStrictness
import kotlinx.serialization.Serializable

@Serializable
enum class EconomyMode(val label: String, val summary: String) {
    EXAM_BOTTLENECK("Exam", "Stricter earn rate, higher proof bar, tiny protected drips."),
    NORMAL("Normal", "Balanced earn/spend rules for regular weeks."),
    POST_EXAM_RELEASE("Release", "Looser recovery buffer after heavy exam blocks."),
}

@Serializable
enum class HabitatWeekday(val shortLabel: String) {
    MONDAY("Mon"),
    TUESDAY("Tue"),
    WEDNESDAY("Wed"),
    THURSDAY("Thu"),
    FRIDAY("Fri"),
    SATURDAY("Sat"),
    SUNDAY("Sun"),
}

@Serializable
enum class TasksConflictWinner(val label: String) {
    NEWER_TIMESTAMP("Newer wins"),
    TASKS_ORG("Tasks.org wins"),
    HABITAT("Habitat wins"),
}

@Serializable
enum class SpeechLanguageMode(val label: String, val bcp47: String?) {
    AUTO("Auto", null),
    ENGLISH("EN", "en-US"),
    ARABIC("AR", "ar-EG"),
}

data class AppSettings(
    val themeConfig: HabitatThemeConfig = HabitatThemeConfig(),
    val economyMode: EconomyMode = EconomyMode.NORMAL,
    val personality: HabitatPersonality = HabitatPersonality.PLAYFUL_BUM_TIME,
    val weekendDays: Set<HabitatWeekday> = DEFAULT_WEEKEND_DAYS,
    val onboardingComplete: Boolean = false,
    val geminiModelId: String = DEFAULT_GEMINI_MODEL,
    val geminiOcrHighDetail: Boolean = false,
    val geminiRpdBudget: Int = DEFAULT_GEMINI_RPD_BUDGET,
    val geminiUsedToday: Int = 0,
    val geminiQuotaResetDatePt: String = "",
    val geminiQuotaExhausted429: Boolean = false,
    val geminiLastPingOk: Boolean? = null,
    val geminiLastPingSummary: String = "",
    val proofQuickMinutes: Int = ProofPayoutConfig.DEFAULT_QUICK_MINUTES,
    val proofDeepMinutes: Int = ProofPayoutConfig.DEFAULT_DEEP_MINUTES,
    val proofHeavyMinutes: Int = ProofPayoutConfig.DEFAULT_HEAVY_MINUTES,
    val proofFailMinutes: Int = ProofPayoutConfig.DEFAULT_FAIL_MINUTES,
    val proofStrictness: ProofStrictness = ProofStrictness.STRICT,
    val proofVerificationEnabled: Boolean = true,
    val selectedCurboxPackage: String? = null,
    val curboxUnlockConditionId: String = DEFAULT_UNLOCK_CONDITION_ID,
    val curboxMode: CurboxMode = CurboxMode.UNLOCK_PROVIDER,
    val realTeethPolicy: RealTeethPolicy = RealTeethPolicy.STRICT,
    val pendingRealTeethPolicy: RealTeethPolicy? = null,
    val pendingRealTeethEffectiveAtMs: Long = 0L,
    val rolloverHour: Int = DEFAULT_ROLLOVER_HOUR,
    val usageToleranceMinutes: Int = DEFAULT_USAGE_TOLERANCE_MINUTES,
    val backupFocusGroupId: String? = null,
    val watchedAppBlockerGroupId: String? = null,
    val earlyRelockSnapFocusEnabled: Boolean = false,
    val earlyRelockFocusGroupId: String? = null,
    val companionHostEnabled: Boolean = false,
    val autoDndOnHardLock: Boolean = false,
    val tamperNotificationsEnabled: Boolean = false,
    val tasksOrgSyncEnabled: Boolean = false,
    val tasksSelectedProviders: Set<String> = emptySet(),
    val tasksConflictWinner: TasksConflictWinner = TasksConflictWinner.NEWER_TIMESTAMP,
    val voiceAiRefineEnabled: Boolean = true,
    val speechLanguageMode: SpeechLanguageMode = SpeechLanguageMode.AUTO,
    val speechAutoRestart: Boolean = true,
    val dialCapMinutes: Int = DEFAULT_DIAL_CAP_MINUTES,
    val dialTickStepMinutes: Int = DEFAULT_DIAL_TICK_STEP,
    val subtaskMicroPayoutEnabled: Boolean = false,
    val subtaskMicroPayoutMinutes: Int = DEFAULT_SUBTASK_MICRO_PAYOUT_MINUTES,
    val capLabsMinutes: Int = DEFAULT_CAP_LABS_MINUTES,
    val capLecturesMinutes: Int = DEFAULT_CAP_LECTURES_MINUTES,
    val capTasksMinutes: Int = DEFAULT_CAP_TASKS_MINUTES,
    val capAnkiMinutes: Int = DEFAULT_CAP_ANKI_MINUTES,
    val enabledModules: Set<ModuleId> = ModuleRegistry.defaultEnabledIds(),
    val calendarEnabled: Boolean = true,
    val selectedReadCalendarIds: Set<Long> = emptySet(),
    val defaultWriteCalendarId: Long? = null,
    val focusLogCalendarId: Long? = null,
    val taskListCalendarRoutes: Map<String, Long> = emptyMap(),
    val calendarHorizonDays: Int = DEFAULT_CALENDAR_HORIZON_DAYS,
    val showAllDayEvents: Boolean = true,
    val showCalendarOnHome: Boolean = true,
    val autoLogFocusSessionsToCalendar: Boolean = false,
    val selectedAppIconId: String = DEFAULT_APP_ICON_ID,
    val dismissedWrappedKeys: Set<String> = emptySet(),
) {
    val proofPayoutConfig: ProofPayoutConfig
        get() = ProofPayoutConfig(
            quickMinutes = proofQuickMinutes,
            deepMinutes = proofDeepMinutes,
            heavyMinutes = proofHeavyMinutes,
            failMinutes = proofFailMinutes,
        )

    companion object {
        const val DEFAULT_GEMINI_MODEL = "gemini-3.5-flash-lite"
        const val DEFAULT_GEMINI_RPD_BUDGET = 20
        const val DEFAULT_UNLOCK_CONDITION_ID = "habitat_timebank_v1"
        const val DEFAULT_ROLLOVER_HOUR = 4
        const val DEFAULT_USAGE_TOLERANCE_MINUTES = 2
        const val DEFAULT_SUBTASK_MICRO_PAYOUT_MINUTES = 1
        const val DEFAULT_CAP_LABS_MINUTES = 60
        const val DEFAULT_CAP_LECTURES_MINUTES = 60
        const val DEFAULT_CAP_TASKS_MINUTES = 45
        const val DEFAULT_CAP_ANKI_MINUTES = 45
        const val DEFAULT_DIAL_CAP_MINUTES = 90
        const val DEFAULT_DIAL_TICK_STEP = 5
        const val DEFAULT_CALENDAR_HORIZON_DAYS = 7
        const val DEFAULT_APP_ICON_ID = "H_MATRIX"
        val SUPPORTED_CALENDAR_HORIZONS: List<Int> = listOf(1, 3, 7, 14)
        val DEFAULT_WEEKEND_DAYS: Set<HabitatWeekday> =
            setOf(HabitatWeekday.FRIDAY, HabitatWeekday.SATURDAY)
    }
}
