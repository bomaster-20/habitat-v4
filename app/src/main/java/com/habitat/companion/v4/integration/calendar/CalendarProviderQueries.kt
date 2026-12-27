package com.habitat.companion.v4.integration.calendar

import android.content.ContentUris
import android.content.Context
import android.provider.CalendarContract
import com.habitat.companion.v4.core.domain.calendar.CalendarAccountInfo
import com.habitat.companion.v4.core.domain.calendar.CalendarEventInstance
import com.habitat.companion.v4.core.domain.util.HabitatResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Explicit-projection read queries for Android CalendarContract (zero projection=null, zero silent catches). */
internal class CalendarProviderQueries(private val context: Context) {

    private val calendarProjection = arrayOf(
        CalendarContract.Calendars._ID,
        CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
        CalendarContract.Calendars.ACCOUNT_NAME,
        CalendarContract.Calendars.ACCOUNT_TYPE,
        CalendarContract.Calendars.CALENDAR_COLOR,
        CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL,
        CalendarContract.Calendars.VISIBLE,
    )

    private val instanceProjection = arrayOf(
        CalendarContract.Instances._ID,
        CalendarContract.Instances.EVENT_ID,
        CalendarContract.Instances.CALENDAR_ID,
        CalendarContract.Instances.CALENDAR_DISPLAY_NAME,
        CalendarContract.Instances.TITLE,
        CalendarContract.Instances.DESCRIPTION,
        CalendarContract.Instances.EVENT_LOCATION,
        CalendarContract.Instances.BEGIN,
        CalendarContract.Instances.END,
        CalendarContract.Instances.ALL_DAY,
        CalendarContract.Instances.CALENDAR_ACCESS_LEVEL,
        CalendarContract.Instances.RRULE,
        CalendarContract.Instances.DISPLAY_COLOR,
    )

    private val eventProjection = arrayOf(
        CalendarContract.Events._ID,
        CalendarContract.Events.CALENDAR_ID,
        CalendarContract.Events.TITLE,
        CalendarContract.Events.DESCRIPTION,
        CalendarContract.Events.EVENT_LOCATION,
        CalendarContract.Events.DTSTART,
        CalendarContract.Events.DTEND,
        CalendarContract.Events.ALL_DAY,
        CalendarContract.Events.RRULE,
        CalendarContract.Events.DISPLAY_COLOR,
    )

    suspend fun loadCalendars(): HabitatResult<List<CalendarAccountInfo>> = withContext(Dispatchers.IO) {
        try {
            val result = mutableListOf<CalendarAccountInfo>()
            context.contentResolver.query(
                CalendarContract.Calendars.CONTENT_URI,
                calendarProjection,
                null,
                null,
                "${CalendarContract.Calendars.CALENDAR_DISPLAY_NAME} ASC",
            )?.use { c ->
                while (c.moveToNext()) {
                    val id = c.getLong(0)
                    result += CalendarAccountInfo(
                        id = id,
                        displayName = c.getString(1).orEmpty().ifBlank { "Calendar #$id" },
                        accountName = c.getString(2).orEmpty(),
                        accountType = c.getString(3).orEmpty(),
                        colorArgb = c.getInt(4),
                        accessLevel = c.getInt(5),
                        isVisible = c.getInt(6) != 0,
                    )
                }
            }
            HabitatResult.Ok(result)
        } catch (se: SecurityException) {
            HabitatResult.PermissionMissing(listOf(android.Manifest.permission.READ_CALENDAR), "Calendar read denied by OS.")
        } catch (t: Throwable) {
            HabitatResult.IoFailure("Could not read calendars.", t.message ?: t.javaClass.simpleName)
        }
    }

    suspend fun loadInstances(
        startEpochMs: Long,
        endEpochMs: Long,
        selectedCalendarIds: Set<Long>,
    ): HabitatResult<List<CalendarEventInstance>> = withContext(Dispatchers.IO) {
        try {
            val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
            ContentUris.appendId(builder, startEpochMs)
            ContentUris.appendId(builder, endEpochMs)
            val selection = if (selectedCalendarIds.isNotEmpty()) {
                val placeholders = selectedCalendarIds.joinToString(",") { "?" }
                "${CalendarContract.Instances.CALENDAR_ID} IN ($placeholders)"
            } else {
                null
            }
            val args = if (selectedCalendarIds.isNotEmpty()) {
                selectedCalendarIds.map { it.toString() }.toTypedArray()
            } else {
                null
            }
            val items = mutableListOf<CalendarEventInstance>()
            context.contentResolver.query(
                builder.build(),
                instanceProjection,
                selection,
                args,
                "${CalendarContract.Instances.BEGIN} ASC",
            )?.use { c ->
                while (c.moveToNext()) {
                    val instanceId = c.getLong(0)
                    val eventId = c.getLong(1)
                    val begin = c.getLong(7)
                    val end = c.getLong(8).let { if (it > begin) it else begin + 30 * 60_000L }
                    items += CalendarEventInstance(
                        instanceKey = "${eventId}_${instanceId}_$begin",
                        eventId = eventId,
                        calendarId = c.getLong(2),
                        calendarName = c.getString(3).orEmpty().ifBlank { "Calendar" },
                        title = c.getString(4).orEmpty().ifBlank { "(Untitled)" },
                        description = c.getString(5).orEmpty(),
                        location = c.getString(6).orEmpty(),
                        startEpochMs = begin,
                        endEpochMs = end,
                        isAllDay = c.getInt(9) != 0,
                        isWritable = c.getInt(10) >= CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR,
                        hasRecurrenceRule = !c.getString(11).isNullOrBlank(),
                        colorArgb = c.getInt(12),
                    )
                }
            }
            HabitatResult.Ok(items)
        } catch (se: SecurityException) {
            HabitatResult.PermissionMissing(listOf(android.Manifest.permission.READ_CALENDAR), "Calendar read denied by OS.")
        } catch (t: Throwable) {
            HabitatResult.IoFailure("Could not load events.", t.message ?: t.javaClass.simpleName)
        }
    }

    suspend fun findEventById(eventId: Long, canWrite: Boolean): HabitatResult<CalendarEventInstance?> =
        withContext(Dispatchers.IO) {
            try {
                val uri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId)
                var found: CalendarEventInstance? = null
                context.contentResolver.query(uri, eventProjection, null, null, null)?.use { c ->
                    if (c.moveToFirst()) {
                        val start = c.getLong(5)
                        val end = c.getLong(6).let { if (it > start) it else start + 30 * 60_000L }
                        found = CalendarEventInstance(
                            instanceKey = "${eventId}_ev_$start",
                            eventId = c.getLong(0),
                            calendarId = c.getLong(1),
                            calendarName = "",
                            title = c.getString(2).orEmpty().ifBlank { "(Untitled)" },
                            description = c.getString(3).orEmpty(),
                            location = c.getString(4).orEmpty(),
                            startEpochMs = start,
                            endEpochMs = end,
                            isAllDay = c.getInt(7) != 0,
                            isWritable = canWrite,
                            hasRecurrenceRule = !c.getString(8).isNullOrBlank(),
                            colorArgb = c.getInt(9),
                        )
                    }
                }
                HabitatResult.Ok(found)
            } catch (se: SecurityException) {
                HabitatResult.PermissionMissing(listOf(android.Manifest.permission.READ_CALENDAR), "Calendar read denied by OS.")
            } catch (t: Throwable) {
                HabitatResult.IoFailure("Lookup failed.", t.message ?: t.javaClass.simpleName)
            }
        }
}
