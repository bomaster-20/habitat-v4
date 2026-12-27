package com.habitat.companion.v4.core.domain.copy

import kotlinx.serialization.Serializable

/** Controls app voice tone across headers, CTAs, empty states, and roasts. */
@Serializable
enum class HabitatPersonality(val label: String, val summary: String) {
    PLAYFUL_BUM_TIME("Playful", "Sharp, self-aware Bum Time humor."),
    CRISP_TACTICAL("Tactical", "Mission-control precision, zero fluff."),
    DRY_BLUNT("Dry & Blunt", "Deadpan honesty when you procrastinate."),
    MINIMAL("Minimal", "Ultra-clean labels with fewest words."),
}

data class CopyPack(
    val bankTitle: String,
    val bankSheetCta: String,
    val focusCtaLabel: (Int) -> String,
    val emptyTasksHeadline: String,
    val emptyTasksBody: String,
    val emptyProofsHeadline: String,
    val bumRoastLine: String,
    val frictionTitle: String,
    val yapHint: String,
)

object PersonalityCopy {
    fun forTone(tone: HabitatPersonality): CopyPack = when (tone) {
        HabitatPersonality.PLAYFUL_BUM_TIME -> CopyPack(
            bankTitle = "Bum Time Bank",
            bankSheetCta = "Spend Bum Time",
            focusCtaLabel = { m -> "Lock In · ${m}m" },
            emptyTasksHeadline = "Clean board.",
            emptyTasksBody = "Add one real task or yap it out before Bum Time wins.",
            emptyProofsHeadline = "Zero receipts yet",
            bumRoastLine = "Nice try. That earns exactly 0m of Bum Time.",
            frictionTitle = "Hold up — 30s gut check",
            yapHint = "Yap freely… pauses won't cut you off.",
        )
        HabitatPersonality.CRISP_TACTICAL -> CopyPack(
            bankTitle = "Time Bank",
            bankSheetCta = "Authorize Unlock",
            focusCtaLabel = { m -> "Engage · ${m}m" },
            emptyTasksHeadline = "Queue clear",
            emptyTasksBody = "Capture next objective via text or voice.",
            emptyProofsHeadline = "No verifications logged",
            bumRoastLine = "Low-signal item flagged. Reward: 0m.",
            frictionTitle = "Rule loosening confirmation",
            yapHint = "Dictate task details continuously.",
        )
        HabitatPersonality.DRY_BLUNT -> CopyPack(
            bankTitle = "Earned Minutes",
            bankSheetCta = "Cash Out",
            focusCtaLabel = { m -> "Focus · ${m}m" },
            emptyTasksHeadline = "Nothing here.",
            emptyTasksBody = "Either you finished everything or you're avoiding it.",
            emptyProofsHeadline = "No proof submitted.",
            bumRoastLine = "You know that wasn't real work. 0m.",
            frictionTitle = "Sure you want to make this easier?",
            yapHint = "Say what needs doing.",
        )
        HabitatPersonality.MINIMAL -> CopyPack(
            bankTitle = "Bank",
            bankSheetCta = "Unlock",
            focusCtaLabel = { m -> "Start · ${m}m" },
            emptyTasksHeadline = "No tasks",
            emptyTasksBody = "Tap + or mic to add.",
            emptyProofsHeadline = "No proofs",
            bumRoastLine = "0m awarded.",
            frictionTitle = "Confirm change",
            yapHint = "Listening…",
        )
    }
}
