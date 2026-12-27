package com.habitat.companion.v4.core.domain.module

import kotlinx.serialization.Serializable

@Serializable
enum class ModuleAvailability(val badge: String) {
    LIVE("Live"),
    UPCOMING("Upcoming"),
}

@Serializable
enum class ModuleTrafficLight(val label: String) {
    GREEN("Connected"),
    YELLOW("Needs setup"),
    RED("Offline"),
    NEUTRAL("Upcoming"),
}

@Serializable
data class HabitatModuleManifestEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val availability: ModuleAvailability,
    val officialUrl: String? = null,
    val setupChecklist: List<String> = emptyList(),
    val targetSliceLabel: String,
    val honestyNote: String? = null,
)

/**
 * Single manifest driving Modules & Integrations, Features hub, and Global Search.
 * Live modules reflect real device integrations; upcoming modules are honestly labeled.
 */
object HabitatModuleManifest {
    val entries: List<HabitatModuleManifestEntry> = listOf(
        HabitatModuleManifestEntry(
            id = "curbox",
            title = "Curbox Option C",
            subtitle = "App blocker gatekeeper & hard focus locks",
            availability = ModuleAvailability.LIVE,
            officialUrl = "https://github.com/nethical6/digipaws",
            setupChecklist = listOf(
                "Install Curbox (release or debug build)",
                "Grant Habitat BIND & unlock permission",
                "Register unlock condition habitat_timebank_v1",
                "Enable Time Bank Gatekeeper lane",
            ),
            targetSliceLabel = "Live",
            honestyNote = "Uses public AIDL v7 contract only; forbidden bypass commands throw SecurityException.",
        ),
        HabitatModuleManifestEntry(
            id = "gemini_byok",
            title = "Gemini BYOK",
            subtitle = "Proof verification, auto-tagging & voice refine",
            availability = ModuleAvailability.LIVE,
            officialUrl = "https://aistudio.google.com/apikey",
            setupChecklist = listOf(
                "Generate an API key in Google AI Studio",
                "Paste into encrypted LocalSecretVault",
                "Run live Ping connection check",
            ),
            targetSliceLabel = "Live",
            honestyNote = "Key stays on-device in AndroidKeyStore AES-256-GCM and is never backed up.",
        ),
        HabitatModuleManifestEntry(
            id = "tasks_org",
            title = "Tasks.org",
            subtitle = "Dual-provider tasks & Google Tasks bridge",
            availability = ModuleAvailability.LIVE,
            officialUrl = "https://tasks.org/docs/",
            setupChecklist = listOf(
                "Install Tasks.org on this device",
                "Grant READ_TASKS & WRITE_TASKS permission",
                "Choose active provider(s) & conflict policy",
                "Pull or import backup JSON with dedupe preview",
            ),
            targetSliceLabel = "Live",
            honestyNote = "Google Tasks syncs via Tasks.org account linking — zero separate OAuth SDKs.",
        ),
        HabitatModuleManifestEntry(
            id = "calendar",
            title = "Calendar & Agenda",
            subtitle = "Read/write events, schedule blocks & focus auto-log",
            availability = ModuleAvailability.LIVE,
            setupChecklist = listOf(
                "Grant READ_CALENDAR & WRITE_CALENDAR",
                "Select calendars to display",
                "Pick default writable target calendar",
                "Optionally route task lists or auto-log Focus sessions",
            ),
            targetSliceLabel = "Live",
            honestyNote = "Uses public CalendarContract only (DTEND-only, UTC all-day, no sync-adapter columns).",
        ),
        HabitatModuleManifestEntry(
            id = "ankidroid",
            title = "AnkiDroid",
            subtitle = "Nested :: deck accordion & review caps",
            availability = ModuleAvailability.UPCOMING,
            targetSliceLabel = "Slice 5",
            honestyNote = "Will require READ_WRITE_DATABASE even for read-only deck access.",
        ),
        HabitatModuleManifestEntry(
            id = "kvaesitso",
            title = "Kvaesitso",
            subtitle = "Search-Based Android Launcher plugin",
            availability = ModuleAvailability.UPCOMING,
            targetSliceLabel = "Upcoming",
            honestyNote = "Not coded yet. Planned quick-search provider hook for Habitat tasks & events.",
        ),
        HabitatModuleManifestEntry(
            id = "health_opengym",
            title = "Health Connect / OpenGym",
            subtitle = "Workout & activity signals",
            availability = ModuleAvailability.UPCOMING,
            targetSliceLabel = "Optional T4",
            honestyNote = "No manual JSON/SAF snapshot exports will be used.",
        ),
        HabitatModuleManifestEntry(
            id = "finance_budget",
            title = "Finance / Budget Tracker",
            subtitle = "Local Egypt finance alert parser",
            availability = ModuleAvailability.UPCOMING,
            targetSliceLabel = "Optional T4",
            honestyNote = "On-device merchant parsing only when built.",
        ),
    )

    fun count(): Int = entries.size
    fun liveEntries(): List<HabitatModuleManifestEntry> = entries.filter { it.availability == ModuleAvailability.LIVE }
    fun upcomingEntries(): List<HabitatModuleManifestEntry> = entries.filter { it.availability == ModuleAvailability.UPCOMING }
    fun byId(id: String): HabitatModuleManifestEntry? = entries.firstOrNull { it.id == id }
}
