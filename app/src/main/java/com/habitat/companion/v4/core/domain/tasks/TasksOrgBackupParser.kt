package com.habitat.companion.v4.core.domain.tasks

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

data class TasksOrgImportPreview(
    val tasks: List<TasksOrgImportedTask>,
    val listNames: List<String>,
    val skippedEmptyCount: Int,
    val duplicateCount: Int,
)

/** Pure Kotlin parser for Tasks.org JSON backups (caldavCalendars, data.tasks, caldavTasks). */
object TasksOrgBackupParser {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    fun parseBackupJson(
        rawJson: String,
        existingRemoteIds: Set<String> = emptySet(),
        existingTitlesLower: Set<String> = emptySet(),
    ): Result<TasksOrgImportPreview> = runCatching {
        val root = json.parseToJsonElement(rawJson.trim()).jsonObject
        val dataObj = root["data"]?.jsonObject ?: root

        val calendarsByUuid = buildCalendarMap(dataObj["caldavCalendars"] as? JsonArray)
        val taskListLinks = buildTaskCalendarMap(dataObj["caldavTasks"] as? JsonArray)
        val tagsByTaskId = buildTagMap(dataObj["tags"] as? JsonArray, dataObj["tagData"] as? JsonArray)

        val rawTasks = dataObj["tasks"] as? JsonArray ?: JsonArray(emptyList())
        var skipped = 0
        var duplicates = 0
        val parsed = mutableListOf<TasksOrgImportedTask>()

        for (element in rawTasks) {
            val wrapper = element as? JsonObject ?: continue
            val taskObj = wrapper["task"]?.jsonObject ?: wrapper
            val title = taskObj["title"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            if (title.isEmpty()) {
                skipped++
                continue
            }
            val remoteId = taskObj["remoteId"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                ?: taskObj["id"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                ?: "json_${title.lowercase().hashCode()}"
            if (remoteId in existingRemoteIds || title.lowercase() in existingTitlesLower) {
                duplicates++
            }

            val notes = taskObj["notes"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val priority = mapTasksOrgPriority(taskObj["importance"]?.jsonPrimitive?.intOrNull ?: taskObj["priority"]?.jsonPrimitive?.intOrNull)
            val dueRaw = taskObj["dueDate"]?.jsonPrimitive?.longOrNull ?: 0L
            val dueEpochMs = dueRaw.takeIf { it > 0L }
            val hasDueTime = dueEpochMs != null && (dueEpochMs % 60_000L) > 0L
            val completionDate = taskObj["completionDate"]?.jsonPrimitive?.longOrNull ?: 0L
            val completed = completionDate > 0L
            val recurrence = taskObj["recurrence"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }

            val taskKey = taskObj["id"]?.jsonPrimitive?.contentOrNull
                ?: taskObj["remoteId"]?.jsonPrimitive?.contentOrNull
            val calendarUuid = taskKey?.let { taskListLinks[it] }
                ?: wrapper["caldavTasks"]?.let { firstCalendarUuid(it as? JsonArray) }
            val sourceList = calendarUuid?.let { calendarsByUuid[it] }
                ?: wrapper["calendar"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                ?: "Tasks.org"

            val wrapperTags = (wrapper["tags"] as? JsonArray)
                ?.mapNotNull { t -> (t as? JsonObject)?.get("name")?.jsonPrimitive?.contentOrNull ?: t.jsonPrimitive.contentOrNull }
                .orEmpty()
            val tags = (wrapperTags + tagsByTaskId[taskKey].orEmpty())
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()

            parsed += TasksOrgImportedTask(
                remoteId = remoteId,
                title = title.take(160),
                notes = notes.take(400),
                priority = priority,
                dueEpochMs = dueEpochMs,
                hasDueTime = hasDueTime,
                completed = completed,
                tags = tags,
                sourceList = sourceList,
                category = inferCategory(sourceList, tags, title),
                recurrenceRule = recurrence,
            )
        }

        val listNames = parsed.map { it.sourceList }.distinct().sorted()
        TasksOrgImportPreview(
            tasks = parsed,
            listNames = listNames,
            skippedEmptyCount = skipped,
            duplicateCount = duplicates,
        )
    }

    /** Tasks.org priority: 0=HIGH, 1=MEDIUM, 2=LOW, 3=NONE. */
    fun mapTasksOrgPriority(raw: Int?): TaskPriority = when (raw) {
        0 -> TaskPriority.HIGH
        1 -> TaskPriority.MEDIUM
        2 -> TaskPriority.LOW
        else -> TaskPriority.NONE
    }

    private fun buildCalendarMap(arr: JsonArray?): Map<String, String> {
        if (arr == null) return emptyMap()
        val out = mutableMapOf<String, String>()
        for (item in arr) {
            val obj = item as? JsonObject ?: continue
            val uuid = obj["uuid"]?.jsonPrimitive?.contentOrNull
                ?: obj["cdl_uuid"]?.jsonPrimitive?.contentOrNull ?: continue
            val name = obj["name"]?.jsonPrimitive?.contentOrNull?.trim()
                ?: obj["cdl_name"]?.jsonPrimitive?.contentOrNull?.trim() ?: continue
            if (name.isNotEmpty()) out[uuid] = name
        }
        return out
    }

    private fun buildTaskCalendarMap(arr: JsonArray?): Map<String, String> {
        if (arr == null) return emptyMap()
        val out = mutableMapOf<String, String>()
        for (item in arr) {
            val obj = item as? JsonObject ?: continue
            val taskId = obj["task"]?.jsonPrimitive?.contentOrNull
                ?: obj["cd_task"]?.jsonPrimitive?.contentOrNull ?: continue
            val cal = obj["calendar"]?.jsonPrimitive?.contentOrNull
                ?: obj["cd_calendar"]?.jsonPrimitive?.contentOrNull ?: continue
            out[taskId] = cal
        }
        return out
    }

    private fun firstCalendarUuid(arr: JsonArray?): String? =
        (arr?.firstOrNull() as? JsonObject)?.let { obj ->
            obj["calendar"]?.jsonPrimitive?.contentOrNull ?: obj["cd_calendar"]?.jsonPrimitive?.contentOrNull
        }

    private fun buildTagMap(tagsArr: JsonArray?, tagDataArr: JsonArray?): Map<String, List<String>> {
        val namesByUid = mutableMapOf<String, String>()
        tagDataArr?.forEach { el ->
            val obj = el as? JsonObject ?: return@forEach
            val uid = obj["remoteId"]?.jsonPrimitive?.contentOrNull
                ?: obj["td_uid"]?.jsonPrimitive?.contentOrNull ?: return@forEach
            val name = obj["name"]?.jsonPrimitive?.contentOrNull
                ?: obj["td_name"]?.jsonPrimitive?.contentOrNull ?: return@forEach
            namesByUid[uid] = name
        }
        val out = mutableMapOf<String, MutableList<String>>()
        tagsArr?.forEach { el ->
            val obj = el as? JsonObject ?: return@forEach
            val taskId = obj["task"]?.jsonPrimitive?.contentOrNull ?: return@forEach
            val name = obj["name"]?.jsonPrimitive?.contentOrNull
                ?: obj["tagUid"]?.jsonPrimitive?.contentOrNull?.let { namesByUid[it] } ?: return@forEach
            out.getOrPut(taskId) { mutableListOf() }.add(name)
        }
        return out
    }

    private fun inferCategory(sourceList: String, tags: List<String>, title: String): String {
        val probe = "$sourceList ${tags.joinToString(" ")} $title".lowercase()
        return when {
            "lab" in probe -> "Labs"
            "anki" in probe -> "Anki"
            "lecture" in probe || "lec" in probe || "study" in probe || "exam" in probe -> "Study"
            "work" in probe || "project" in probe -> "Work"
            sourceList.isNotBlank() && sourceList != "Tasks.org" -> sourceList.take(24)
            else -> "General"
        }
    }
}
