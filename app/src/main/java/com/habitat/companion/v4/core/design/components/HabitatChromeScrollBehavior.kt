package com.habitat.companion.v4.core.design.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import com.habitat.companion.v4.core.domain.chrome.SmartChromeScrollState
import kotlinx.coroutines.delay

@Stable
class HabitatChromeScrollController(
    autoHideEnabled: Boolean,
) {
    var state by mutableStateOf(SmartChromeScrollState(autoHideEnabled = autoHideEnabled))
        private set

    private var peekSeq by mutableStateOf(0)

    val connection: NestedScrollConnection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (source == NestedScrollSource.UserInput && available.y != 0f) {
                state = state.onScrollDelta(available.y)
            }
            return Offset.Zero
        }
    }

    fun updateAutoHide(enabled: Boolean) {
        state = state.copy(autoHideEnabled = enabled, barsVisible = if (!enabled) true else state.barsVisible)
    }

    fun updateUrgentTimer(active: Boolean) {
        state = state.withUrgentTimer(active)
    }

    fun updateForceHidden(hidden: Boolean) {
        state = state.withForceHidden(hidden)
    }

    fun revealTop() {
        state = state.onTopReached()
    }

    fun revealFromSlim() {
        state = state.onSlimBarRevealed()
    }

    fun triggerPeek() {
        peekSeq++
        state = state.withPeek(true)
    }

    internal fun currentPeekSeq(): Int = peekSeq

    internal fun clearPeek(seq: Int) {
        if (peekSeq == seq) state = state.withPeek(false)
    }
}

@Composable
fun rememberHabitatChromeScrollController(
    autoHideEnabled: Boolean,
    urgentTimerActive: Boolean,
    forceHidden: Boolean,
    peekSignal: Any? = null,
): HabitatChromeScrollController {
    val controller = remember { HabitatChromeScrollController(autoHideEnabled) }

    LaunchedEffect(autoHideEnabled) { controller.updateAutoHide(autoHideEnabled) }
    LaunchedEffect(urgentTimerActive) { controller.updateUrgentTimer(urgentTimerActive) }
    LaunchedEffect(forceHidden) { controller.updateForceHidden(forceHidden) }

    LaunchedEffect(peekSignal) {
        if (peekSignal != null) {
            controller.triggerPeek()
        }
    }

    val seq = controller.currentPeekSeq()
    LaunchedEffect(seq) {
        if (seq > 0 && controller.state.peekActive) {
            delay(SmartChromeScrollState.PEEK_DURATION_MS)
            controller.clearPeek(seq)
        }
    }

    return controller
}
