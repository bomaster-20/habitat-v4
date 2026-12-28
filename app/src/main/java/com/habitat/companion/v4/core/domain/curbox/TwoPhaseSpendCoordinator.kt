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
            upper == "DENIED" || upper == "FAILED" || upper.startsWith("ERR:") ||
                upper.contains("UNKNOWN_COMMAND") || upper.contains("NOT_AUTHORIZED") ||
                upper.contains("ERROR") || upper.contains("FAIL") ->
                tx.copy(phase = SpendPhase.ROLLED_BACK, note = "Curbox rejected (${redactWireText(resp)}) — refunded")
            else -> tx.copy(phase = SpendPhase.ROLLED_BACK, note = "Unrecognized reply (${redactWireText(resp)}) — refunded")
        }
    }

    fun deductedMinutes(tx: SpendTransaction): Int =
        if (tx.phase == SpendPhase.COMMITTED) tx.minutes else 0

    fun redactWireText(raw: String): String {
        var out = raw
        out = BEARER_REGEX.replace(out, "Bearer [REDACTED]")
        out = REQUEST_ID_REGEX.replace(out, "request_id=[REDACTED]")
        out = GOOGLE_KEY_REGEX.replace(out, "[REDACTED]")
        out = HEADER_KEY_REGEX.replace(out, "x-goog-api-key=[REDACTED]")
        return out
    }

    private val BEARER_REGEX = Regex("""Bearer\s+[A-Za-z0-9._\-]+""", RegexOption.IGNORE_CASE)
    private val REQUEST_ID_REGEX = Regex("""request_id=[A-Za-z0-9._\-]+""", RegexOption.IGNORE_CASE)
    private val GOOGLE_KEY_REGEX = Regex("""AIza[0-9A-Za-z_\-]{12,}""")
    private val HEADER_KEY_REGEX = Regex("""x-goog-api-key[:=]\s*[^\s,;]+""", RegexOption.IGNORE_CASE)
}
