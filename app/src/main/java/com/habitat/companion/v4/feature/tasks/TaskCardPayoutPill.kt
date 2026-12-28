package com.habitat.companion.v4.feature.tasks

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.habitat.companion.v4.core.design.theme.tabular

/** Emerald/primary payout pill showing `+Xm` and toggling `(×1..×3)` breakdown on tap. */
@Composable
internal fun TaskCardPayoutPill(
    taskId: String,
    rewardMinutes: Int,
    multiplier: Int,
    expanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = cs.primaryContainer,
        modifier = modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("task_reward_$taskId"),
    ) {
        Text(
            text = if (expanded) "+${rewardMinutes}m (×$multiplier)" else "+${rewardMinutes}m",
            style = MaterialTheme.typography.labelSmall.tabular().copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
            color = cs.onPrimaryContainer,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
        )
    }
}

@Composable
internal fun TaskBadgePill(label: String, emphasized: Boolean, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = if (emphasized) cs.primaryContainer else cs.surfaceContainerHigh,
        modifier = modifier,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.SemiBold),
            color = if (emphasized) cs.onPrimaryContainer else cs.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}
