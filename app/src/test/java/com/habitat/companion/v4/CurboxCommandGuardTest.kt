package com.habitat.companion.v4

import com.habitat.companion.v4.core.domain.curbox.CurboxCommandGuard
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class CurboxCommandGuardTest {
    @Test
    fun allNineForbiddenCommandsThrowSecurityException() {
        val forbidden = listOf(
            "SAVE_FOCUS_GROUP",
            "DELETE_FOCUS_GROUP",
            "SET_APP_BLOCKER_GROUP",
            "SET_KEYWORD_GROUP",
            "SET_KEYWORD_BLOCKER",
            "SET_REEL_BLOCKER",
            "SET_REEL_COUNTER",
            "SET_UI_HIDER",
            "SET_GRAYSCALE_GROUP",
        )
        forbidden.forEach { cmd ->
            try {
                CurboxCommandGuard.requirePermitted(cmd)
                fail("Expected SecurityException for forbidden command: $cmd")
            } catch (_: SecurityException) {
                // expected
            }
        }
    }

    @Test
    fun stopFocusRejectsNonExitableAndAllowsExitable() {
        try {
            CurboxCommandGuard.requirePermitted(CurboxCommandGuard.CMD_STOP_FOCUS, exitable = false)
            fail("Expected SecurityException for STOP_FOCUS when exitable=false")
        } catch (_: SecurityException) {
            // expected
        }
        try {
            CurboxCommandGuard.requirePermitted(CurboxCommandGuard.CMD_STOP_FOCUS, exitable = null)
            fail("Expected SecurityException for STOP_FOCUS when exitable=null")
        } catch (_: SecurityException) {
            // expected
        }
        CurboxCommandGuard.requirePermitted(CurboxCommandGuard.CMD_STOP_FOCUS, exitable = true)
    }

    @Test
    fun versionGatesMatchApiContract() {
        assertFalse(CurboxCommandGuard.supportsUnlockConditions(2))
        assertTrue(CurboxCommandGuard.supportsUnlockConditions(3))
        assertFalse(CurboxCommandGuard.supportsExactFocusEnd(3))
        assertTrue(CurboxCommandGuard.supportsExactFocusEnd(4))
        assertFalse(CurboxCommandGuard.supportsUsageHistory(4))
        assertTrue(CurboxCommandGuard.supportsUsageHistory(5))
        assertFalse(CurboxCommandGuard.supportsListenersAndCompanion(5))
        assertTrue(CurboxCommandGuard.supportsListenersAndCompanion(6))
        assertFalse(CurboxCommandGuard.supportsPomodoroAndDetails(6))
        assertTrue(CurboxCommandGuard.supportsPomodoroAndDetails(7))
    }
}
