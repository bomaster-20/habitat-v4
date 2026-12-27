package com.habitat.companion.v4.core.domain.settings

import com.habitat.companion.v4.core.domain.friction.FrictionRuleRegistry
import kotlinx.serialization.Serializable

@Serializable
enum class SettingSection(val label: String, val order: Int) {
    THEME_COLORS("1 · Theme & Colors", 1),
    BACKGROUND_SEASONAL("2 · Background & Seasonal", 2),
    TYPOGRAPHY_CARDS("3 · Typography & Card Style", 3),
    NAVIGATION_GESTURES("4 · Navigation, Gestures & Status", 4),
    MOTION_HAPTICS("5 · Motion, Dial, Boat-Tilt & Haptics", 5),
    CELEBRATIONS_PRESETS("6 · Celebrations, Personality & Presets", 6),
    ECONOMY("Integrations · Rates & Caps", 7),
    INTEGRATIONS("Integrations", 8),
}

@Serializable
data class SettingSpec(
    val key: String,
    val title: String,
    val section: SettingSection,
    val summary: String,
    val searchKeywords: List<String>,
    val includedInBackup: Boolean = true,
    val frictionRuleId: String? = null,
) {
    val isGuarded: Boolean get() = frictionRuleId != null
}

/**
 * Single typed registry driving Global Search, Backup verification, Friction badges,
 * and the 6 consolidated Customization Studio sections.
 */
object SettingSpecRegistry {
    val all: List<SettingSpec> = listOf(
        SettingSpec("vibe_gallery", "24 Curated Themes Gallery", SettingSection.THEME_COLORS, "V2 AA gallery cards with search, filters & color wheel", listOf("vibe", "theme", "preset", "gallery", "24", "paper", "editorial")),
        SettingSpec("base_mode", "Display Mode (Auto/Light/Dark/AMOLED)", SettingSection.THEME_COLORS, "Switch surface polarity & pure black OLED", listOf("dark", "light", "amoled", "oled", "mode")),
        SettingSpec("color_scope", "Theme Behavior & Color Scope", SettingSection.THEME_COLORS, "Locked, Tab Vibes, Weekly Reroll, or Follow Mode", listOf("scope", "unified", "per-tab", "accent", "rotation")),
        SettingSpec("custom_seed_hex", "Custom Seed Hex & Palette Style", SettingSection.THEME_COLORS, "Pick hex color, HSV wheel, 5 harmonies & undo", listOf("hex", "seed", "color", "wheel", "harmony", "reroll")),
        SettingSpec("backdrop_gradient", "Corner Mesh Glow & Drifting Aurora", SettingSection.BACKGROUND_SEASONAL, "Blend corner mesh & aurora independently with speed", listOf("gradient", "backdrop", "aurora", "mesh", "glow", "card opacity")),
        SettingSpec("seasonal_corners", "Seasonal Corner Effects", SettingSection.BACKGROUND_SEASONAL, "Off, Auto by Month, Snowflakes, Leaves, Petals, Sparks", listOf("seasonal", "snow", "leaves", "petals", "sparks", "corners")),
        SettingSpec("font_pairing", "Bundled Font Pairings (6 TTF + Custom)", SettingSection.TYPOGRAPHY_CARDS, "Inter, Newsreader, JetBrains Mono, Jakarta, Space Grotesk, Lora", listOf("font", "typography", "serif", "mono", "ttf", "otf", "inter", "newsreader")),
        SettingSpec("text_scale", "Text Scale, Tracking & Bold Headings", SettingSection.TYPOGRAPHY_CARDS, "0.85x–1.30x scale, spacing delta & tabular numerals", listOf("text", "scale", "size", "spacing", "bold", "tnum")),
        SettingSpec("high_contrast_text", "Contrast Floor (4.5:1 / 7:1)", SettingSection.TYPOGRAPHY_CARDS, "Boost ink floor from WCAG AA 4.5:1 to AAA 7.0:1", listOf("contrast", "wcag", "accessibility")),
        SettingSpec("hero_card_preset", "Home Hero Card Preset", SettingSection.TYPOGRAPHY_CARDS, "Living Vault Arc, Editorial Serif Ticket, or Compact Bento", listOf("hero", "vault", "ticket", "bento", "home")),
        SettingSpec("card_style", "Card Shape, Opacity & Density", SettingSection.TYPOGRAPHY_CARDS, "Corner roundness, glass opacity & layout density", listOf("card", "corner", "roundness", "density", "opacity")),
        SettingSpec("nav_bar_style", "Nav Chrome & Hide Ledger", SettingSection.NAVIGATION_GESTURES, "Auto Rail/Pill, Detached Pill, Unified Pill, Docked, Rail", listOf("nav", "pill", "rail", "ledger", "bar", "docked")),
        SettingSpec("status_cluster_mode", "Status Contraction Mode", SettingSection.NAVIGATION_GESTURES, "Contractions (CB/GM/TK), Labeled, or Hidden", listOf("status", "contraction", "cb", "gm", "tk", "header")),
        SettingSpec("tab_gestures", "All-Tab Double-Tap & Long-Press", SettingSection.NAVIGATION_GESTURES, "Customize Home, Tasks & Proofs; Settings locked to Root/Search", listOf("gesture", "double-tap", "long-press", "gear", "search", "tab")),
        SettingSpec("camera_window", "Camera Double-Tap Flip & Default Snap", SettingSection.NAVIGATION_GESTURES, "Double-tap feed to flip lens & pick default drag height", listOf("camera", "flip", "1:1", "snap", "drag")),
        SettingSpec("auto_hide_chrome", "Smart Auto-Hide Chrome", SettingSection.NAVIGATION_GESTURES, "Hide status cluster and bottom nav while scrolling", listOf("autohide", "scroll", "chrome", "status")),
        SettingSpec("icon_morph_curve", "Icon Morph Curve & Skew Strength", SettingSection.MOTION_HAPTICS, "Permanently ON — tune Crisp, Elastic, or Mechanical skew", listOf("icon", "morph", "skew", "curve", "gear", "lens")),
        SettingSpec("progress_style", "Global Progress Bar Style (6)", SettingSection.MOTION_HAPTICS, "Wavy, Solid Pill, Segmented, Hairline, Glow, Dots", listOf("progress", "wavy", "bar", "indicator", "style")),
        SettingSpec("dial_cap_minutes", "Focus Dial Cap & Tick Step", SettingSection.MOTION_HAPTICS, "60/90/120m max cap and 1m/5m/15m snapping", listOf("dial", "focus", "cap", "tick", "minutes")),
        SettingSpec("boat_tilt_strength", "3D Boat-Tilt Strength", SettingSection.MOTION_HAPTICS, "GPU press tilt: Off, Whisper (default), Balanced, Heavy", listOf("tilt", "boat", "3d", "whisper", "card")),
        SettingSpec("motion_scale", "Motion Scale & Page Transitions", SettingSection.MOTION_HAPTICS, "Master 0x–1.5x physics scale, Simple Mode & transitions", listOf("motion", "animation", "speed", "simple", "transition")),
        SettingSpec("haptic_strength", "Hardware Haptics & 6 Channels", SettingSection.MOTION_HAPTICS, "Off/Light/Medium/Heavy, VibrationEffect channels & test pad", listOf("haptics", "vibrate", "tick", "feedback", "diagnostic")),
        SettingSpec("celebration_style", "Tiered Celebrations (Card & Kinetic)", SettingSection.CELEBRATIONS_PRESETS, "Simple task card pulse & full-screen Proof/Focus/Frog burst", listOf("celebration", "confetti", "burst", "ribbon", "pulse")),
        SettingSpec("task_collapse_delay", "Task Collapse Delay", SettingSection.CELEBRATIONS_PRESETS, "Instant, 0.4s, 0.6s (default), or 0.9s done hold", listOf("collapse", "delay", "task", "done")),
        SettingSpec("personality", "Voice & Personality", SettingSection.CELEBRATIONS_PRESETS, "Playful, Tactical, Dry & Blunt, or Minimal copy", listOf("personality", "tone", "copy", "roast", "voice")),
        SettingSpec("vibe_snapshots", "Saved Vibe Snapshots & Code", SettingSection.CELEBRATIONS_PRESETS, "Save up to 8 custom setups and share JSON code", listOf("snapshot", "preset", "export", "import", "vibe code")),
        SettingSpec("reset_studio", "Reset Studio / Wipe Settings", SettingSection.CELEBRATIONS_PRESETS, "Per-section reset or full appearance reset", listOf("reset", "wipe", "default", "restore"), frictionRuleId = FrictionRuleRegistry.DESTRUCTIVE_WIPE),
        SettingSpec("economy_mode", "Economy Mode", SettingSection.ECONOMY, "Exam Bottleneck, Normal, or Post-Exam Release", listOf("economy", "exam", "release", "mode"), frictionRuleId = FrictionRuleRegistry.ECONOMY_MODE),
        SettingSpec("daily_caps", "Daily Category Earn Caps", SettingSection.ECONOMY, "Max minutes minted per Labs, Lectures, Tasks, Anki", listOf("cap", "daily", "labs", "lectures", "tasks", "anki"), frictionRuleId = FrictionRuleRegistry.DAILY_CAP),
        SettingSpec("proof_payouts", "Proof Payout Minutes", SettingSection.ECONOMY, "Quick, Deep, and Heavy verified proof rewards", listOf("payout", "proof", "quick", "deep", "heavy", "minutes"), frictionRuleId = FrictionRuleRegistry.PROOF_PAYOUT),
        SettingSpec("proof_fail_minutes", "FAIL Proof Payout", SettingSection.ECONOMY, "Minutes granted when Gemini fails a proof", listOf("fail", "proof", "penalty"), frictionRuleId = FrictionRuleRegistry.PROOF_FAIL_PAYOUT),
        SettingSpec("proof_strictness", "Gemini Proof Strictness", SettingSection.ECONOMY, "Strictness threshold for photo proof checks", listOf("strictness", "gemini", "proof", "lenient"), frictionRuleId = FrictionRuleRegistry.PROOF_STRICTNESS),
        SettingSpec("proof_verification", "AI Proof Verification Toggle", SettingSection.ECONOMY, "Require Gemini grading before banking minutes", listOf("verification", "gemini", "ai", "proof"), frictionRuleId = FrictionRuleRegistry.PROOF_VERIFICATION_TOGGLE),
        SettingSpec("subtask_payout", "Subtask Micro-Payouts", SettingSection.ECONOMY, "Optional small credit per checked subtask", listOf("subtask", "micro", "payout"), frictionRuleId = FrictionRuleRegistry.SUBTASK_PAYOUT),
        SettingSpec("curbox_unlock_condition", "Curbox Unlock Gate", SettingSection.INTEGRATIONS, "Manage habitat_timebank_v1 registration", listOf("curbox", "unlock", "condition", "gate"), frictionRuleId = FrictionRuleRegistry.CURBOX_REMOVE_CONDITION),
        SettingSpec("gemini_api_key", "Gemini BYOK API Key", SettingSection.INTEGRATIONS, "Encrypted in AndroidKeyStore (never backed up)", listOf("gemini", "api", "key", "byok", "vault"), includedInBackup = false),
        SettingSpec("tasks_org_sync", "Tasks.org Dual-Provider Sync", SettingSection.INTEGRATIONS, "Select providers, conflict winner & pull tasks", listOf("tasks", "tasks.org", "opentasks", "google tasks", "sync")),
        SettingSpec("calendar_sync", "Calendar & Agenda (R/W)", SettingSection.INTEGRATIONS, "Read/write CalendarContract, writable picker & list routing", listOf("calendar", "agenda", "events", "schedule", "write")),
        SettingSpec("calendar_focus_autolog", "Auto-Log Focus to Calendar", SettingSection.INTEGRATIONS, "Log finished Focus sessions into a linked calendar", listOf("focus", "calendar", "log", "auto-log"), frictionRuleId = FrictionRuleRegistry.DISABLE_AUTO_FOCUS_CALENDAR_LOG),
        SettingSpec("app_icon_picker", "Adaptive Launcher Icon (9 Marks)", SettingSection.THEME_COLORS, "H-Matrix default + 8 minimal-geometric marks", listOf("icon", "launcher", "matrix", "badge", "adaptive")),
    )

    fun count(): Int = all.size
    fun guardedCount(): Int = all.count { it.isGuarded }
    fun bySection(section: SettingSection): List<SettingSpec> = all.filter { it.section == section }
    fun forKey(key: String): SettingSpec? = all.firstOrNull { it.key == key }
}
