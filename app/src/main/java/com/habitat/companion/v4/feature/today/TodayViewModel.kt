package com.habitat.companion.v4.feature.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.habitat.companion.v4.core.domain.greeting.MidnightOilGreeting
import com.habitat.companion.v4.core.domain.model.ModuleSpec
import com.habitat.companion.v4.core.domain.repository.CurboxRepository
import com.habitat.companion.v4.core.domain.repository.MetaRepository
import com.habitat.companion.v4.core.domain.repository.SettingsRepository
import com.habitat.companion.v4.core.domain.repository.TimeBankRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar

class TodayViewModel(
    settingsRepository: SettingsRepository,
    private val metaRepository: MetaRepository,
    timeBankRepository: TimeBankRepository,
    curboxRepository: CurboxRepository,
) : ViewModel() {

    private val localInteraction = MutableStateFlow(LocalTodayInteraction())

    init {
        viewModelScope.launch {
            metaRepository.setValue(
                key = META_KEY_LAST_SLICE,
                value = "slice_1_curbox_timebank",
                updatedAtEpochMs = System.currentTimeMillis(),
            )
        }
    }

    val uiState: StateFlow<TodayUiState> = combine(
        settingsRepository.settings,
        metaRepository.observeValue(META_KEY_LAST_SLICE),
        timeBankRepository.summary,
        curboxRepository.snapshot,
        localInteraction,
    ) { settings, meta, bank, curbox, local ->
        val cal = Calendar.getInstance()
        val greeting = MidnightOilGreeting.forHourMinute(
            hourOfDay = cal.get(Calendar.HOUR_OF_DAY),
            minuteOfHour = cal.get(Calendar.MINUTE),
        )
        TodayUiState(
            settings = settings,
            greeting = greeting,
            timeBank = bank,
            curbox = curbox,
            lastOpenedMeta = meta,
            badgeTapCount = local.badgeTaps,
            secretReaction = local.reaction,
            celebrationTrigger = local.celebrationTrigger,
            selectedModule = local.selectedModule,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TodayUiState(),
    )

    fun onBadgeTapped() {
        localInteraction.update { current ->
            val nextTaps = current.badgeTaps + 1
            if (nextTaps >= 5) {
                val idx = current.reactionIndex % DEADPAN_REACTIONS.size
                current.copy(
                    badgeTaps = 0,
                    reactionIndex = idx + 1,
                    reaction = DEADPAN_REACTIONS[idx],
                    celebrationTrigger = current.celebrationTrigger + 1,
                )
            } else {
                current.copy(badgeTaps = nextTaps)
            }
        }
    }

    fun onCelebrationFinished() = localInteraction.update { it.copy(celebrationTrigger = 0) }
    fun onModuleSelected(spec: ModuleSpec) = localInteraction.update { it.copy(selectedModule = spec) }
    fun onDismissModuleSheet() = localInteraction.update { it.copy(selectedModule = null) }

    private data class LocalTodayInteraction(
        val badgeTaps: Int = 0,
        val reactionIndex: Int = 0,
        val reaction: String? = null,
        val celebrationTrigger: Int = 0,
        val selectedModule: ModuleSpec? = null,
    )

    companion object {
        private const val META_KEY_LAST_SLICE = "active_slice_marker"
        private val DEADPAN_REACTIONS = listOf(
            "Cosmetic confetti only. Zero free Time Bank minutes awarded.",
            "Five taps logged. Productivity unchanged. Good dedication though.",
            "The mascot acknowledges you. Back to work whenever you are ready.",
            "No cheat codes live inside this badge. Nice try.",
        )

        fun factory(
            settingsRepository: SettingsRepository,
            metaRepository: MetaRepository,
            timeBankRepository: TimeBankRepository,
            curboxRepository: CurboxRepository,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                TodayViewModel(settingsRepository, metaRepository, timeBankRepository, curboxRepository) as T
        }
    }
}
