package com.habitat.companion.v4.core.domain.mvi

/** Severity tones for typed in-place pill feedback (zero bottom Snackbars). */
enum class FeedbackSeverity { INFO, SUCCESS, WARNING, ERROR }

/** Single-shot expiring Undo token eliminating fragile string-prefix matching. */
class UndoToken(
    val id: String,
    val label: String = "Undo",
    val expiresAtElapsedMs: Long,
    private val onUndo: () -> Unit,
) {
    private var consumed = false

    fun tryConsume(nowElapsedMs: Long): Boolean {
        if (consumed || nowElapsedMs > expiresAtElapsedMs) return false
        consumed = true
        onUndo()
        return true
    }

    val isConsumed: Boolean get() = consumed
}

data class FeedbackEvent(
    val id: String,
    val text: String,
    val severity: FeedbackSeverity = FeedbackSeverity.INFO,
    val undoToken: UndoToken? = null,
    val ttlMs: Long = 1_800L,
)
