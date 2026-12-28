package com.habitat.companion.v4.core.design.gestures

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.abs

/**
 * Shared horizontal gesture arbitration coordinator (Part A #13):
 * Claims horizontal drag locks on swipeable rows (TaskCard, Calendar agenda rows)
 * so swiping Tomorrow/Done never accidentally steals the parent HorizontalPager tab!
 */
@Stable
class SwipeLockCoordinator {
    var activeOwnerId by mutableStateOf<String?>(null)
        private set

    fun acquire(ownerId: String) { activeOwnerId = ownerId }
    fun release(ownerId: String) { if (activeOwnerId == ownerId) activeOwnerId = null }
    val isLocked: Boolean get() = activeOwnerId != null
}

val LocalSwipeLockCoordinator = staticCompositionLocalOf<SwipeLockCoordinator?> { null }

@Composable
fun ProvideSwipeLockCoordinator(
    coordinator: SwipeLockCoordinator = remember { SwipeLockCoordinator() },
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalSwipeLockCoordinator provides coordinator, content = content)
}

/**
 * Tags a swipeable row so horizontal slop claims the lock from the parent pager cleanly.
 */
fun Modifier.claimHorizontalSwipeLock(
    ownerId: String,
    coordinator: SwipeLockCoordinator?,
    slopPx: Float = 10f,
): Modifier = if (coordinator == null) this else this.pointerInput(ownerId, coordinator) {
    awaitPointerEventScope {
        while (true) {
            val down = awaitPointerEvent(PointerEventPass.Initial)
            val first = down.changes.firstOrNull() ?: continue
            if (!first.pressed) continue
            val startPos = first.position
            var claimed = false
            while (true) {
                val ev = awaitPointerEvent(PointerEventPass.Initial)
                val change = ev.changes.firstOrNull { it.id == first.id } ?: break
                if (!change.pressed) {
                    if (claimed) coordinator.release(ownerId)
                    break
                }
                val dx = abs(change.position.x - startPos.x)
                val dy = abs(change.position.y - startPos.y)
                if (!claimed && dx > slopPx && dx > dy * 1.25f) {
                    claimed = true
                    coordinator.acquire(ownerId)
                }
            }
        }
    }
}
