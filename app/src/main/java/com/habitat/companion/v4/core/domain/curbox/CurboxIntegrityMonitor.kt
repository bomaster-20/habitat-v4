package com.habitat.companion.v4.core.domain.curbox

/**
 * Pure-Kotlin exact integrity watchdog catching:
 * 1. Focus Group sorted packages/websites drift (catches swaps even if counts match!).
 * 2. App Blocker group disabled or removed (Option 3 watch).
 * 3. USAGE_HISTORY daily ms delta > tolerance when NO Habitat Bum Time unlock is active.
 */
object CurboxIntegrityMonitor {
    const val DEFAULT_USAGE_TOLERANCE_MINUTES = 2

    fun captureSnapshot(
        focusDetails: List<CurboxFocusGroupDetail>,
        appBlockerGroups: List<CurboxGroupCountSummary>,
        watchedPackages: Set<String>,
        usageHistory: List<CurboxUsageDay>,
        nowEpochMs: Long,
    ): CurboxBaselineSnapshot {
        val normDetails = focusDetails.map { d ->
            d.copy(
                packages = d.packages.map { it.trim() }.filter { it.isNotEmpty() }.distinct().sorted(),
                websites = d.websites.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.distinct().sorted(),
            )
        }
        val todayUsage = usageHistory.firstOrNull()
        val usageMap = todayUsage?.apps
            ?.filter { it.packageName in watchedPackages }
            ?.associate { it.packageName to it.ms }
            .orEmpty()
        return CurboxBaselineSnapshot(
            capturedAtEpochMs = nowEpochMs,
            focusGroups = normDetails,
            appBlockerGroups = appBlockerGroups,
            watchedPackages = watchedPackages.map { it.trim() }.filter { it.isNotEmpty() }.distinct().sorted(),
            watchedUsageDate = todayUsage?.date.orEmpty(),
            watchedUsageMsByPackage = usageMap,
        )
    }

    fun evaluate(
        baseline: CurboxBaselineSnapshot?,
        liveFocusDetails: List<CurboxFocusGroupDetail>,
        liveAppBlockerGroups: List<CurboxGroupCountSummary>,
        liveUsageHistory: List<CurboxUsageDay>,
        activeUnlockRunning: Boolean,
        toleranceMinutes: Int = DEFAULT_USAGE_TOLERANCE_MINUTES,
        apiVersion: Int = 7,
        nowEpochMs: Long = 0L,
    ): CurboxIntegrityReport {
        if (baseline == null || baseline.capturedAtEpochMs == 0L) {
            return CurboxIntegrityReport(status = "UNCONFIGURED", checkedAtEpochMs = nowEpochMs)
        }
        val findings = mutableListOf<CurboxDriftFinding>()
        findings += diffFocusGroups(baseline.focusGroups, liveFocusDetails, apiVersion)
        findings += diffAppBlockerGroups(baseline.appBlockerGroups, liveAppBlockerGroups)
        findings += diffUnapprovedUsage(
            watchedPackages = baseline.watchedPackages.toSet(),
            baselineDate = baseline.watchedUsageDate,
            baselineMsByPkg = baseline.watchedUsageMsByPackage,
            liveUsageHistory = liveUsageHistory,
            activeUnlockRunning = activeUnlockRunning,
            toleranceMinutes = toleranceMinutes,
        )
        val totalApps = baseline.focusGroups.sumOf { it.packages.size } + baseline.watchedPackages.size
        val totalSites = baseline.focusGroups.sumOf { it.websites.size }
        return CurboxIntegrityReport(
            status = if (findings.isEmpty()) "OK" else if (findings.any { it.kind == CurboxTamperKind.UNAPPROVED_USAGE }) "UNAPPROVED_USAGE" else "TAMPER_DETECTED",
            checkedAtEpochMs = nowEpochMs,
            totalAppsWatched = totalApps,
            totalSitesWatched = totalSites,
            findings = findings,
        )
    }

    fun diffFocusGroups(
        baselineGroups: List<CurboxFocusGroupDetail>,
        liveGroups: List<CurboxFocusGroupDetail>,
        apiVersion: Int,
    ): List<CurboxDriftFinding> {
        val liveById = liveGroups.associateBy { it.id }
        val findings = mutableListOf<CurboxDriftFinding>()
        for (base in baselineGroups) {
            val live = liveById[base.id]
            if (live == null) {
                findings += CurboxDriftFinding(
                    kind = CurboxTamperKind.GROUP_MISSING,
                    groupId = base.id,
                    groupName = base.name,
                    summary = "Focus group '${base.name}' is missing or deleted.",
                    removedPackages = base.packages.sorted(),
                    removedWebsites = base.websites.sorted(),
                    canAutoRestore = CurboxCommandGuard.supportsPomodoroAndDetails(apiVersion),
                )
                continue
            }
            val basePkgs = base.packages.map { it.trim() }.filter { it.isNotEmpty() }.toSortedSet()
            val livePkgs = live.packages.map { it.trim() }.filter { it.isNotEmpty() }.toSortedSet()
            val baseWebs = base.websites.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSortedSet()
            val liveWebs = live.websites.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSortedSet()
            val removedPkgs = (basePkgs - livePkgs).toList()
            val removedWebs = (baseWebs - liveWebs).toList()
            val modeChanged = live.blockMode != base.blockMode
            val exitableLoosened = !base.exitable && live.exitable
            if (removedPkgs.isNotEmpty() || removedWebs.isNotEmpty() || modeChanged || exitableLoosened) {
                val parts = buildList {
                    if (removedPkgs.isNotEmpty()) add("removed apps: ${removedPkgs.joinToString(", ")}")
                    if (removedWebs.isNotEmpty()) add("removed sites: ${removedWebs.joinToString(", ")}")
                    if (modeChanged) add("mode ${base.blockMode} -> ${live.blockMode}")
                    if (exitableLoosened) add("exitable flipped true")
                }
                findings += CurboxDriftFinding(
                    kind = CurboxTamperKind.GROUP_DRIFT,
                    groupId = base.id,
                    groupName = live.name.ifBlank { base.name },
                    summary = "Focus group '${live.name.ifBlank { base.name }}' drifted (${parts.joinToString("; ")}).",
                    removedPackages = removedPkgs,
                    removedWebsites = removedWebs,
                    canAutoRestore = CurboxCommandGuard.supportsPomodoroAndDetails(apiVersion),
                )
            }
        }
        return findings
    }

    fun diffAppBlockerGroups(
        baselineGroups: List<CurboxGroupCountSummary>,
        liveGroups: List<CurboxGroupCountSummary>,
    ): List<CurboxDriftFinding> {
        val liveById = liveGroups.associateBy { it.id }
        val findings = mutableListOf<CurboxDriftFinding>()
        for (base in baselineGroups) {
            val live = liveById[base.id]
            if (live == null) {
                findings += CurboxDriftFinding(
                    kind = CurboxTamperKind.GROUP_MISSING,
                    groupId = base.id,
                    groupName = base.name,
                    summary = "App Blocker group '${base.name}' is missing.",
                    canAutoRestore = false,
                )
            } else if ((base.isActive && !live.isActive) || live.itemCount < base.itemCount) {
                val reason = buildList {
                    if (base.isActive && !live.isActive) add("disabled")
                    if (live.itemCount < base.itemCount) add("apps ${base.itemCount} -> ${live.itemCount}")
                }.joinToString(", ")
                findings += CurboxDriftFinding(
                    kind = if (base.isActive && !live.isActive) CurboxTamperKind.GROUP_DISABLED else CurboxTamperKind.GROUP_DRIFT,
                    groupId = base.id,
                    groupName = live.name.ifBlank { base.name },
                    summary = "App Blocker '${live.name.ifBlank { base.name }}' changed ($reason; exact app names not exposed by API).",
                    canAutoRestore = false,
                )
            }
        }
        return findings
    }

    fun diffUnapprovedUsage(
        watchedPackages: Set<String>,
        baselineDate: String,
        baselineMsByPkg: Map<String, Long>,
        liveUsageHistory: List<CurboxUsageDay>,
        activeUnlockRunning: Boolean,
        toleranceMinutes: Int,
    ): List<CurboxDriftFinding> {
        if (activeUnlockRunning || watchedPackages.isEmpty()) return emptyList()
        val today = liveUsageHistory.firstOrNull() ?: return emptyList()
        val toleranceMs = toleranceMinutes.coerceAtLeast(0).toLong() * 60_000L
        val sameDay = baselineDate.isNotEmpty() && baselineDate == today.date
        val extraByPkg = linkedMapOf<String, Int>()
        for (app in today.apps) {
            if (app.packageName !in watchedPackages) continue
            val prevMs = if (sameDay) baselineMsByPkg[app.packageName] ?: 0L else 0L
            val deltaMs = app.ms - prevMs
            if (deltaMs > toleranceMs) {
                val extraMins = ((deltaMs + 59_999L) / 60_000L).toInt().coerceAtLeast(1)
                extraByPkg[app.packageName] = extraMins
            }
        }
        if (extraByPkg.isEmpty()) return emptyList()
        val desc = extraByPkg.entries.joinToString(", ") { (pkg, m) -> "$pkg (+${m}m)" }
        return listOf(
            CurboxDriftFinding(
                kind = CurboxTamperKind.UNAPPROVED_USAGE,
                groupId = "usage_watch",
                groupName = "Watched Apps",
                summary = "Unapproved usage outside unlock window: $desc.",
                extraUsageMinutesByPackage = extraByPkg,
                canAutoRestore = false,
            ),
        )
    }

    /** Builds a strictly non-weakening union restore payload for v7 SAVE_FOCUS_GROUP. */
    fun buildRestorePayload(
        baseline: CurboxFocusGroupDetail,
        live: CurboxFocusGroupDetail?,
    ): CurboxFocusGroupDetail {
        val mergedPkgs = (baseline.packages + live?.packages.orEmpty())
            .map { it.trim() }.filter { it.isNotEmpty() }.distinct().sorted()
        val mergedWebs = (baseline.websites + live?.websites.orEmpty())
            .map { it.trim().lowercase() }.filter { it.isNotEmpty() }.distinct().sorted()
        return CurboxFocusGroupDetail(
            id = baseline.id,
            name = baseline.name,
            appsCount = mergedPkgs.size,
            blockMode = baseline.blockMode,
            exitable = baseline.exitable && (live?.exitable ?: baseline.exitable),
            autoTurnOnDnd = baseline.autoTurnOnDnd,
            packages = mergedPkgs,
            websites = mergedWebs,
        )
    }
}
// slice-a-sync
