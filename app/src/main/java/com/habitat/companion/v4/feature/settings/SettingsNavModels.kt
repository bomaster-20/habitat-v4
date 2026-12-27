package com.habitat.companion.v4.feature.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.ui.graphics.vector.ImageVector

/** Exact 5-row Settings Hub structure (Slice 3.8b consolidation). */
enum class SettingsRoute(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val isFooter: Boolean = false,
) {
    STUDIO(
        title = "Customization Studio",
        subtitle = "Themes, fonts, backdrop, gestures, morphs & haptics",
        icon = Icons.Outlined.Palette,
    ),
    INTEGRATIONS(
        title = "Integrations",
        subtitle = "Curbox, Gemini BYOK, Tasks.org, rates & daily caps",
        icon = Icons.Outlined.Hub,
    ),
    FEATURES(
        title = "Features",
        subtitle = "Module toggles, Ledger tab, Voice Yap & roadmap",
        icon = Icons.Outlined.Extension,
    ),
    BACKUPS(
        title = "Data & Proof Log",
        subtitle = "Full proof history, filters, deletion & JSON backup",
        icon = Icons.Outlined.Backup,
    ),
    HELP(
        title = "Setup & Help",
        subtitle = "5-step guided check & system honesty notes",
        icon = Icons.AutoMirrored.Outlined.HelpOutline,
        isFooter = true,
    ),
}

data class SettingsSearchEntry(
    val label: String,
    val keywords: String,
    val route: SettingsRoute,
)

object SettingsSearchIndex {
    val entries: List<SettingsSearchEntry> = listOf(
        SettingsSearchEntry("24 Curated Themes & Color Wheel", "theme gallery hex seed wheel harmony reroll lock undo amoled", SettingsRoute.STUDIO),
        SettingsSearchEntry("Corner Mesh, Aurora & Seasonal Corners", "backdrop gradient opacity snow leaves petals sparks", SettingsRoute.STUDIO),
        SettingsSearchEntry("Bundled Fonts & Home Hero Preset", "inter newsreader jetbrains jakarta space lora ttf otf vault ticket bento", SettingsRoute.STUDIO),
        SettingsSearchEntry("Navigation, Gestures & Status Contractions", "pill rail gear double-tap long-press cb gm tk camera flip", SettingsRoute.STUDIO),
        SettingsSearchEntry("Icon Morph Curve, Boat-Tilt & Haptics", "skew elastic mechanical dial tilt whisper vibration test pad", SettingsRoute.STUDIO),
        SettingsSearchEntry("Celebrations, Collapse Delay & Snapshots", "tier pulse kinetic burst personality vibe code reset", SettingsRoute.STUDIO),
        SettingsSearchEntry("Curbox Option C & Permissions", "discover bind unlock condition camera mic notifications", SettingsRoute.INTEGRATIONS),
        SettingsSearchEntry("Gemini BYOK API Key & Model", "secret vault keystore ping flash lite custom model", SettingsRoute.INTEGRATIONS),
        SettingsSearchEntry("Tasks.org Dual-Provider Sync", "org.tasks opentasks google tasks conflict winner", SettingsRoute.INTEGRATIONS),
        SettingsSearchEntry("Economy Mode, Rates & Daily Caps", "exam bottleneck normal release proof payout labs lectures anki", SettingsRoute.INTEGRATIONS),
        SettingsSearchEntry("Show Ledger Tab & Module Toggles", "ledger hide tab voice yap language roadmap rpg", SettingsRoute.FEATURES),
        SettingsSearchEntry("Export / Import Settings JSON", "backup restore saf clipboard schema v2", SettingsRoute.BACKUPS),
        SettingsSearchEntry("Guided Setup Wizard & Help", "onboarding nodes permissions walkthrough", SettingsRoute.HELP),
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
