package com.habitat.companion.v4.feature.today

import com.habitat.companion.v4.core.domain.greeting.GreetingCopy
import com.habitat.companion.v4.core.domain.model.AppSettings
import com.habitat.companion.v4.core.domain.repository.CurboxSnapshot
import com.habitat.companion.v4.core.domain.tasks.TaskItem
import com.habitat.companion.v4.core.domain.timebank.TimeBankSummary
import com.habitat.companion.v4.core.domain.wrapped.WrappedOccasion

data class TodayUiState(
    val settings: AppSettings = AppSettings(),
    val greeting: GreetingCopy = GreetingCopy(
        headline = "Good morning.",
        subtext = "Earn Bum Time, lock in with Curbox Option C, verify with Gemini.",
        isMidnightOil = false,
    ),
    val timeBank: TimeBankSummary = TimeBankSummary(),
    val curbox: CurboxSnapshot = CurboxSnapshot(),
    val selectedFocusGroupId: String? = null,
    val savedProofCount: Int = 0,
    val pendingProofCount: Int = 0,
    val frogTask: TaskItem? = null,
    val upNextTasks: List<TaskItem> = emptyList(),
    val activeTaskCount: Int = 0,
    val activeWrappedOccasion: WrappedOccasion? = null,
    val badgeTapCount: Int = 0,
    val secretReaction: String? = null,
    val feedbackMessage: String? = null,
    val celebrationTrigger: Int = 0,
)
