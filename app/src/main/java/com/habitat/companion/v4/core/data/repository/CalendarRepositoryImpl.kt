package com.habitat.companion.v4.core.data.repository

import com.habitat.companion.v4.core.data.db.calendar.CalendarEventLinkDao
import com.habitat.companion.v4.core.data.db.calendar.CalendarEventLinkEntity
import com.habitat.companion.v4.core.domain.calendar.CalendarAccountInfo
import com.habitat.companion.v4.core.domain.calendar.CalendarAgendaFormatter
import com.habitat.companion.v4.core.domain.calendar.CalendarEventDraft
import com.habitat.companion.v4.core.domain.calendar.CalendarEventInstance
import com.habitat.companion.v4.core.domain.calendar.CalendarEventLink
import com.habitat.companion.v4.core.domain.event.HabitatDomainEvent
import com.habitat.companion.v4.core.domain.event.HabitatDomainEventBus
import com.habitat.companion.v4.core.domain.repository.CalendarRepository
import com.habitat.companion.v4.core.domain.time.HabitatClock
import com.habitat.companion.v4.core.domain.util.HabitatResult
import com.habitat.companion.v4.integration.calendar.CalendarProviderBridge
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge

/** Real CalendarRepository coordinating CalendarProviderBridge, Room calendar_event_links, and HabitatDomainEventBus. */
class CalendarRepositoryImpl(
    private val bridge: CalendarProviderBridge,
    private val linkDao: CalendarEventLinkDao,
    private val eventBus: HabitatDomainEventBus,
    private val clock: HabitatClock,
) : CalendarRepository {

    private val localRevision = MutableStateFlow(0L)

    override val links: Flow<List<CalendarEventLink>> = linkDao.observeAll().map { rows ->
        rows.map { it.toDomain() }
    }

    override val revision: Flow<Long> = merge(localRevision, bridge.observeChanges())

    override fun hasReadPermission(): Boolean = bridge.hasReadPermission()
    override fun hasWritePermission(): Boolean = bridge.hasWritePermission()

    override suspend fun loadCalendars(): HabitatResult<List<CalendarAccountInfo>> = bridge.loadCalendars()

    override suspend fun loadInstances(
        startEpochMs: Long,
        endEpochMs: Long,
        selectedCalendarIds: Set<Long>,
    ): HabitatResult<List<CalendarEventInstance>> {
        val loaded = bridge.loadInstances(startEpochMs, endEpochMs, selectedCalendarIds)
        if (loaded !is HabitatResult.Ok) return loaded
        val linksByEvent = mutableMapOf<Long, CalendarEventLinkEntity>()
        loaded.value.forEach { ev ->
            if (!linksByEvent.containsKey(ev.eventId)) {
                linkDao.findByEventId(ev.eventId)?.let { linksByEvent[ev.eventId] = it }
            }
        }
        val merged = loaded.value.map { ev ->
            val link = linksByEvent[ev.eventId]
            if (link != null) ev.copy(linkedEntityType = link.entityType, linkedEntityId = link.entityId) else ev
        }
        return HabitatResult.Ok(merged)
    }

    override suspend fun createEvent(draft: CalendarEventDraft): HabitatResult<CalendarEventInstance> {
        val created = bridge.createEvent(draft)
        if (created is HabitatResult.Ok) {
            val ev = created.value
            val now = clock.wallNowMs()
            if (!draft.linkedEntityType.isNullOrBlank() && !draft.linkedEntityId.isNullOrBlank()) {
                val link = CalendarEventLinkEntity(
                    linkId = "${draft.linkedEntityType}_${draft.linkedEntityId}",
                    entityType = draft.linkedEntityType,
                    entityId = draft.linkedEntityId,
                    calendarId = ev.calendarId,
                    eventId = ev.eventId,
                    lastScheduledStartMs = ev.startEpochMs,
                    lastScheduledEndMs = ev.endEpochMs,
                    lastHash = CalendarAgendaFormatter.linkHash(ev.title, ev.startEpochMs, ev.endEpochMs, ev.isAllDay),
                    updatedAtMs = now,
                )
                linkDao.upsert(link)
                if (draft.linkedEntityType == CalendarAgendaFormatter.ENTITY_TASK) {
                    eventBus.emit(
                        HabitatDomainEvent.TaskScheduled(
                            taskId = draft.linkedEntityId,
                            calendarId = ev.calendarId,
                            eventId = ev.eventId,
                            startMs = ev.startEpochMs,
                            endMs = ev.endEpochMs,
                            atEpochMs = now,
                        ),
                    )
                }
            }
            notifyChanged()
            eventBus.emit(HabitatDomainEvent.CalendarChanged("created", now))
        }
        return created
    }

    override suspend fun updateEvent(draft: CalendarEventDraft): HabitatResult<CalendarEventInstance> {
        val updated = bridge.updateEvent(draft)
        if (updated is HabitatResult.Ok) {
            val ev = updated.value
            val now = clock.wallNowMs()
            if (!draft.linkedEntityType.isNullOrBlank() && !draft.linkedEntityId.isNullOrBlank()) {
                linkDao.upsert(
                    CalendarEventLinkEntity(
                        linkId = "${draft.linkedEntityType}_${draft.linkedEntityId}",
                        entityType = draft.linkedEntityType,
                        entityId = draft.linkedEntityId,
                        calendarId = ev.calendarId,
                        eventId = ev.eventId,
                        lastScheduledStartMs = ev.startEpochMs,
                        lastScheduledEndMs = ev.endEpochMs,
                        lastHash = CalendarAgendaFormatter.linkHash(ev.title, ev.startEpochMs, ev.endEpochMs, ev.isAllDay),
                        updatedAtMs = now,
                    ),
                )
            }
            notifyChanged()
            eventBus.emit(HabitatDomainEvent.CalendarChanged("updated", now))
        }
        return updated
    }

    override suspend fun deleteEvent(
        eventId: Long,
        calendarId: Long,
        linkedEntityKey: Pair<String, String>?,
    ): HabitatResult<Unit> {
        val deleted = bridge.deleteEvent(eventId)
        if (deleted is HabitatResult.Ok) {
            if (linkedEntityKey != null) {
                linkDao.deleteByEntity(linkedEntityKey.first, linkedEntityKey.second)
            } else {
                linkDao.deleteByEventId(eventId)
            }
            notifyChanged()
            eventBus.emit(HabitatDomainEvent.CalendarChanged("deleted", clock.wallNowMs()))
        }
        return deleted
    }

    override suspend fun linkForEntity(entityType: String, entityId: String): CalendarEventLink? =
        linkDao.findByEntity(entityType, entityId)?.toDomain()

    override suspend fun findEventById(eventId: Long): HabitatResult<CalendarEventInstance?> =
        bridge.findEventById(eventId)

    override fun notifyChanged() {
        localRevision.value = clock.wallNowMs()
    }

    private fun CalendarEventLinkEntity.toDomain() = CalendarEventLink(
        linkId = linkId,
        entityType = entityType,
        entityId = entityId,
        calendarId = calendarId,
        eventId = eventId,
        lastScheduledStartMs = lastScheduledStartMs,
        lastScheduledEndMs = lastScheduledEndMs,
        lastHash = lastHash,
        updatedAtMs = updatedAtMs,
    )
}
