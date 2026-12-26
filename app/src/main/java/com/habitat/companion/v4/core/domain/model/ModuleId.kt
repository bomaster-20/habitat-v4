package com.habitat.companion.v4.core.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class ModuleId {
    CURBOX,
    GEMINI_AI,
    TASKS,
    CALENDAR,
    ANKI,
    HEALTH_CONNECT,
    FINANCE,
    RPG_BONUS,
}

@Serializable
enum class ModuleStatus(val badgeLabel: String) {
    READY_SLICE_0("Ready"),
    PLANNED_SLICE_1("Slice 1"),
    PLANNED_SLICE_2("Slice 2"),
    PLANNED_SLICE_3("Slice 3"),
    PLANNED_SLICE_3_5("Slice 3.5"),
    PLANNED_SLICE_4("Slice 4"),
    PLANNED_BONUS("Bonus"),
}

data class ModuleSpec(
    val id: ModuleId,
    val title: String,
    val sliceLabel: String,
    val defaultEnabled: Boolean,
    val status: ModuleStatus,
    val summary: String,
    val requiresPermissionNote: String,
)
