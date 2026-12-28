package com.habitat.companion.v4.core.data.prefs

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.habitat.companion.v4.core.domain.curbox.CurboxMode
import com.habitat.companion.v4.core.domain.curbox.RealTeethPolicy
import com.habitat.companion.v4.core.domain.model.AppSettings
import com.habitat.companion.v4.core.domain.model.safeEnumValueOf

/** Slice A Curbox Dual-Mode & Real Teeth tiny config flags (keeps AppSettingsPrefsCodec <= 300L). */
internal object AppSettingsCurboxExtCodec {
    private val K_CURBOX_MODE = stringPreferencesKey("curbox_mode")
    private val K_REAL_TEETH_POLICY = stringPreferencesKey("curbox_real_teeth_policy")
    private val K_PENDING_POLICY = stringPreferencesKey("curbox_pending_real_teeth_policy")
    private val K_PENDING_EFFECTIVE_MS = longPreferencesKey("curbox_pending_real_teeth_effective_ms")
    private val K_ROLLOVER_HOUR = intPreferencesKey("curbox_rollover_hour")
    private val K_USAGE_TOLERANCE_MIN = intPreferencesKey("curbox_usage_tolerance_minutes")
    private val K_BACKUP_FOCUS_GROUP_ID = stringPreferencesKey("curbox_backup_focus_group_id")
    private val K_WATCHED_BLOCKER_GROUP_ID = stringPreferencesKey("curbox_watched_blocker_group_id")

    fun write(p: MutablePreferences, s: AppSettings) {
        p[K_CURBOX_MODE] = s.curboxMode.name
        p[K_REAL_TEETH_POLICY] = s.realTeethPolicy.name
        val pending = s.pendingRealTeethPolicy
        if (pending == null) {
            p.remove(K_PENDING_POLICY)
            p.remove(K_PENDING_EFFECTIVE_MS)
        } else {
            p[K_PENDING_POLICY] = pending.name
            p[K_PENDING_EFFECTIVE_MS] = s.pendingRealTeethEffectiveAtMs
        }
        p[K_ROLLOVER_HOUR] = s.rolloverHour.coerceIn(0, 23)
        p[K_USAGE_TOLERANCE_MIN] = s.usageToleranceMinutes.coerceIn(0, 30)
        AppSettingsPrefsCodec.setOrRemove(p, K_BACKUP_FOCUS_GROUP_ID, s.backupFocusGroupId)
        AppSettingsPrefsCodec.setOrRemove(p, K_WATCHED_BLOCKER_GROUP_ID, s.watchedAppBlockerGroupId)
    }

    fun applyTo(base: AppSettings, p: Preferences): AppSettings {
        val pendingRaw = p[K_PENDING_POLICY]
        val pending = pendingRaw?.let { raw -> RealTeethPolicy.entries.firstOrNull { it.name == raw } }
        return base.copy(
            curboxMode = safeEnumValueOf(p[K_CURBOX_MODE], CurboxMode.UNLOCK_PROVIDER),
            realTeethPolicy = safeEnumValueOf(p[K_REAL_TEETH_POLICY], RealTeethPolicy.STRICT),
            pendingRealTeethPolicy = pending,
            pendingRealTeethEffectiveAtMs = p[K_PENDING_EFFECTIVE_MS] ?: 0L,
            rolloverHour = (p[K_ROLLOVER_HOUR] ?: AppSettings.DEFAULT_ROLLOVER_HOUR).coerceIn(0, 23),
            usageToleranceMinutes = (p[K_USAGE_TOLERANCE_MIN] ?: AppSettings.DEFAULT_USAGE_TOLERANCE_MINUTES).coerceIn(0, 30),
            backupFocusGroupId = p[K_BACKUP_FOCUS_GROUP_ID]?.takeIf { it.isNotBlank() },
            watchedAppBlockerGroupId = p[K_WATCHED_BLOCKER_GROUP_ID]?.takeIf { it.isNotBlank() },
        )
    }
}
// slice-a-sync
