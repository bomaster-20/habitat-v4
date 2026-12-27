package com.habitat.companion.v4.core.domain.model

import kotlinx.serialization.Serializable

/** Morph physics curve selector (icon morphing is permanently ON; users tune feel, not toggle). */
@Serializable
enum class IconMorphCurve(val label: String, val damping: Float, val stiffness: Float, val durationMs: Int) {
    CRISP_SNAP("Crisp Snap", 0.86f, 680f, 200),
    ELASTIC_EXPRESSIVE("Elastic", 0.56f, 440f, 280),
    MECHANICAL_DETENT("Mechanical", 0.78f, 620f, 240),
}

/** Subtle GPU-only 3D boat-tilt strength (WHISPER is default — never dizzying). */
@Serializable
enum class BoatTiltStrength(val label: String, val maxDeg: Float, val sinkScale: Float) {
    OFF("Off", 0f, 1.0f),
    WHISPER("Whisper", 2.2f, 0.985f),
    BALANCED("Balanced", 3.8f, 0.975f),
    TILT_HEAVY("Tilt-Heavy", 5.5f, 0.965f),
}

/** Subtle screen-corner seasonal particles with zero allocations inside onDraw. */
@Serializable
enum class SeasonalEffectMode(val label: String) {
    OFF("Off"),
    AUTO_BY_MONTH("Auto by Month"),
    SNOWFLAKES("Snowflakes"),
    AUTUMN_LEAVES("Autumn Leaves"),
    SPRING_PETALS("Spring Petals"),
    SUMMER_SPARKS("Summer Sparks"),
}

/** Pure-Kotlin month resolver for AUTO_BY_MONTH using HabitatClock. */
object SeasonalEffectResolver {
    fun resolve(mode: SeasonalEffectMode, monthValue: Int): SeasonalEffectMode = when (mode) {
        SeasonalEffectMode.AUTO_BY_MONTH -> when (monthValue) {
            12, 1, 2 -> SeasonalEffectMode.SNOWFLAKES
            3, 4, 5 -> SeasonalEffectMode.SPRING_PETALS
            6, 7, 8 -> SeasonalEffectMode.SUMMER_SPARKS
            else -> SeasonalEffectMode.AUTUMN_LEAVES
        }
        else -> mode
    }
}

/** Home Hero card style — swapped strictly inside Customization Studio -> Section 3. */
@Serializable
enum class HeroCardPreset(val label: String, val summary: String) {
    LIVING_VAULT_ARC("Living Vault Arc", "Asymmetric arc gauge, liquid piggy pill & button dock"),
    EDITORIAL_SERIF_TICKET("Editorial Serif Ticket", "High-contrast serif numeral ticket with hairline divider"),
    COMPACT_SPLIT_BENTO("Compact Split Bento", "High-density dual-column M3E split tile"),
}

/** Header inline readiness indicator style (replaces stoplight dots completely). */
@Serializable
enum class StatusClusterMode(val label: String) {
    CONTRACTIONS("Contractions"),
    LABELED("Labeled"),
    HIDDEN("Hidden"),
}

/** Per-channel hardware haptics toggles registered in SettingSpecRegistry. */
@Serializable
data class HapticChannelConfig(
    val dialTicks: Boolean = true,
    val cardTouches: Boolean = true,
    val taskComplete: Boolean = true,
    val tabGestures: Boolean = true,
    val cameraSnaps: Boolean = true,
    val celebrations: Boolean = true,
)

/** Customizable Double-Tap & Long-Press targets for all 4 navigation tabs. */
@Serializable
enum class TabGestureAction(val label: String) {
    NONE("None"),
    FOCUS_DIAL("Focus Dial"),
    USE_BUM_TIME("Use Bum Time"),
    JUMP_TO_FROG("Jump to Top / Frog"),
    VOICE_YAP("Voice Yap"),
    CAMERA_1_1("Camera 1:1"),
    PROOF_VAULT("Proof Vault"),
    SETTINGS_ROOT("Settings Root"),
    GLOBAL_SEARCH("Global Search"),
}

@Serializable
data class TabGestureMap(
    val homeDoubleTap: TabGestureAction = TabGestureAction.FOCUS_DIAL,
    val homeLongPress: TabGestureAction = TabGestureAction.USE_BUM_TIME,
    val tasksDoubleTap: TabGestureAction = TabGestureAction.JUMP_TO_FROG,
    val tasksLongPress: TabGestureAction = TabGestureAction.VOICE_YAP,
    val proofsDoubleTap: TabGestureAction = TabGestureAction.CAMERA_1_1,
    val proofsLongPress: TabGestureAction = TabGestureAction.PROOF_VAULT,
) {
    // Settings gestures are locked to Double-Tap -> Root Menu, Long-Press -> Global Search (morph gear->lens).
    val settingsDoubleTap: TabGestureAction get() = TabGestureAction.SETTINGS_ROOT
    val settingsLongPress: TabGestureAction get() = TabGestureAction.GLOBAL_SEARCH

    fun doubleTapFor(route: String): TabGestureAction = when (route) {
        "home" -> homeDoubleTap
        "tasks" -> tasksDoubleTap
        "proofs" -> proofsDoubleTap
        "settings" -> settingsDoubleTap
        else -> TabGestureAction.NONE
    }

    fun longPressFor(route: String): TabGestureAction = when (route) {
        "home" -> homeLongPress
        "tasks" -> tasksLongPress
        "proofs" -> proofsLongPress
        "settings" -> settingsLongPress
        else -> TabGestureAction.NONE
    }
}

/** Honest Tiered Celebration policy (zero fake mascot toggles). */
@Serializable
enum class CelebrationTier {
    CARD_PULSE,     // Tier 1: Simple tasks (localized rim sweep + tick burst + +Xm roll)
    KINETIC_BURST,  // Tier 2: Proofs, Focus blocks & Frog (full-screen M3E geometric burst)
}

@Serializable
enum class TaskCelebrationMode(val label: String) {
    CARD_PULSE("Card Pulse"),
    TOAST_ONLY("Minimal Toast"),
}

object CelebrationPolicy {
    fun tierFor(event: CelebrationEvent): CelebrationTier = when (event) {
        CelebrationEvent.SIMPLE_TASK -> CelebrationTier.CARD_PULSE
        CelebrationEvent.PROOF_PASS,
        CelebrationEvent.FOCUS_COMPLETE,
        CelebrationEvent.FROG_COMPLETE,
        CelebrationEvent.MANUAL_PREVIEW_BURST,
        -> CelebrationTier.KINETIC_BURST
    }
}

enum class CelebrationEvent {
    SIMPLE_TASK,
    PROOF_PASS,
    FOCUS_COMPLETE,
    FROG_COMPLETE,
    MANUAL_PREVIEW_BURST,
}

/** Snap detents for continuous drag-to-resize CameraX Proof Window. */
@Serializable
enum class CameraSnapDetent(val label: String) {
    COMPACT("Compact"),
    SQUARE_1_1("1:1 Square"),
    FULL("Full Studio"),
}

object CameraProofSnapMath {
    const val COMPACT_HEIGHT_DP = 180f
    const val MIN_HEIGHT_DP = 160f

    fun squareHeightDp(containerWidthDp: Float): Float =
        (containerWidthDp - 24f).coerceIn(280f, 520f)

    fun fullHeightDp(containerHeightDp: Float): Float =
        (containerHeightDp - 56f).coerceAtLeast(520f)

    fun heightForDetent(
        detent: CameraSnapDetent,
        containerWidthDp: Float,
        containerHeightDp: Float,
    ): Float = when (detent) {
        CameraSnapDetent.COMPACT -> COMPACT_HEIGHT_DP
        CameraSnapDetent.SQUARE_1_1 -> squareHeightDp(containerWidthDp)
        CameraSnapDetent.FULL -> fullHeightDp(containerHeightDp)
    }

    /** Resolves nearest detent factoring in vertical drag flick velocity (px/s upward negative). */
    fun snapDetent(
        currentHeightDp: Float,
        velocityDpPerSecUp: Float,
        containerWidthDp: Float,
        containerHeightDp: Float,
    ): CameraSnapDetent {
        val compactH = heightForDetent(CameraSnapDetent.COMPACT, containerWidthDp, containerHeightDp)
        val squareH = heightForDetent(CameraSnapDetent.SQUARE_1_1, containerWidthDp, containerHeightDp)
        val fullH = heightForDetent(CameraSnapDetent.FULL, containerWidthDp, containerHeightDp)
        val projected = (currentHeightDp + velocityDpPerSecUp * 0.14f).coerceIn(compactH, fullH)
        val targets = listOf(
            CameraSnapDetent.COMPACT to compactH,
            CameraSnapDetent.SQUARE_1_1 to squareH,
            CameraSnapDetent.FULL to fullH,
        )
        return targets.minByOrNull { kotlin.math.abs(it.second - projected) }?.first ?: CameraSnapDetent.SQUARE_1_1
    }
}
