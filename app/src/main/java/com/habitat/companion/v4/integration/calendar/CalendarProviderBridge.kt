package com.habitat.companion.v4.integration.calendar

import android.Manifest
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import com.habitat.companion.v4.core.domain.calendar.CalendarAccountInfo
import com.habitat.companion.v4.core.domain.calendar.CalendarAgendaFormatter
import com.habitat.companion.v4.core.domain.calendar.CalendarEventDraft
import com.habitat.companion.v4.core.domain.calendar.CalendarEventInstance
import com.habitat.companion.v4.core.domain.util.HabitatResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneOffset
import java.util.TimeZone

/**
 * Real Android CalendarContract write bridge + debounced observer delegating reads to CalendarProviderQueries.
 * All-day events strictly use UTC midnight + EVENT_TIMEZONE="UTC"; timed events set DTEND only (never DURATION).
 */
class CalendarProviderBridge(private val context: Context) {

    private val queries = CalendarProviderQueries(context)

    fun hasReadPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    fun hasWritePermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALENDAR) == PackageManager.PERMISSION_GRANTED

    @OptIn(kotlinx.coroutines.FlowPreview::class)
    fun observeChanges(): Flow<Long> = callbackFlow {
        if (!hasReadPermission()) {
            trySend(0L)
            awaitClose { }
            return@callbackFlow
        }
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                trySend(System.nanoTime())
            }
        }
        val registered = runCatching {
            context.contentResolver.registerContentObserver(CalendarContract.Events.CONTENT_URI, true, observer)
        }.isSuccess
        awaitClose {
            if (registered) runCatching { context.contentResolver.unregisterContentObserver(observer) }
        }
    }.conflate().debounce(500L)

    suspend fun loadCalendars(): HabitatResult<List<CalendarAccountInfo>> =
        if (!hasReadPermission()) HabitatResult.PermissionMissing(listOf(Manifest.permission.READ_CALENDAR), "Calendar read permission not granted.")
        else queries.loadCalendars()

    suspend fun loadInstances(
        startEpochMs: Long,
        endEpochMs: Long,
        selectedCalendarIds: Set<Long>,
    ): HabitatResult<List<CalendarEventInstance>> =
        if (!hasReadPermission()) HabitatResult.PermissionMissing(listOf(Manifest.permission.READ_CALENDAR), "Calendar read permission not granted.")
        else queries.loadInstances(startEpochMs, endEpochMs, selectedCalendarIds)

    suspend fun findEventById(eventId: Long): HabitatResult<CalendarEventInstance?> =
        if (!hasReadPermission()) HabitatResult.PermissionMissing(listOf(Manifest.permission.READ_CALENDAR), "Calendar read permission not granted.")
        else queries.findEventById(eventId, hasWritePermission())

    suspend fun createEvent(draft: CalendarEventDraft): HabitatResult<CalendarEventInstance> = withContext(Dispatchers.IO) {
        if (!hasWritePermission()) {
            return@withContext HabitatResult.PermissionMissing(listOf(Manifest.permission.WRITE_CALENDAR), "Calendar write permission not granted.")
        }
        val (safeStart, safeEnd) = normalizeRange(draft)
        try {
            val uri = context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, buildValues(draft, safeStart, safeEnd))
                ?: return@withContext HabitatResult.ProviderUnavailable("CalendarContract", "Calendar provider returned null URI.")
            val eventId = ContentUris.parseId(uri)
            draft.reminderMinutes?.takeIf { it >= 0 }?.let { insertReminder(eventId, it) }
            HabitatResult.Ok(draft.toInstance(eventId, "new", safeStart, safeEnd))
        } catch (se: SecurityException) {
            HabitatResult.PermissionMissing(listOf(Manifest.permission.WRITE_CALENDAR), "Calendar write denied by OS.")
        } catch (t: Throwable) {
            HabitatResult.IoFailure("Create event failed.", t.message ?: t.javaClass.simpleName)
        }
    }

    suspend fun updateEvent(draft: CalendarEventDraft): HabitatResult<CalendarEventInstance> = withContext(Dispatchers.IO) {
        if (!hasWritePermission()) {
            return@withContext HabitatResult.PermissionMissing(listOf(Manifest.permission.WRITE_CALENDAR), "Calendar write permission not granted.")
        }
        val eventId = draft.existingEventId ?: return@withContext createEvent(draft)
        val (safeStart, safeEnd) = normalizeRange(draft)
        try {
            val uri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId)
            val rows = context.contentResolver.update(uri, buildValues(draft, safeStart, safeEnd), null, null)
            if (rows <= 0) {
                return@withContext HabitatResult.ReadOnlyTarget("event#$eventId", "Event could not be updated (not found or read-only).")
            }
            draft.reminderMinutes?.takeIf { it >= 0 }?.let { mins ->
                context.contentResolver.delete(
                    CalendarContract.Reminders.CONTENT_URI,
                    "${CalendarContract.Reminders.EVENT_ID} = ?",
                    arrayOf(eventId.toString()),
                )
                insertReminder(eventId, mins)
            }
            HabitatResult.Ok(draft.toInstance(eventId, "upd", safeStart, safeEnd))
        } catch (se: SecurityException) {
            HabitatResult.PermissionMissing(listOf(Manifest.permission.WRITE_CALENDAR), "Calendar write denied by OS.")
        } catch (t: Throwable) {
            HabitatResult.IoFailure("Update event failed.", t.message ?: t.javaClass.simpleName)
        }
    }

    suspend fun deleteEvent(eventId: Long): HabitatResult<Unit> = withContext(Dispatchers.IO) {
        if (!hasWritePermission()) {
            return@withContext HabitatResult.PermissionMissing(listOf(Manifest.permission.WRITE_CALENDAR), "Calendar write permission not granted.")
        }
        try {
            val uri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId)
            val rows = context.contentResolver.delete(uri, null, null)
            if (rows <= 0) HabitatResult.ReadOnlyTarget("event#$eventId", "Event not found or already deleted.")
            else HabitatResult.Ok(Unit)
        } catch (se: SecurityException) {
            HabitatResult.PermissionMissing(listOf(Manifest.permission.WRITE_CALENDAR), "Calendar delete denied by OS.")
        } catch (t: Throwable) {
            HabitatResult.IoFailure("Delete event failed.", t.message ?: t.javaClass.simpleName)
        }
    }

    private fun normalizeRange(draft: CalendarEventDraft): Pair<Long, Long> = if (draft.isAllDay) {
        val day = Instant.ofEpochMilli(draft.startEpochMs).atZone(ZoneOffset.UTC).toLocalDate()
        CalendarAgendaFormatter.normalizeAllDayRange(day, 1)
    } else {
        CalendarAgendaFormatter.safeTimedRange(draft.startEpochMs, draft.endEpochMs)
    }

    private fun buildValues(draft: CalendarEventDraft, safeStart: Long, safeEnd: Long) = ContentValues().apply {
        put(CalendarContract.Events.CALENDAR_ID, draft.calendarId)
        put(CalendarContract.Events.TITLE, draft.title.trim().ifBlank { "Habitat Event" })
        put(CalendarContract.Events.DESCRIPTION, draft.description.trim())
        put(CalendarContract.Events.EVENT_LOCATION, draft.location.trim())
        put(CalendarContract.Events.DTSTART, safeStart)
        put(CalendarContract.Events.DTEND, safeEnd)
        put(CalendarContract.Events.ALL_DAY, if (draft.isAllDay) 1 else 0)
        put(CalendarContract.Events.EVENT_TIMEZONE, if (draft.isAllDay) "UTC" else TimeZone.getDefault().id)
    }

    private fun CalendarEventDraft.toInstance(eventId: Long, tag: String, start: Long, end: Long) = CalendarEventInstance(
        instanceKey = "${eventId}_${tag}_$start",
        eventId = eventId,
        calendarId = calendarId,
        calendarName = "",
        title = title.trim().ifBlank { "Habitat Event" },
        description = description.trim(),
        location = location.trim(),
        startEpochMs = start,
        endEpochMs = end,
        isAllDay = isAllDay,
        isWritable = true,
        linkedEntityType = linkedEntityType,
        linkedEntityId = linkedEntityId,
    )

    private fun insertReminder(eventId: Long, minutes: Int) {
        val values = ContentValues().apply {
            put(CalendarContract.Reminders.EVENT_ID, eventId)
            put(CalendarContract.Reminders.MINUTES, minutes)
            put(CalendarContract.Reminders.METHOD, CalendarContract.Reminders.METHOD_ALERT)
        }
        context.contentResolver.insert(CalendarContract.Reminders.CONTENT_URI, values)
    }
}
