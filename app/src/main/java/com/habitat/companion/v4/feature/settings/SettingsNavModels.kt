package com.habitat.companion.v4.feature.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.ui.graphics.vector.ImageVector

enum class SettingsRoute(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
) {
    APPEARANCE(
        title = "Appearance & Feel",
        subtitle = "Theme Studio, color wheel, density, fonts & backdrop",
        icon = Icons.Outlined.Palette,
    ),
    MOTION(
        title = "Gestures & Motion",
        subtitle = "Page transitions, icon morphs, nav pill & haptics",
        icon = Icons.Outlined.Gesture,
    ),
    LOCKDOWN(
        title = "Lockdown & Curbox",
        subtitle = "Option C binding, unlock gatekeeper & permissions",
        icon = Icons.Outlined.Shield,
    ),
    STUDY_AI(
        title = "Study, Tasks & AI",
        subtitle = "Gemini BYOK, payouts, daily caps & Tasks.org",
        icon = Icons.Outlined.AutoAwesome,
    ),
    BACKUPS(
        title = "Data & Backups",
        subtitle = "Non-secret JSON export, import & clipboard editor",
        icon = Icons.Outlined.Backup,
    ),
    WIZARD(
        title = "Setup Wizard & Roadmap",
        subtitle = "5-step guided check, module toggles & upcoming slices",
        icon = Icons.Outlined.Explore,
    ),
}

data class SettingsSearchEntry(
    val label: String,
    val keywords: String,
    val route: SettingsRoute,
)

object SettingsSearchIndex {
    val entries: List<SettingsSearchEntry> = listOf(
        SettingsSearchEntry("Theme Studio & Color Wheel", "hex seed wheel harmony reroll lock undo curated amoled", SettingsRoute.APPEARANCE),
        SettingsSearchEntry("Animated Gradient Backdrop", "drift wash intensity background", SettingsRoute.APPEARANCE),
        SettingsSearchEntry("Base Mode & Color Scope", "system light dark amoled unified per tab", SettingsRoute.APPEARANCE),
        SettingsSearchEntry("Corner, Density & Fonts", "sharp balanced pill compact cozy spacious typography", SettingsRoute.APPEARANCE),
        SettingsSearchEntry("Smart Auto-Hide Chrome", "scroll tuck status strip pill", SettingsRoute.MOTION),
        SettingsSearchEntry("Page Transitions", "shared axis depth slide fade scale", SettingsRoute.MOTION),
        SettingsSearchEntry("Navigation Bar Style", "detached floating pill docked side rail", SettingsRoute.MOTION),
        SettingsSearchEntry("Motion Scale, Simple Mode & Haptics", "0x snap vibration celebration mascot burst", SettingsRoute.MOTION),
        SettingsSearchEntry("Icon Morph Playground", "morph passive status animations", SettingsRoute.MOTION),
        SettingsSearchEntry("Curbox Option C Connection", "discover bind dual install permission unlock condition", SettingsRoute.LOCKDOWN),
        SettingsSearchEntry("Camera & Notification Permissions", "camerax post_notifications tamper watch", SettingsRoute.LOCKDOWN),
        SettingsSearchEntry("Companion Hosting & Auto-DND", "host_companion set_dnd early relock snap-back", SettingsRoute.LOCKDOWN),
        SettingsSearchEntry("Gemini BYOK API Key & Model", "secret vault keystore ping flash lite custom model", SettingsRoute.STUDY_AI),
        SettingsSearchEntry("Proof Payouts & Strictness", "quick deep heavy fail strict lenient economy mode", SettingsRoute.STUDY_AI),
        SettingsSearchEntry("Daily Earning Caps", "labs lectures tasks anki cap friction", SettingsRoute.STUDY_AI),
        SettingsSearchEntry("Tasks.org & Voice Dump", "org.tasks sync ai refine subtask micro payout", SettingsRoute.STUDY_AI),
        SettingsSearchEntry("Export / Import Settings JSON", "backup restore saf clipboard schema", SettingsRoute.BACKUPS),
        SettingsSearchEntry("Setup Wizard & System Check", "onboarding nodes permissions walkthrough", SettingsRoute.WIZARD),
        SettingsSearchEntry("Module Registry & Roadmap", "enable disable calendar anki finance health rpg", SettingsRoute.WIZARD),
    )

    fun filter(query: String): List<SettingsSearchEntry> {
        val clean = query.trim().lowercase()
        return entries.filter { entry ->
            clean.isEmpty() ||
                entry.label.lowercase().contains(clean) ||
                entry.keywords.contains(clean) ||
                entry.route.title.lowercase().contains(clean)
        }
    }
}
