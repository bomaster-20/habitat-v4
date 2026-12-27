package com.habitat.companion.v4.core.data.prefs

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.habitat.companion.v4.core.domain.model.AppSettings
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

/** Slice 4 Calendar, App Icon, and Wrapped dismissal DataStore keys. */
internal object AppSettingsCalendarExtCodec {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val routesSerializer = MapSerializer(String.serializer(), Long.serializer())

    private val K_CAL_ENABLED = booleanPreferencesKey("cal_enabled")
    private val K_CAL_READ_IDS = stringSetPreferencesKey("cal_selected_read_ids")
    private val K_CAL_WRITE_ID = longPreferencesKey("cal_default_write_id")
    private val K_CAL_FOCUS_LOG_ID = longPreferencesKey("cal_focus_log_id")
    private val K_CAL_ROUTES = stringPreferencesKey("cal_task_list_routes_json")
    private val K_CAL_HORIZON = intPreferencesKey("cal_horizon_days")
    private val K_CAL_ALL_DAY = booleanPreferencesKey("cal_show_all_day")
    private val K_CAL_HOME = booleanPreferencesKey("cal_show_on_home")
    private val K_CAL_AUTO_FOCUS = booleanPreferencesKey("cal_auto_log_focus")
    private val K_APP_ICON = stringPreferencesKey("selected_app_icon_id")
    private val K_WRAPPED_DISMISSED = stringSetPreferencesKey("dismissed_wrapped_keys")

    fun write(p: MutablePreferences, s: AppSettings) {
        p[K_CAL_ENABLED] = s.calendarEnabled
        p[K_CAL_READ_IDS] = s.selectedReadCalendarIds.map(Long::toString).toSet()
        if (s.defaultWriteCalendarId == null) p.remove(K_CAL_WRITE_ID) else p[K_CAL_WRITE_ID] = s.defaultWriteCalendarId
        if (s.focusLogCalendarId == null) p.remove(K_CAL_FOCUS_LOG_ID) else p[K_CAL_FOCUS_LOG_ID] = s.focusLogCalendarId
        p[K_CAL_ROUTES] = json.encodeToString(routesSerializer, s.taskListCalendarRoutes)
        p[K_CAL_HORIZON] = s.calendarHorizonDays.takeIf { it in AppSettings.SUPPORTED_CALENDAR_HORIZONS }
            ?: AppSettings.DEFAULT_CALENDAR_HORIZON_DAYS
        p[K_CAL_ALL_DAY] = s.showAllDayEvents
        p[K_CAL_HOME] = s.showCalendarOnHome
        p[K_CAL_AUTO_FOCUS] = s.autoLogFocusSessionsToCalendar
        p[K_APP_ICON] = s.selectedAppIconId.ifBlank { AppSettings.DEFAULT_APP_ICON_ID }
        p[K_WRAPPED_DISMISSED] = s.dismissedWrappedKeys
    }

    fun applyTo(base: AppSettings, p: Preferences): AppSettings {
        val readIds = p[K_CAL_READ_IDS]?.mapNotNull { it.toLongOrNull() }?.toSet() ?: emptySet()
        val routes = p[K_CAL_ROUTES]?.let { raw ->
            runCatching { json.decodeFromString(routesSerializer, raw) }.getOrNull()
        } ?: emptyMap()
        val horizon = (p[K_CAL_HORIZON] ?: AppSettings.DEFAULT_CALENDAR_HORIZON_DAYS)
            .takeIf { it in AppSettings.SUPPORTED_CALENDAR_HORIZONS }
            ?: AppSettings.DEFAULT_CALENDAR_HORIZON_DAYS
        return base.copy(
            calendarEnabled = p[K_CAL_ENABLED] ?: true,
            selectedReadCalendarIds = readIds,
            defaultWriteCalendarId = p[K_CAL_WRITE_ID],
            focusLogCalendarId = p[K_CAL_FOCUS_LOG_ID],
            taskListCalendarRoutes = routes,
            calendarHorizonDays = horizon,
            showAllDayEvents = p[K_CAL_ALL_DAY] ?: true,
            showCalendarOnHome = p[K_CAL_HOME] ?: true,
            autoLogFocusSessionsToCalendar = p[K_CAL_AUTO_FOCUS] ?: false,
            selectedAppIconId = p[K_APP_ICON]?.ifBlank { AppSettings.DEFAULT_APP_ICON_ID } ?: AppSettings.DEFAULT_APP_ICON_ID,
            dismissedWrappedKeys = p[K_WRAPPED_DISMISSED] ?: emptySet(),
        )
    }
}
