package com.habitat.companion.v4.core.domain.model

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

data class AppSettings(
    val themeConfig: HabitatThemeConfig = HabitatThemeConfig(),
    val economyMode: EconomyMode = EconomyMode.NORMAL,
    val weekendDays: Set<HabitatWeekday> = DEFAULT_WEEKEND_DAYS,
    val onboardingComplete: Boolean = false,
    val geminiModelId: String = DEFAULT_GEMINI_MODEL,
    val selectedCurboxPackage: String? = null,
    val curboxUnlockConditionId: String = DEFAULT_UNLOCK_CONDITION_ID,
    val earlyRelockSnapFocusEnabled: Boolean = false,
    val earlyRelockFocusGroupId: String? = null,
    val companionHostEnabled: Boolean = false,
    val autoDndOnHardLock: Boolean = false,
    val tamperNotificationsEnabled: Boolean = false,
    val enabledModules: Set<ModuleId> = ModuleRegistry.defaultEnabledIds(),
) {
    companion object {
        const val DEFAULT_GEMINI_MODEL = "gemini-3.5-flash-lite"
        const val DEFAULT_UNLOCK_CONDITION_ID = "habitat_timebank_v1"
        val DEFAULT_WEEKEND_DAYS: Set<HabitatWeekday> =
            setOf(HabitatWeekday.FRIDAY, HabitatWeekday.SATURDAY)
    }
}
