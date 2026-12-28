package com.habitat.companion.v4.core.data.prefs

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.habitat.companion.v4.core.domain.ai.GeminiQuotaState
import com.habitat.companion.v4.core.domain.model.AppSettings

/**
 * Tiny DataStore keys for Gemini OCR resolution, editable RPD quota budget, 429 exhaustion,
 * and last ping status (keeps AppSettingsPrefsCodec under the 300-line cap).
 */
internal object AppSettingsGeminiExtCodec {
    private val K_OCR_HIGH_DETAIL = booleanPreferencesKey("gemini_ocr_high_detail")
    private val K_RPD_BUDGET = intPreferencesKey("gemini_rpd_budget")
    private val K_USED_TODAY = intPreferencesKey("gemini_used_today")
    private val K_RESET_DATE_PT = stringPreferencesKey("gemini_quota_reset_date_pt")
    private val K_EXHAUSTED_429 = booleanPreferencesKey("gemini_quota_exhausted_429")
    private val K_LAST_PING_STATE = stringPreferencesKey("gemini_last_ping_state")
    private val K_LAST_PING_SUMMARY = stringPreferencesKey("gemini_last_ping_summary")

    fun write(p: MutablePreferences, s: AppSettings) {
        p[K_OCR_HIGH_DETAIL] = s.geminiOcrHighDetail
        p[K_RPD_BUDGET] = s.geminiRpdBudget.coerceIn(
            GeminiQuotaState.MIN_RPD_BUDGET,
            GeminiQuotaState.MAX_RPD_BUDGET,
        )
        p[K_USED_TODAY] = s.geminiUsedToday.coerceAtLeast(0)
        AppSettingsPrefsCodec.setOrRemove(p, K_RESET_DATE_PT, s.geminiQuotaResetDatePt)
        p[K_EXHAUSTED_429] = s.geminiQuotaExhausted429
        when (s.geminiLastPingOk) {
            true -> p[K_LAST_PING_STATE] = "OK"
            false -> p[K_LAST_PING_STATE] = "ERR"
            null -> p.remove(K_LAST_PING_STATE)
        }
        AppSettingsPrefsCodec.setOrRemove(p, K_LAST_PING_SUMMARY, s.geminiLastPingSummary)
    }

    fun applyTo(base: AppSettings, p: Preferences): AppSettings {
        val pingOk = when (p[K_LAST_PING_STATE]) {
            "OK" -> true
            "ERR" -> false
            else -> null
        }
        return base.copy(
            geminiOcrHighDetail = p[K_OCR_HIGH_DETAIL] ?: false,
            geminiRpdBudget = (p[K_RPD_BUDGET] ?: GeminiQuotaState.DEFAULT_RPD_BUDGET).coerceIn(
                GeminiQuotaState.MIN_RPD_BUDGET,
                GeminiQuotaState.MAX_RPD_BUDGET,
            ),
            geminiUsedToday = (p[K_USED_TODAY] ?: 0).coerceAtLeast(0),
            geminiQuotaResetDatePt = p[K_RESET_DATE_PT].orEmpty(),
            geminiQuotaExhausted429 = p[K_EXHAUSTED_429] ?: false,
            geminiLastPingOk = pingOk,
            geminiLastPingSummary = p[K_LAST_PING_SUMMARY].orEmpty(),
        )
    }
}
