package com.habitat.companion.v4.core.design.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.domain.friction.BluntQuotePool

/**
 * Blunt confirmation dialog intercepting any loosening of payouts, fail minutes,
 * proof strictness, or verification toggles. Strictly follows active theme polarity.
 */
@Composable
fun FrictionWarningDialog(
    changeSummary: String,
    seed: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val quote = remember(seed) { BluntQuotePool.realityCheckFor(seed) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        icon = {
            Icon(
                imageVector = Icons.Outlined.WarningAmber,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
            )
        },
        title = { Text("Making this easier?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Confirm you're not just cutting yourself slack.",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(text = changeSummary, style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = "\"$quote\"",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.testTag("friction_warning_confirm"),
            ) {
                Text("Yes, loosen it")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("friction_warning_cancel"),
            ) {
                Text("Keep strict")
            }
        },
    )
}
