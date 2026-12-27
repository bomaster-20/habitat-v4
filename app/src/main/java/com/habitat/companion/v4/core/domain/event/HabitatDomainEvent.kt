package com.habitat.companion.v4.core.domain.event

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/** Cross-feature real-time domain sync events (zero cross-feature imports). */
sealed interface HabitatDomainEvent {
    val atEpochMs: Long

    data class TaskCompleted(val taskId: String, val title: String, val isFrog: Boolean, override val atEpochMs: Long) : HabitatDomainEvent
    data class TaskScheduled(val taskId: String, val calendarId: Long, val eventId: Long, val startMs: Long, val endMs: Long, override val atEpochMs: Long) : HabitatDomainEvent
    data class FocusFinished(val durationMinutes: Int, val label: String, val startedAtMs: Long, override val atEpochMs: Long) : HabitatDomainEvent
    data class ProofPassed(val proofId: String, val awardedMinutes: Int, override val atEpochMs: Long) : HabitatDomainEvent
    data class CalendarChanged(val reason: String, override val atEpochMs: Long) : HabitatDomainEvent
    data class SettingChanged(val key: String, override val atEpochMs: Long) : HabitatDomainEvent
    data class IconChanged(val aliasId: String, override val atEpochMs: Long) : HabitatDomainEvent
}

class HabitatDomainEventBus {
    private val _events = MutableSharedFlow<HabitatDomainEvent>(extraBufferCapacity = 32)
    val events: SharedFlow<HabitatDomainEvent> = _events.asSharedFlow()

    fun emit(event: HabitatDomainEvent) {
        _events.tryEmit(event)
    }
}
