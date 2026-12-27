package com.habitat.companion.v4.feature.wrapped

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.habitat.companion.v4.core.domain.repository.ProofRepository
import com.habitat.companion.v4.core.domain.repository.SettingsRepository
import com.habitat.companion.v4.core.domain.repository.TimeBankRepository
import com.habitat.companion.v4.core.domain.time.FakeClock
import com.habitat.companion.v4.core.domain.time.HabitatClock
import com.habitat.companion.v4.core.domain.wrapped.WrappedPeriod
import com.habitat.companion.v4.core.domain.wrapped.WrappedRecap
import com.habitat.companion.v4.core.domain.wrapped.WrappedRecapBuilder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class WrappedUiState(
    val period: WrappedPeriod = WrappedPeriod.WEEKLY,
    val recap: WrappedRecap = WrappedRecapBuilder.build(
        period = WrappedPeriod.WEEKLY,
        proofs = emptyList(),
        entries = emptyList(),
        weekendDays = emptySet(),
        nowEpochMs = 0L,
    ),
)

class WrappedViewModel(
    settingsRepository: SettingsRepository,
    proofRepository: ProofRepository,
    timeBankRepository: TimeBankRepository,
    private val clock: HabitatClock = FakeClock(),
) : ViewModel() {

    private val selectedPeriod = MutableStateFlow(WrappedPeriod.WEEKLY)

    val uiState: StateFlow<WrappedUiState> = combine(
        selectedPeriod,
        settingsRepository.settings,
        proofRepository.proofs,
        timeBankRepository.allEntries,
    ) { period, settings, proofs, entries ->
        WrappedUiState(
            period = period,
            recap = WrappedRecapBuilder.build(
                period = period,
                proofs = proofs,
                entries = entries,
                weekendDays = settings.weekendDays,
                celebrationStyle = settings.themeConfig.celebrationStyle,
                nowEpochMs = clock.wallNowMs(),
            ),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = WrappedUiState(),
    )

    fun selectPeriod(period: WrappedPeriod) {
        selectedPeriod.value = period
    }

    companion object {
        fun factory(
            settingsRepository: SettingsRepository,
            proofRepository: ProofRepository,
            timeBankRepository: TimeBankRepository,
            clock: HabitatClock = FakeClock(),
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                WrappedViewModel(settingsRepository, proofRepository, timeBankRepository, clock) as T
        }
    }
}
