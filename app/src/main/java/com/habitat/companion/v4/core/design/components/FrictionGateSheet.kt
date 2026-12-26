package com.habitat.companion.v4.core.design.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.R
import com.habitat.companion.v4.core.design.motion.HabitatIconButton
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.domain.friction.BluntQuotePool

/**
 * Shared friction gate sheet (lives in core/design so Focus, Home & Ledger share it
 * without cross-feature imports). Uses HabitatIconButton instead of raw IconButton.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FrictionGateSheet(
    title: String = "Friction Gate",
    confirmLabel: String = "Confirm",
    seed: Int = 0,
    showConfirm: Boolean = true,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val confession = remember(seed) { BluntQuotePool.confessionFor(seed) }
    val quote = remember(seed) { BluntQuotePool.realityCheckFor(seed) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                HabitatIconButton(
                    onClick = onDismiss,
                    idleIcon = Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.cd_close_sheet),
                    motionKind = IconMotionKind.SPRING_POP,
                )
            }
            Text(confession, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
            Text(quote, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            if (showConfirm) {
                Button(
                    onClick = onConfirm,
                    modifier = Modifier.fillMaxWidth().testTag("friction_confirm_action"),
                ) {
                    Text(confirmLabel)
                }
            }
            OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text("Keep Locked")
            }
        }
    }
}
