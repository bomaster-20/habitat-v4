package com.habitat.companion.v4.core.domain.settings

import com.habitat.companion.v4.core.domain.friction.FrictionRuleRegistry
import kotlinx.serialization.Serializable

@Serializable
enum class SettingSection(val label: String, val order: Int) {
    VIBE_GALLERY("Full-Vibe Presets", 1),
    COLOR_HARMONY("Base Mode & Color", 2),
    TYPOGRAPHY("Typography & Contrast", 3),
    BACKDROP("Backdrop & Gradient", 4),
    NAVIGATION("Navigation & Chrome", 5),
    MOTION("Motion & Haptics", 6),
    ICON_MORPH("Icon Morph Playground", 7),
    PROGRESS_BARS("Progress Bar Style", 8),
    CELEBRATIONS("Celebrations", 9),
    FOCUS_DIAL("Focus Dial", 10),
    SPEECH_YAP("Voice Yap Window", 11),
    PERSONALITY("Voice & Personality", 12),
    SNAPSHOTS("Vibe Snapshots & Code", 13),
    RESET("Reset & Safety", 14),
    ECONOMY("Economy & Caps", 15),
    INTEGRATIONS("Modules & Integrations", 16),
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
 * and Studio section counts.
 */
object SettingSpecRegistry {
    val all: List<SettingSpec> = listOf(
        SettingSpec("vibe_gallery", "24 Full-Vibe Presets", SettingSection.VIBE_GALLERY, "Curated palettes, fonts, corners & motion combos", listOf("vibe", "theme", "preset", "gallery", "24")),
        SettingSpec("base_mode", "Base Mode (System/Light/Dark/AMOLED)", SettingSection.COLOR_HARMONY, "Switch surface polarity & pure black OLED", listOf("dark", "light", "amoled", "oled", "mode")),
        SettingSpec("color_scope", "Color Scope (Unified / Per-tab)", SettingSection.COLOR_HARMONY, "One palette or distinct tab accents", listOf("scope", "unified", "per-tab", "accent")),
        SettingSpec("custom_seed_hex", "Custom Seed Hex & Harmony", SettingSection.COLOR_HARMONY, "Pick hex color, hue wheel & harmony style", listOf("hex", "seed", "color", "wheel", "harmony", "reroll")),
        SettingSpec("font_pairing", "Font Pairing (8 Styles + TTF)", SettingSection.TYPOGRAPHY, "Choose distinct display/body font pairings or import TTF/OTF", listOf("font", "typography", "serif", "mono", "ttf", "otf")),
        SettingSpec("text_scale", "Text Scale & Letter Spacing", SettingSection.TYPOGRAPHY, "0.85x–1.30x scale, spacing delta, bold headings", listOf("text", "scale", "size", "spacing", "bold", "readability")),
        SettingSpec("high_contrast_text", "High Contrast Text (7:1)", SettingSection.TYPOGRAPHY, "Boost ink floor from WCAG AA 4.5:1 to AAA 7.0:1", listOf("contrast", "wcag", "accessibility", "black text")),
        SettingSpec("backdrop_gradient", "Animated Backdrop & Intensity", SettingSection.BACKDROP, "Toggle radial orbs/aurora and tune glow alpha", listOf("gradient", "backdrop", "aurora", "orb", "glow")),
        SettingSpec("nav_bar_style", "Nav Bar Style & Hide Ledger", SettingSection.NAVIGATION, "Detached pill, floating pill, docked, rail & 3/4 tab mode", listOf("nav", "pill", "ledger", "bar", "docked", "rail")),
        SettingSpec("gear_gesture", "Settings Gear Search Gesture", SettingSection.NAVIGATION, "Double-tap or long-press gear to morph into search", listOf("gear", "search", "double-tap", "long-press")),
        SettingSpec("auto_hide_chrome", "Smart Auto-Hide Chrome", SettingSection.NAVIGATION, "Hide status cluster and bottom nav while scrolling", listOf("autohide", "scroll", "chrome", "status")),
        SettingSpec("motion_scale", "Motion Scale & Simple Mode", SettingSection.MOTION, "Master 0x–1.5x physics scale & reduced motion override", listOf("motion", "animation", "speed", "simple", "reduced")),
        SettingSpec("haptic_strength", "Haptic Feedback Strength", SettingSection.MOTION, "Off, Soft, Medium, or Crisp tactile snaps", listOf("haptics", "vibrate", "tick", "feedback")),
        SettingSpec("page_transition", "Page Transition Style", SettingSection.MOTION, "Shared axis, depth zoom, or clean crossfade", listOf("transition", "pager", "swipe", "parallax")),
        SettingSpec("icon_morph", "Icon Morph Playground", SettingSection.ICON_MORPH, "Preview 8 morphing icons including live Mic", listOf("icon", "morph", "mic", "gear", "playground")),
        SettingSpec("progress_style", "Progress Bar Style (6)", SettingSection.PROGRESS_BARS, "Wavy, Solid Pill, Segmented, Hairline, Glow, Dots", listOf("progress", "wavy", "bar", "indicator", "style")),
        SettingSpec("celebration_style", "Celebrations (8 Bursts)", SettingSection.CELEBRATIONS, "Pick confetti/particle style & preview live", listOf("celebration", "confetti", "burst", "mascot", "pixel")),
        SettingSpec("dial_cap_minutes", "Focus Dial Cap & Tick Step", SettingSection.FOCUS_DIAL, "60/90/120m max cap and 1m/5m/15m snapping", listOf("dial", "focus", "cap", "tick", "minutes")),
        SettingSpec("speech_yap", "Voice Yap Language & Loop", SettingSection.SPEECH_YAP, "EN / AR / Auto, auto-restart & AI cleanup", listOf("voice", "yap", "speech", "mic", "arabic", "english")),
        SettingSpec("personality", "Voice & Personality", SettingSection.PERSONALITY, "Playful, Tactical, Dry & Blunt, or Minimal copy", listOf("personality", "tone", "copy", "roast", "voice")),
        SettingSpec("vibe_snapshots", "Saved Vibe Snapshots & Code", SettingSection.SNAPSHOTS, "Save up to 8 custom setups and share JSON code", listOf("snapshot", "preset", "export", "import", "vibe code")),
        SettingSpec("reset_studio", "Reset Studio / Wipe Settings", SettingSection.RESET, "Per-section reset or full appearance reset", listOf("reset", "wipe", "default", "restore"), frictionRuleId = FrictionRuleRegistry.DESTRUCTIVE_WIPE),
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
    )

    fun count(): Int = all.size
    fun guardedCount(): Int = all.count { it.isGuarded }
    fun bySection(section: SettingSection): List<SettingSpec> = all.filter { it.section == section }
    fun forKey(key: String): SettingSpec? = all.firstOrNull { it.key == key }
}
