package com.habitat.companion.v4.core.design.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.domain.mvi.HabitatUndoAction
import com.habitat.companion.v4.core.domain.util.SingleFlightAction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Single root reversible Undo pipe backed by SingleFlightAction. */
class HabitatUndoController(
    private val hostState: SnackbarHostState,
    private val singleFlight: SingleFlightAction,
    private val scope: CoroutineScope,
) {
    fun show(action: HabitatUndoAction) {
        scope.launch {
            hostState.currentSnackbarData?.dismiss()
            val result = hostState.showSnackbar(
                message = action.message,
                actionLabel = action.actionLabel,
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) {
                singleFlight.runExclusive("undo_${action.id}") { action.onUndo() }
            }
        }
    }

    fun showMessage(message: String) {
        scope.launch {
            hostState.currentSnackbarData?.dismiss()
            hostState.showSnackbar(message = message, duration = SnackbarDuration.Short)
        }
    }
}

val LocalHabitatUndo = compositionLocalOf<HabitatUndoController?> { null }

@Composable
fun HabitatUndoHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    SnackbarHost(
        hostState = hostState,
        modifier = modifier.padding(bottom = 84.dp, start = 16.dp, end = 16.dp),
    ) { data ->
        Snackbar(
            snackbarData = data,
            containerColor = MaterialTheme.colorScheme.inverseSurface,
            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
            actionColor = MaterialTheme.colorScheme.inversePrimary,
            shape = MaterialTheme.shapes.medium,
        )
    }
}
