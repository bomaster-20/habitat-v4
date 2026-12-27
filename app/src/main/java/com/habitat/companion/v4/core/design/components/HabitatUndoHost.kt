package com.habitat.companion.v4.core.design.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.motion.HabitatExpressiveMotion
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.domain.mvi.HabitatUndoAction
import com.habitat.companion.v4.core.domain.util.SingleFlightAction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class HabitatInlinePillMessage(
    val id: Long,
    val message: String,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null,
)

/**
 * Zero-Snackbar in-place morphing pill feedback controller (~1.8s auto-dismiss).
 * Replaces every SnackbarHost / showSnackbar call across the entire app.
 */
class HabitatUndoController(
    private val singleFlight: SingleFlightAction,
    private val scope: CoroutineScope,
) {
    var currentMessage by mutableStateOf<HabitatInlinePillMessage?>(null)
        private set

    private var dismissJob: Job? = null
    private var nextId = 1L

    fun show(action: HabitatUndoAction) {
        present(
            message = action.message,
            actionLabel = action.actionLabel,
            durationMs = 2_600L,
            onAction = {
                scope.launch {
                    singleFlight.runExclusive("undo_${action.id}") { action.onUndo() }
                }
            },
        )
    }

    fun showAction(message: String, actionLabel: String, onAction: () -> Unit, durationMs: Long = 2_600L) {
        present(message, actionLabel, durationMs, onAction)
    }

    fun showMessage(message: String, durationMs: Long = 1_800L) {
        present(message, actionLabel = null, durationMs = durationMs, onAction = null)
    }

    fun dismiss() {
        dismissJob?.cancel()
        currentMessage = null
    }

    private fun present(message: String, actionLabel: String?, durationMs: Long, onAction: (() -> Unit)?) {
        dismissJob?.cancel()
        val id = nextId++
        currentMessage = HabitatInlinePillMessage(id, message, actionLabel, onAction)
        dismissJob = scope.launch {
            delay(durationMs)
            if (currentMessage?.id == id) currentMessage = null
        }
    }
}

val LocalHabitatUndo = compositionLocalOf<HabitatUndoController?> { null }

/** Compact floating pill feedback rendered cleanly near top-center (zero bottom Snackbars!). */
@Composable
fun HabitatUndoHost(
    controller: HabitatUndoController,
    modifier: Modifier = Modifier,
) {
    val msg = controller.currentMessage
    val cs = MaterialTheme.colorScheme
    val tokens = LocalHabitatDesignTokens.current
    AnimatedVisibility(
        visible = msg != null,
        enter = fadeIn(HabitatExpressiveMotion.effectsFast()) + scaleIn(initialScale = 0.90f),
        exit = fadeOut(HabitatExpressiveMotion.effectsFast()) + scaleOut(targetScale = 0.92f),
        modifier = modifier.padding(top = 56.dp, start = 20.dp, end = 20.dp),
    ) {
        msg?.let { item ->
            Surface(
                shape = CircleShape,
                color = cs.inverseSurface,
                contentColor = cs.inverseOnSurface,
                border = BorderStroke(tokens.hairlineWidth, cs.outlineVariant.copy(alpha = 0.4f)),
                tonalElevation = 6.dp,
                shadowElevation = 8.dp,
                modifier = Modifier.widthIn(max = 420.dp).testTag("habitat_inline_pill_feedback"),
            ) {
                Row(
                    modifier = Modifier.padding(start = 16.dp, end = if (item.actionLabel != null) 8.dp else 16.dp, top = 8.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        item.message,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (item.actionLabel != null && item.onAction != null) {
                        Surface(
                            shape = CircleShape,
                            color = cs.primaryContainer,
                            modifier = Modifier.clip(CircleShape).clickable {
                                val fn = item.onAction
                                controller.dismiss()
                                fn()
                            },
                        ) {
                            Text(
                                item.actionLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = cs.onPrimaryContainer,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
