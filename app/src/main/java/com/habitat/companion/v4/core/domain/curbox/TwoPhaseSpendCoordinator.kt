package com.habitat.companion.v4.core.domain.curbox

/** Compile-time distinct Curbox API v7 group IDs (impossible to cross-pass). */
@JvmInline
value class FocusGroupId(val raw: String)

@JvmInline
value class BlockerGroupId(val raw: String)

@JvmInline
value class KeywordGroupId(val raw: String)

@JvmInline
value class GrayscaleGroupId(val raw: String)

enum class SpendPhase { PENDING_SPEND, COMMITTED, PENDING_DELAY, ROLLED_BACK }

data class SpendTransaction(
    val txId: String,
    val minutes: Int,
    val phase: SpendPhase,
    val note: String = "",
)

/**
 * Pure two-phase atomic economy spend state machine (Part A #6):
 * Reserve -> Confirm -> COMMITTED / PENDING_DELAY / ROLLED_BACK (zero burned minutes on failure!).
 */
object TwoPhaseSpendCoordinator {
    fun begin(txId: String, minutes: Int): SpendTransaction =
        SpendTransaction(txId = txId, minutes = minutes.coerceAtLeast(1), phase = SpendPhase.PENDING_SPEND)

    fun resolveFromCurboxResult(tx: SpendTransaction, rawResponse: String?): SpendTransaction {
        val resp = rawResponse?.trim().orEmpty()
        val upper = resp.uppercase()
        return when {
            resp.isEmpty() -> tx.copy(phase = SpendPhase.ROLLED_BACK, note = "No response from Curbox — refunded")
            upper == "OK" || upper.startsWith("OK:") || upper.contains("\"OK\"") ->
                tx.copy(phase = SpendPhase.COMMITTED, note = "Confirmed unlock")
            upper.contains("DELAY") || upper.contains("PENDING") || upper.contains("COOLDOWN") ->
                tx.copy(phase = SpendPhase.PENDING_DELAY, note = "Held behind Curbox change delay")
            upper.contains("UNKNOWN_COMMAND") || upper.contains("NOT_AUTHORIZED") || upper.contains("ERROR") || upper.contains("FAIL") ->
                tx.copy(phase = SpendPhase.ROLLED_BACK, note = "Curbox rejected ($resp) — refunded")
            else -> tx.copy(phase = SpendPhase.ROLLED_BACK, note = "Unrecognized reply ($resp) — refunded")
        }
    }

    fun deductedMinutes(tx: SpendTransaction): Int =
        if (tx.phase == SpendPhase.COMMITTED) tx.minutes else 0
}
