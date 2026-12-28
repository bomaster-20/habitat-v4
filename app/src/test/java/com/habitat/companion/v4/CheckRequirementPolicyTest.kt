package com.habitat.companion.v4

import com.habitat.companion.v4.core.domain.curbox.CheckRequirementPolicy
import com.habitat.companion.v4.core.domain.curbox.CheckRequirementPolicy.LaunchDecision
import com.habitat.companion.v4.core.domain.curbox.CheckRequirementPolicy.LaunchInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CheckRequirementPolicyTest {

    private fun baseInput(
        action: String? = CheckRequirementPolicy.ACTION_CHECK_UNLOCK,
        intentFlags: Int = 0,
        callingPackage: String? = "neth.iecal.curbox",
        referrer: String? = "android-app://neth.iecal.curbox",
        savedCurboxPackage: String? = "neth.iecal.curbox",
        discoveredCurboxPackages: Set<String> = setOf("neth.iecal.curbox"),
        configuredConditionId: String = "bum_time_unlock_v4",
        conditionId: String? = "bum_time_unlock_v4",
        requestId: String? = "req-abc-123",
        activeUnlockEndsAtMs: Long = 0L,
        nowEpochMs: Long = 100_000L,
        isDryRunPreview: Boolean = false,
    ) = LaunchInput(
        action = action,
        intentFlags = intentFlags,
        callingPackage = callingPackage,
        ownPackage = "com.habitat.companion.v4",
        referrer = referrer,
        savedCurboxPackage = savedCurboxPackage,
        discoveredCurboxPackages = discoveredCurboxPackages,
        configuredConditionId = configuredConditionId,
        conditionId = conditionId,
        requestId = requestId,
        activeUnlockEndsAtMs = activeUnlockEndsAtMs,
        nowEpochMs = nowEpochMs,
        isDryRunPreview = isDryRunPreview,
    )

    @Test
    fun validLaunchWithActiveSessionApprovesZeroExtraAndPreservesRequestId() {
        val decision = CheckRequirementPolicy.evaluateLaunch(
            baseInput(activeUnlockEndsAtMs = 379_000L, nowEpochMs = 100_000L),
        )
        assertTrue(decision is LaunchDecision.Allowed)
        val allowed = decision as LaunchDecision.Allowed
        assertEquals("req-abc-123", allowed.requestId)
        assertEquals("bum_time_unlock_v4", allowed.conditionId)
        assertEquals(279_000L, allowed.activeRemainingMs)
        assertNull(allowed.conditionNote)

        val approval = CheckRequirementPolicy.evaluateActiveSessionApproval(
            activeRemainingMs = allowed.activeRemainingMs,
            elapsedSinceLaunchMs = 5_000L,
        )
        assertTrue(approval.approved)
        assertTrue(approval.usedActiveSession)
        assertEquals(0, approval.spendMinutes)
        assertEquals("OK_ACTIVE_SESSION", approval.code)
    }

    @Test
    fun validLaunchWhenSavedPackageIsNullFallsBackToSingleDiscoveredCurboxPackage() {
        val decision = CheckRequirementPolicy.evaluateLaunch(
            baseInput(savedCurboxPackage = null, discoveredCurboxPackages = setOf("neth.iecal.curbox")),
        )
        assertTrue(decision is LaunchDecision.Allowed)
        assertEquals("neth.iecal.curbox", (decision as LaunchDecision.Allowed).resolvedCaller)
    }

    @Test
    fun validSpendApprovalWithoutActiveSessionRequiresOnlyGrantAndBalance() {
        val ok = CheckRequirementPolicy.evaluateSpendApproval(
            requestedMinutes = 2,
            balanceMinutes = 5,
            curboxGranted = true,
            elapsedSinceLaunchMs = 10_000L,
        )
        assertTrue(ok.approved)
        assertEquals(2, ok.spendMinutes)
        assertEquals("OK_SPEND_2M", ok.code)

        val ungranted = CheckRequirementPolicy.evaluateSpendApproval(
            requestedMinutes = 2,
            balanceMinutes = 5,
            curboxGranted = false,
            elapsedSinceLaunchMs = 10_000L,
        )
        assertFalse(ungranted.approved)
        assertEquals("CURBOX_NOT_GRANTED", ungranted.code)
    }

    @Test
    fun unknownCallerMismatchedActionNullCallerAndEmptyRequestIdRejectExplicitly() {
        val badCaller = CheckRequirementPolicy.evaluateLaunch(baseInput(callingPackage = "com.evil.app"))
        assertTrue(badCaller is LaunchDecision.Rejected)
        assertEquals("CALLER_MISMATCH", (badCaller as LaunchDecision.Rejected).code)

        val badAction = CheckRequirementPolicy.evaluateLaunch(baseInput(action = "android.intent.action.VIEW"))
        assertTrue(badAction is LaunchDecision.Rejected)
        assertEquals("ACTION_MISMATCH", (badAction as LaunchDecision.Rejected).code)

        val emptyReq = CheckRequirementPolicy.evaluateLaunch(baseInput(requestId = ""))
        assertTrue(emptyReq is LaunchDecision.Rejected)
        assertEquals("REQUEST_ID_INVALID", (emptyReq as LaunchDecision.Rejected).code)

        val nullCaller = CheckRequirementPolicy.evaluateLaunch(baseInput(callingPackage = null, intentFlags = 0x10000000))
        assertTrue(nullCaller is LaunchDecision.Rejected)
        val rejected = nullCaller as LaunchDecision.Rejected
        assertEquals("CALLING_PACKAGE_NULL", rejected.code)
        assertTrue(rejected.reason.contains("0x10000000"))
    }

    @Test
    fun expiredAttemptAndAlternateValidConditionIdAreHandledExplicitly() {
        val alt = CheckRequirementPolicy.evaluateLaunch(baseInput(conditionId = "custom_unlock_id_2"))
        assertTrue(alt is LaunchDecision.Allowed)
        assertTrue((alt as LaunchDecision.Allowed).conditionNote?.contains("custom_unlock_id_2") == true)

        val expired = CheckRequirementPolicy.evaluateActiveSessionApproval(
            activeRemainingMs = 60_000L,
            elapsedSinceLaunchMs = CheckRequirementPolicy.MAX_ELAPSED_MS + 1L,
        )
        assertFalse(expired.approved)
        assertEquals("ATTEMPT_EXPIRED", expired.code)
    }
}
