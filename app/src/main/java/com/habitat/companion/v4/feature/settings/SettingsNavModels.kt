package com.habitat.companion.v4.feature.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.ui.graphics.vector.ImageVector

enum class SettingsCategory(val label: String) {
    ALL("All"),
    APPEARANCE("Appearance"),
    INTEGRATIONS("Integrations"),
    ECONOMY("Economy"),
    DEVELOPER("Developer"),
}

enum class SettingsRoute(
    val title: String,
    val subtitle: String,
    val category: SettingsCategory,
    val icon: ImageVector,
) {
    APPEARANCE(
        title = "Appearance & Motion",
        subtitle = "Theme mode, color scope, corners, density, fonts & springs",
        category = SettingsCategory.APPEARANCE,
        icon = Icons.Outlined.Palette,
    ),
    INTEGRATIONS(
        title = "Integrations & Permissions",
        subtitle = "Camera, Notifications, Curbox API & Tasks.org bridge",
        category = SettingsCategory.INTEGRATIONS,
        icon = Icons.Outlined.Extension,
    ),
    GEMINI(
        title = "Gemini & Proof Economy",
        subtitle = "BYOK key vault, model ID, payouts & strictness bar",
        category = SettingsCategory.ECONOMY,
        icon = Icons.Outlined.AutoAwesome,
    ),
    TASKS(
        title = "Tasks & Voice Dump",
        subtitle = "AI refine, Tasks.org sync & subtask micro-payouts",
        category = SettingsCategory.ECONOMY,
        icon = Icons.Outlined.CheckBox,
    ),
    BACKUP(
        title = "Backup & Restore",
        subtitle = "Non-secret JSON export, import & clipboard fallback",
        category = SettingsCategory.DEVELOPER,
        icon = Icons.Outlined.Backup,
    ),
    DEVELOPER(
        title = "Developer & Roadmap",
        subtitle = "Module registry toggles & upcoming slice roadmap",
        category = SettingsCategory.DEVELOPER,
        icon = Icons.Outlined.Code,
    ),
}

data class SettingsSearchEntry(
    val label: String,
    val keywords: String,
    val route: SettingsRoute,
)

object SettingsSearchIndex {
    val entries: List<SettingsSearchEntry> = listOf(
        SettingsSearchEntry("Base Theme Mode", "system light dark amoled polarity", SettingsRoute.APPEARANCE),
        SettingsSearchEntry("Color Scope", "unified per tab accent palette", SettingsRoute.APPEARANCE),
        SettingsSearchEntry("Color Preset", "wcag preset palette theme", SettingsRoute.APPEARANCE),
        SettingsSearchEntry("Corner Roundness", "sharp balanced pill shape radius", SettingsRoute.APPEARANCE),
        SettingsSearchEntry("Density", "compact cozy spacious padding", SettingsRoute.APPEARANCE),
        SettingsSearchEntry("Font Pairing", "typography font pairing", SettingsRoute.APPEARANCE),
        SettingsSearchEntry("Motion Scale & Simple Mode", "animation speed spring 0x snap", SettingsRoute.APPEARANCE),
        SettingsSearchEntry("Navigation Bar Style", "floating pill docked bottom bar", SettingsRoute.APPEARANCE),
        SettingsSearchEntry("Celebration Style & Haptics", "mascot burst confetti vibration", SettingsRoute.APPEARANCE),
        SettingsSearchEntry("Camera Permission", "camerax live proof anti-cheat", SettingsRoute.INTEGRATIONS),
        SettingsSearchEntry("Notifications Permission", "tamper watch alerts post_notifications", SettingsRoute.INTEGRATIONS),
        SettingsSearchEntry("Curbox Connection", "discover bind dual install package permission", SettingsRoute.INTEGRATIONS),
        SettingsSearchEntry("Register Unlock Condition", "habitat_timebank_v1 gatekeeper warning screen", SettingsRoute.INTEGRATIONS),
        SettingsSearchEntry("Companion Hosting & Auto-DND", "host_companion set_dnd early relock snap-back", SettingsRoute.INTEGRATIONS),
        SettingsSearchEntry("Tasks.org Bridge Status", "org.tasks contentprovider availability", SettingsRoute.INTEGRATIONS),
        SettingsSearchEntry("Gemini BYOK API Key", "secret vault keystore ping test", SettingsRoute.GEMINI),
        SettingsSearchEntry("Gemini Model ID", "flash lite custom model preset", SettingsRoute.GEMINI),
        SettingsSearchEntry("Proof Payouts & Economy Mode", "quick deep heavy fail minutes exam normal", SettingsRoute.GEMINI),
        SettingsSearchEntry("Proof Strictness", "strict balanced lenient verification disable", SettingsRoute.GEMINI),
        SettingsSearchEntry("Voice AI Refine", "gemini task dump polish", SettingsRoute.TASKS),
        SettingsSearchEntry("Tasks.org Sync Toggle", "push tasks bridge", SettingsRoute.TASKS),
        SettingsSearchEntry("Subtask Micro-Payouts", "minutes per subtask friction", SettingsRoute.TASKS),
        SettingsSearchEntry("Export / Import Settings JSON", "backup restore saf clipboard schema", SettingsRoute.BACKUP),
        SettingsSearchEntry("Module Registry Toggles", "enable disable modules slice", SettingsRoute.DEVELOPER),
        SettingsSearchEntry("Upcoming Roadmap", "calendar anki finance health rpg", SettingsRoute.DEVELOPER),
    )

    fun filter(query: String, category: SettingsCategory): List<SettingsSearchEntry> {
        val clean = query.trim().lowercase()
        return entries.filter { entry ->
            val categoryMatch = category == SettingsCategory.ALL || entry.route.category == category
            val textMatch = clean.isEmpty() ||
                entry.label.lowercase().contains(clean) ||
                entry.keywords.contains(clean) ||
                entry.route.title.lowercase().contains(clean)
            categoryMatch && textMatch
        }
    }
}
