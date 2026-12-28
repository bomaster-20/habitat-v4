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
        subtitle = "Gemini & AI, Curbox, Calendar & OS permissions",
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
    val targetDeck: String? = null,
    val focusAnchorId: String? = null,
)

object SettingsSearchIndex {
    val entries: List<SettingsSearchEntry> = listOf(
        SettingsSearchEntry("Themes, AMOLED Mesh & Gradient Strength", "theme gallery hex seed wheel harmony reroll lock undo amoled gradient mesh opacity strength", SettingsRoute.STUDIO, "VIBE", "studio_vibe"),
        SettingsSearchEntry("Corner Mesh, Aurora & Seasonal Corners", "backdrop gradient opacity strength snow leaves petals sparks blur frost", SettingsRoute.STUDIO, "SCENE", "studio_scene"),
        SettingsSearchEntry("Bundled Fonts & Home Hero Preset", "inter newsreader jetbrains jakarta space lora ttf otf vault ticket bento", SettingsRoute.STUDIO, "TYPE", "studio_type"),
        SettingsSearchEntry("Navigation Bar, Slim Bar, Progress Bar & Gestures", "bar nav pill slim bar auto hide scroll rail gear teeth double-tap long-press cb gm cl camera flip progress waveform", SettingsRoute.STUDIO, "CHROME", "studio_chrome"),
        SettingsSearchEntry("Icon Morph Curve, Gear Teeth, Boat-Tilt & Haptics", "gear teeth morph search skew elastic mechanical dial tilt whisper vibration test pad swipe", SettingsRoute.STUDIO, "FEEL", "studio_feel"),
        SettingsSearchEntry("Celebrations, App Icons, Collapse Delay & Snapshots", "tier pulse kinetic burst implode explode shard icon launcher pixel personality vibe code reset heatmap", SettingsRoute.STUDIO, "ICON", "studio_icon"),
        SettingsSearchEntry("Gemini & AI Key, Model Presets & Ping", "gemini api key byok secret vault keystore ping flash lite hydrogen custom model strictness payout fail micro", SettingsRoute.INTEGRATIONS, focusAnchorId = "gemini_card"),
        SettingsSearchEntry("Gemini Quota, RPD Budget & 768px OCR", "quota rpd budget 429 reset ocr 768 compression tokens cost", SettingsRoute.INTEGRATIONS, focusAnchorId = "gemini_quota"),
        SettingsSearchEntry("Curbox Gatekeeper & Focus Lock", "curbox discover bind unlock condition focus group tamper watchdog diagnostic", SettingsRoute.INTEGRATIONS, focusAnchorId = "curbox_card"),
        SettingsSearchEntry("Calendar Read/Write & Default Write Calendar", "calendar event lecture exam lab write default overlap agenda", SettingsRoute.INTEGRATIONS, focusAnchorId = "calendar_card"),
        SettingsSearchEntry("Economy Mode, Rates & Daily Caps", "exam bottleneck normal release proof payout labs lectures anki bank", SettingsRoute.INTEGRATIONS, focusAnchorId = "gemini_card"),
        SettingsSearchEntry("Tasks Defaults, Repeating Tasks, Tags & Voice Yap", "tasks repeat weekly gain voice yap mic split subtask tag preset language", SettingsRoute.FEATURES, focusAnchorId = "tasks_defaults"),
        SettingsSearchEntry("Show Ledger Tab & Module Toggles", "ledger hide tab roadmap rpg heatmap", SettingsRoute.FEATURES, focusAnchorId = "features_nav"),
        SettingsSearchEntry("Export / Import Settings JSON & Proof Log", "backup restore saf clipboard schema v2 room v6 proof history", SettingsRoute.BACKUPS),
        SettingsSearchEntry("Guided Setup Wizard & Help", "onboarding nodes permissions walkthrough version", SettingsRoute.HELP),
    )

    fun filter(query: String): List<SettingsSearchEntry> {
        val tokens = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (tokens.isEmpty()) return entries
        return entries.filter { entry ->
            val haystack = "${entry.label} ${entry.keywords} ${entry.route.title}".lowercase()
            tokens.all { token -> haystack.contains(token) }
        }
    }
}
