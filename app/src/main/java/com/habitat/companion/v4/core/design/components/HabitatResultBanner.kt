package com.habitat.companion.v4.core.design.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.expressive.HabitatLiquidButton
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.habitatSurfaceTokens
import com.habitat.companion.v4.core.domain.util.HabitatResult

/** Single shared banner rendering typed HabitatResult errors with optional retry/action button. */
@Composable
fun HabitatResultBanner(
    result: HabitatResult<*>?,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    if (result == null || result is HabitatResult.Ok) return
    val surface = habitatSurfaceTokens.alertPill
    val tokens = LocalHabitatDesignTokens.current
    Surface(
        modifier = modifier.fillMaxWidth().testTag("habitat_result_banner"),
        shape = MaterialTheme.shapes.medium,
        color = surface.container,
        contentColor = surface.content,
        border = BorderStroke(tokens.hairlineWidth, surface.hairline),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when (result) {
                        is HabitatResult.PermissionMissing -> "Permission Needed"
                        is HabitatResult.ReadOnlyTarget -> "Read-Only"
                        is HabitatResult.ProviderUnavailable -> "Provider Unavailable"
                        is HabitatResult.Conflict -> "Conflict"
                        is HabitatResult.InvalidInput -> "Check Input"
                        is HabitatResult.IoFailure -> "Operation Failed"
                        is HabitatResult.Ok -> ""
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = surface.content,
                )
                Text(result.userMessage(), style = MaterialTheme.typography.bodySmall, color = surface.mutedContent)
            }
            if (actionLabel != null && onAction != null) {
                HabitatLiquidButton(onClick = onAction, tonal = true, contentColor = surface.content) {
                    Text(actionLabel, maxLines = 1, softWrap = false)
                }
            }
        }
    }
}
