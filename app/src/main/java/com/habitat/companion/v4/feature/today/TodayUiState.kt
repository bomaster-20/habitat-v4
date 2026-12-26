package com.habitat.companion.v4.feature.today

import com.habitat.companion.v4.core.domain.greeting.GreetingCopy
import com.habitat.companion.v4.core.domain.model.AppSettings
import com.habitat.companion.v4.core.domain.model.ModuleSpec
import com.habitat.companion.v4.core.domain.repository.CurboxSnapshot
import com.habitat.companion.v4.core.domain.tasks.TaskItem
import com.habitat.companion.v4.core.domain.timebank.TimeBankSummary

data class TodayUiState(
    val settings: AppSettings = AppSettings(),
    val greeting: GreetingCopy = GreetingCopy(
        headline = "Good morning.",
        subtext = "Calm slate. Time Bank, Curbox Option C, Proofs & Tasks live.",
        isMidnightOil = false,
    ),
    val timeBank: TimeBankSummary = TimeBankSummary(),
    val curbox: CurboxSnapshot = CurboxSnapshot(),
    val savedProofCount: Int = 0,
    val pendingProofCount: Int = 0,
    val upNextTasks: List<TaskItem> = emptyList(),
    val activeTaskCount: Int = 0,
    val lastOpenedMeta: String? = null,
    val badgeTapCount: Int = 0,
    val secretReaction: String? = null,
    val celebrationTrigger: Int = 0,
    val selectedModule: ModuleSpec? = null,
)
