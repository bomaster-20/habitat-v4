package com.habitat.companion.v4.feature.focus

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.habitat.companion.v4.core.design.components.HabitatProgressBar
import com.habitat.companion.v4.core.design.components.HabitatSurfaceCard
import com.habitat.companion.v4.core.design.components.LiveCountdownText

/** Active focus lock card extracted from FocusDialScreen. */
@Composable
internal fun FocusDialLockCard(
    groupName: String,
    endsAtEpochMs: Long,
    exitable: Boolean,
    onStopExitable: () -> Unit,
    modifier: Modifier = Modifier,
) {
    HabitatSurfaceCard(modifier = modifier.fillMaxWidth(), useContainerHigh = true) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                "LOCKED IN · ${groupName.ifBlank { "CURBOX" }}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.9.sp),
                color = MaterialTheme.colorScheme.primary,
            )
            LiveCountdownText(
                endsAtEpochMs = endsAtEpochMs,
                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 48.sp, fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            HabitatProgressBar(progress = 0.6f, height = 8.dp)
            if (exitable) {
                OutlinedButton(onClick = onStopExitable, modifier = Modifier.fillMaxWidth()) {
                    Text("Stop Exitable Session", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                }
            } else {
                Text(
                    "Unbreakable lock active — wait until timer completes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
