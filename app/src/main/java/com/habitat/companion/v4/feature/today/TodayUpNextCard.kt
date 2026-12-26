package com.habitat.companion.v4.feature.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.components.HabitatSurfaceCard
import com.habitat.companion.v4.core.design.motion.HabitatLeadingIconBadge
import com.habitat.companion.v4.core.design.motion.HabitatMorphIcon
import com.habitat.companion.v4.core.design.motion.HabitatWigglyProgressIndicator
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.tasks.TaskProgressCalculator

@Composable
internal fun TodayUpNextCard(
    state: TodayUiState,
    onOpenTasks: () -> Unit,
    modifier: Modifier = Modifier,
) {
    HabitatSurfaceCard(onClick = onOpenTasks, modifier = modifier.testTag("today_up_next_card")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HabitatLeadingIconBadge(
                    icon = Icons.Outlined.CheckBox,
                    tint = MaterialTheme.colorScheme.primary,
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    passiveKey = state.activeTaskCount,
                    motionKind = IconMotionKind.HINGE_FLIP,
                    badgeSize = 36.dp,
                    iconSize = 18.dp,
                )
                Text("Up Next Tasks", style = MaterialTheme.typography.titleMedium)
            }
            Text(
                text = "${state.activeTaskCount} active",
                style = MaterialTheme.typography.labelMedium.tabular(),
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Spacer(Modifier.height(8.dp))
        if (state.upNextTasks.isEmpty()) {
            Text(
                text = "No open tasks yet. Capture one by typing or voice dump.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                state.upNextTasks.forEach { task ->
                    val prog = TaskProgressCalculator.calculate(task.subtasks, task.status)
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = if (task.subtasks.isNotEmpty()) "${prog.completedCount}/${prog.totalCount}" else task.category,
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (task.subtasks.isNotEmpty()) {
                            HabitatWigglyProgressIndicator(progress = prog.progressFraction)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = onOpenTasks,
            modifier = Modifier.fillMaxWidth().testTag("today_open_tasks_button"),
        ) {
            Text("Open Tasks")
            Spacer(Modifier.size(6.dp))
            HabitatMorphIcon(
                idleIcon = Icons.AutoMirrored.Outlined.ArrowForward,
                contentDescription = null,
                motionKind = IconMotionKind.ARROW_NUDGE,
                iconSize = 16.dp,
            )
        }
    }
}
