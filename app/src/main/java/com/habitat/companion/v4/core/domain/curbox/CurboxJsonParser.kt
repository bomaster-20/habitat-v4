package com.habitat.companion.v4.core.domain.curbox

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull

/**
 * Pure-Kotlin parser honoring Curbox's contract split:
 * - query() returns EVERY field as a JSON string ("true", "24").
 * - list() returns typed JSON (booleans, numbers, arrays).
 * - null means denied / unknown / failure — NEVER treated as empty "[]".
 */
object CurboxJsonParser {
    private val json = Json { ignoreUnknownKeys = true }

    fun parseFocusActiveQuery(raw: String?): CurboxFocusState? {
        val obj = parseObjectOrNull(raw) ?: return null
        val phaseRaw = obj.str("focus_phase").uppercase()
        val phase = when (phaseRaw) {
            "FOCUS" -> CurboxFocusPhase.FOCUS
            "BREAK" -> CurboxFocusPhase.BREAK
            else -> CurboxFocusPhase.NONE
        }
        return CurboxFocusState(
            active = obj.str("active").equals("true", ignoreCase = true),
            groupName = obj.str("focus_group"),
            groupId = obj.str("focus_group_id"),
            remainingMinutes = obj.str("focus_remaining").toIntOrNull() ?: 0,
            endsAtEpochMs = obj.str("focus_ends_at").toLongOrNull() ?: 0L,
            focusPhase = phase,
            pomodoroFocusMinutes = obj.str("pomodoro_focus_minutes").toIntOrNull() ?: 0,
            pomodoroBreakMinutes = obj.str("pomodoro_break_minutes").toIntOrNull() ?: 0,
            pomodoroRounds = obj.str("pomodoro_rounds").toIntOrNull() ?: 0,
            pomodoroCompleted = obj.str("pomodoro_completed").toIntOrNull() ?: 0,
        )
    }

    fun parseScreenTimeTodayQuery(raw: String?): Int? {
        val obj = parseObjectOrNull(raw) ?: return null
        return obj.str("screentime").toIntOrNull()
    }

    fun parseReelsTodayQuery(raw: String?): Int? {
        val obj = parseObjectOrNull(raw) ?: return null
        return obj.str("reels").toIntOrNull()
    }

    fun parseFocusGroupsList(raw: String?): List<CurboxFocusGroup>? {
        val arr = parseArrayOrNull(raw) ?: return null
        return arr.mapNotNull { el ->
            val o = el as? JsonObject ?: return@mapNotNull null
            val id = o.typedStr("id") ?: return@mapNotNull null
            CurboxFocusGroup(
                id = id,
                name = o.typedStr("name").orEmpty(),
                appsCount = o.typedInt("apps") ?: 0,
                websitesCount = o.typedInt("websites") ?: 0,
                blockMode = o.typedStr("blockMode") ?: "BLOCK_SELECTED",
                exitable = o.typedBool("exitable") ?: true,
                autoTurnOnDnd = o.typedBool("autoTurnOnDnd") ?: false,
            )
        }
    }

    fun parseFocusGroupDetailsList(raw: String?): List<CurboxFocusGroupDetail>? {
        val arr = parseArrayOrNull(raw) ?: return null
        return arr.mapNotNull { el ->
            val o = el as? JsonObject ?: return@mapNotNull null
            val id = o.typedStr("id") ?: return@mapNotNull null
            CurboxFocusGroupDetail(
                id = id,
                name = o.typedStr("name").orEmpty(),
                appsCount = o.typedInt("apps") ?: 0,
                blockMode = o.typedStr("blockMode") ?: "BLOCK_SELECTED",
                exitable = o.typedBool("exitable") ?: true,
                autoTurnOnDnd = o.typedBool("autoTurnOnDnd") ?: false,
                packages = (o["packages"] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.content }.orEmpty(),
                websites = (o["websites"] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.content }.orEmpty(),
            )
        }
    }

    fun parseStandaloneGroupsList(raw: String?, kind: CurboxGroupKind): List<CurboxGroupCountSummary>? {
        val arr = parseArrayOrNull(raw) ?: return null
        val countKey = if (kind == CurboxGroupKind.KEYWORD) "keywords" else "apps"
        return arr.mapNotNull { el ->
            val o = el as? JsonObject ?: return@mapNotNull null
            val id = o.typedStr("id") ?: return@mapNotNull null
            CurboxGroupCountSummary(
                id = id,
                kind = kind,
                name = o.typedStr("name").orEmpty(),
                isActive = o.typedBool("isActive") ?: false,
                itemCount = o.typedInt(countKey) ?: 0,
            )
        }
    }

    fun parseUsageHistoryList(raw: String?): List<CurboxUsageDay>? {
        val arr = parseArrayOrNull(raw) ?: return null
        return arr.mapNotNull { el ->
            val o = el as? JsonObject ?: return@mapNotNull null
            val date = o.typedStr("date") ?: return@mapNotNull null
            val apps = (o["apps"] as? JsonArray)?.mapNotNull { appEl ->
                val ao = appEl as? JsonObject ?: return@mapNotNull null
                CurboxUsageApp(
                    packageName = ao.typedStr("packageName").orEmpty(),
                    label = ao.typedStr("label").orEmpty(),
                    ms = ao.typedLong("ms") ?: 0L,
                    launches = ao.typedInt("launches") ?: 0,
                )
            }.orEmpty()
            val websites = (o["websites"] as? JsonArray)?.mapNotNull { webEl ->
                val wo = webEl as? JsonObject ?: return@mapNotNull null
                CurboxUsageWebsite(
                    domain = wo.typedStr("domain").orEmpty(),
                    ms = wo.typedLong("ms") ?: 0L,
                )
            }.orEmpty()
            CurboxUsageDay(
                date = date,
                screenTimeMs = o.typedLong("screenTimeMs") ?: 0L,
                apps = apps,
                websites = websites,
            )
        }
    }

    fun parseUnlockConditionsList(raw: String?): List<CurboxUnlockKeyInfo>? {
        val arr = parseArrayOrNull(raw) ?: return null
        return arr.mapNotNull { el ->
            val o = el as? JsonObject ?: return@mapNotNull null
            val pkg = o.typedStr("packageName") ?: return@mapNotNull null
            val id = o.typedStr("id") ?: return@mapNotNull null
            CurboxUnlockKeyInfo(
                packageName = pkg,
                id = id,
                label = o.typedStr("label").orEmpty(),
                activityName = o.typedStr("activityName").orEmpty(),
                signingCertificates = (o["signingCertificates"] as? JsonArray)
                    ?.mapNotNull { (it as? JsonPrimitive)?.content }
                    .orEmpty(),
            )
        }
    }

    private fun parseObjectOrNull(raw: String?): JsonObject? {
        if (raw.isNullOrBlank()) return null
        return runCatching { json.parseToJsonElement(raw) as? JsonObject }.getOrNull()
    }

    private fun parseArrayOrNull(raw: String?): JsonArray? {
        if (raw.isNullOrBlank()) return null
        return runCatching { json.parseToJsonElement(raw) as? JsonArray }.getOrNull()
    }

    private fun JsonObject.str(key: String): String =
        (this[key] as? JsonPrimitive)?.content.orEmpty()

    private fun JsonObject.typedStr(key: String): String? =
        (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.content

    private fun JsonObject.typedInt(key: String): Int? =
        (this[key] as? JsonPrimitive)?.intOrNull

    private fun JsonObject.typedLong(key: String): Long? =
        (this[key] as? JsonPrimitive)?.longOrNull

    private fun JsonObject.typedBool(key: String): Boolean? =
        (this[key] as? JsonPrimitive)?.booleanOrNull
}
