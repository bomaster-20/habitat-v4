package com.habitat.companion.v4.core.domain.friction

/** Lightweight filler-task detector returning a deadpan 0m roast (reused in Slice 2/3). */
object BumTaskRoast {
    private val FILLER_PHRASES = listOf(
        "doomscroll",
        "scroll tiktok",
        "scroll reels",
        "watch reels",
        "reels",
        "be a bum",
        "waste time",
        "refresh feed",
    )

    fun roastOrNull(taskTitle: String): String? {
        val lower = taskTitle.trim().lowercase()
        if (lower.isEmpty()) return null
        return if (FILLER_PHRASES.any { lower.contains(it) }) {
            "0 min awarded. Bold move trying to invoice filler time."
        } else {
            null
        }
    }
}
