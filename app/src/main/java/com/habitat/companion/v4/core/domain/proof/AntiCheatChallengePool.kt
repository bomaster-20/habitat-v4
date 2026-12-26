package com.habitat.companion.v4.core.domain.proof

import kotlin.random.Random

/**
 * Pure-Kotlin desk-friendly anti-cheat liveness challenges for live CameraX proof captures.
 */
object AntiCheatChallengePool {

    val challenges: List<String> = listOf(
        "Hold up 2 fingers next to your work",
        "Place a water bottle or cup in frame",
        "Put your left hand on the left side of your desk",
        "Show a pen or highlighter resting on your notes",
        "Make a thumbs-up next to your laptop or book",
        "Hold up 3 fingers beside the task evidence",
        "Show a calculator on screen or beside your notes",
        "Place your keys or glasses near the bottom edge",
        "Hold a closed fist next to your completed work",
        "Show an open palm beside the desk surface",
        "Rest a notebook spine or ruler diagonally across the corner",
        "Point your index finger at the main heading or question",
        "Show a watch or wrist on the right side of the frame",
        "Place a sticky note or small card near the work",
        "Hold up 1 finger beside the finished page or screen",
        "Make a peace sign just above your keyboard or book",
    )

    fun pickNext(current: String? = null, seed: Int? = null): String {
        val candidates = if (current == null || challenges.size <= 1) {
            challenges
        } else {
            challenges.filterNot { it == current }.ifEmpty { challenges }
        }
        val rng = if (seed != null) Random(seed) else Random.Default
        return candidates[rng.nextInt(candidates.size)]
    }
}
