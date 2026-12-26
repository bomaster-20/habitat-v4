package com.habitat.companion.v4.core.domain.curbox

import com.habitat.companion.v4.core.domain.friction.BluntQuotePool
import java.security.MessageDigest

/**
 * Pure-Kotlin SHA-256 tamper detector.
 * - FOCUS_GROUP_DETAILS (v7+): exact canonical hash over name, blockMode, exitable, sorted packages & websites.
 * - Standalone groups (App Blocker / Keyword / Grayscale): honest count & active-state checks only.
 */
object CurboxTamperDetector {
    fun focusDetailKey(id: String): String = "FOCUS_DETAIL:$id"
    fun standaloneKey(kind: CurboxGroupKind, id: String): String = "${kind.name}:$id"

    fun computeFocusDetailHash(detail: CurboxFocusGroupDetail): String {
        val sortedPkgs = detail.packages.map { it.trim() }.filter { it.isNotEmpty() }.sorted()
        val sortedWebs = detail.websites.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.sorted()
        val canonical = buildString {
            append("id=").append(detail.id).append('\n')
            append("name=").append(detail.name.trim()).append('\n')
            append("blockMode=").append(detail.blockMode.trim()).append('\n')
            append("exitable=").append(detail.exitable).append('\n')
            append("appsCount=").append(detail.appsCount).append('\n')
            append("pkgs=").append(sortedPkgs.joinToString(",")).append('\n')
            append("webs=").append(sortedWebs.joinToString(","))
        }
        return sha256Hex(canonical)
    }

    fun computeStandaloneHash(summary: CurboxGroupCountSummary): String {
        val canonical = "kind=${summary.kind.name}|id=${summary.id}|name=${summary.name.trim()}" +
            "|active=${summary.isActive}|count=${summary.itemCount}"
        return sha256Hex(canonical)
    }

    fun buildBaselines(
        focusDetails: List<CurboxFocusGroupDetail>,
        standaloneSummaries: List<CurboxGroupCountSummary>,
        nowEpochMs: Long,
    ): List<CurboxBaselineRecord> = buildList {
        focusDetails.forEach { d ->
            add(
                CurboxBaselineRecord(
                    groupKey = focusDetailKey(d.id),
                    kind = CurboxGroupKind.FOCUS_DETAIL.name,
                    displayName = d.name,
                    sha256Hash = computeFocusDetailHash(d),
                    itemCount = d.packages.size + d.websites.size,
                    updatedAtEpochMs = nowEpochMs,
                ),
            )
        }
        standaloneSummaries.forEach { s ->
            add(
                CurboxBaselineRecord(
                    groupKey = standaloneKey(s.kind, s.id),
                    kind = s.kind.name,
                    displayName = s.name,
                    sha256Hash = computeStandaloneHash(s),
                    itemCount = s.itemCount,
                    updatedAtEpochMs = nowEpochMs,
                ),
            )
        }
    }

    fun detectChanges(
        baselines: List<CurboxBaselineRecord>,
        currentFocusDetails: List<CurboxFocusGroupDetail>,
        currentStandalone: List<CurboxGroupCountSummary>,
        nowEpochMs: Long,
    ): List<CurboxTamperAlert> {
        if (baselines.isEmpty()) return emptyList()
        val callouts = BluntQuotePool.tamperCallouts
        val alerts = mutableListOf<CurboxTamperAlert>()
        val detailMap = currentFocusDetails.associateBy { focusDetailKey(it.id) }
        val standaloneMap = currentStandalone.associateBy { standaloneKey(it.kind, it.id) }

        baselines.forEachIndexed { idx, base ->
            val callout = callouts[idx % callouts.size]
            if (base.kind == CurboxGroupKind.FOCUS_DETAIL.name) {
                val live = detailMap[base.groupKey]
                if (live == null) {
                    alerts.add(
                        CurboxTamperAlert(
                            groupKey = base.groupKey,
                            summary = "Focus group '${base.displayName}' was removed or hidden.",
                            callout = callout,
                            detectedAtEpochMs = nowEpochMs,
                        ),
                    )
                } else {
                    val liveHash = computeFocusDetailHash(live)
                    if (liveHash != base.sha256Hash) {
                        val liveCount = live.packages.size + live.websites.size
                        alerts.add(
                            CurboxTamperAlert(
                                groupKey = base.groupKey,
                                summary = "Focus group '${live.name}' changed (hash mismatch; ${base.itemCount} -> $liveCount items, exitable=${live.exitable}).",
                                callout = callout,
                                detectedAtEpochMs = nowEpochMs,
                            ),
                        )
                    }
                }
            } else {
                val live = standaloneMap[base.groupKey]
                if (live == null) {
                    alerts.add(
                        CurboxTamperAlert(
                            groupKey = base.groupKey,
                            summary = "${base.kind} '${base.displayName}' was removed.",
                            callout = callout,
                            detectedAtEpochMs = nowEpochMs,
                        ),
                    )
                } else {
                    val liveHash = computeStandaloneHash(live)
                    if (liveHash != base.sha256Hash) {
                        alerts.add(
                            CurboxTamperAlert(
                                groupKey = base.groupKey,
                                summary = "${live.kind.label} '${live.name}' changed (count ${base.itemCount} -> ${live.itemCount}, active=${live.isActive}; exact app names unavailable).",
                                callout = callout,
                                detectedAtEpochMs = nowEpochMs,
                            ),
                        )
                    }
                }
            }
        }
        return alerts
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return buildString(digest.size * 2) {
            for (b in digest) {
                val v = b.toInt() and 0xFF
                append(HEX[v ushr 4])
                append(HEX[v and 0x0F])
            }
        }
    }

    private val HEX = "0123456789abcdef".toCharArray()
}
