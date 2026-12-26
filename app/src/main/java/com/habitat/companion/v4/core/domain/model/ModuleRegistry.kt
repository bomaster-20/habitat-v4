package com.habitat.companion.v4.core.domain.model

/** Single source of truth for Habitat V4 modules and their rollout slice status. */
object ModuleRegistry {
    val all: List<ModuleSpec> = listOf(
        ModuleSpec(
            id = ModuleId.CURBOX,
            title = "Curbox Option C",
            sliceLabel = "Slice 1",
            defaultEnabled = true,
            status = ModuleStatus.PLANNED_SLICE_1,
            summary = "Time Bank unlock check (Lane 1) and unbreakable Focus Lock (Lane 2).",
            requiresPermissionNote = "Uses Curbox AIDL binding and package selection in Slice 1. Zero permissions in Slice 0.",
        ),
        ModuleSpec(
            id = ModuleId.GEMINI_AI,
            title = "Gemini BYOK Proof",
            sliceLabel = "Slice 2",
            defaultEnabled = true,
            status = ModuleStatus.PLANNED_SLICE_2,
            summary = "Optional auto-tagging and photo proof checks using your own API key.",
            requiresPermissionNote = "Requires INTERNET and LocalSecretVault setup in Slice 2. Disabled at network level in Slice 0.",
        ),
        ModuleSpec(
            id = ModuleId.TASKS,
            title = "Tasks.org Bridge",
            sliceLabel = "Slice 3",
            defaultEnabled = false,
            status = ModuleStatus.PLANNED_SLICE_3,
            summary = "Nested subtasks, Google Tasks metadata bridge, and voice capture via intent.",
            requiresPermissionNote = "Will request Tasks.org provider permission only when enabled in Slice 3.",
        ),
        ModuleSpec(
            id = ModuleId.CALENDAR,
            title = "Device Calendar",
            sliceLabel = "Slice 3",
            defaultEnabled = false,
            status = ModuleStatus.PLANNED_SLICE_3,
            summary = "Big events only: exams, labs, lectures, and breaks with .ics/.csv/.json import.",
            requiresPermissionNote = "Will request READ_CALENDAR / optional WRITE_CALENDAR only in Slice 3.",
        ),
        ModuleSpec(
            id = ModuleId.ANKI,
            title = "AnkiDroid Decks",
            sliceLabel = "Slice 3.5",
            defaultEnabled = false,
            status = ModuleStatus.PLANNED_SLICE_3_5,
            summary = "Read-only nested :: deck accordion synced to Time Bank caps.",
            requiresPermissionNote = "AnkiDroid requires READ_WRITE_DATABASE even for read-only queries; explained honestly in Slice 3.5.",
        ),
        ModuleSpec(
            id = ModuleId.HEALTH_CONNECT,
            title = "Health Connect",
            sliceLabel = "Slice 4",
            defaultEnabled = false,
            status = ModuleStatus.PLANNED_SLICE_4,
            summary = "Optional foreground-only wellness and recovery context.",
            requiresPermissionNote = "Optional read-only Health Connect permissions added only in Slice 4.",
        ),
        ModuleSpec(
            id = ModuleId.FINANCE,
            title = "Egypt Finance Alerts",
            sliceLabel = "Slice 4",
            defaultEnabled = false,
            status = ModuleStatus.PLANNED_SLICE_4,
            summary = "Optional local alert parser keeping raw bank text off disk.",
            requiresPermissionNote = "Optional notification listener or SMS read added only in Slice 4.",
        ),
        ModuleSpec(
            id = ModuleId.RPG_BONUS,
            title = "RPG Streak Module",
            sliceLabel = "Bonus",
            defaultEnabled = false,
            status = ModuleStatus.PLANNED_BONUS,
            summary = "Lean cosmetic XP, streaks, and pixel encounters. Never bypasses Time Bank caps.",
            requiresPermissionNote = "Zero extra device permissions required.",
        ),
    )

    fun specFor(id: ModuleId): ModuleSpec = all.first { it.id == id }

    fun defaultEnabledIds(): Set<ModuleId> =
        all.asSequence().filter { it.defaultEnabled }.map { it.id }.toSet()
}
