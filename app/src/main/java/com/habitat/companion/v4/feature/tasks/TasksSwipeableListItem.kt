package com.habitat.companion.v4.feature.tasks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphIcon
import com.habitat.companion.v4.core.design.gestures.LocalSwipeLockCoordinator
import com.habitat.companion.v4.core.design.gestures.claimHorizontalSwipeLock
import com.habitat.companion.v4.core.design.motion.HabitatActionId
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.tasks.TaskItem

@Composable
internal fun SwipeableTaskRow(
    task: TaskItem,
    onOpenDetail: () -> Unit,
    onToggleTaskDone: () -> Unit,
    onSnoozeTomorrow: () -> Unit,
    onToggleSubtask: (String) -> Unit = {},
    onOpenProofCamera: () -> Unit = onOpenDetail,
    onScheduleTask: (() -> Unit)? = null,
    collapseDelayMs: Int = 600,
    celebrationMode: com.habitat.companion.v4.core.domain.model.TaskCelebrationMode = com.habitat.companion.v4.core.domain.model.TaskCelebrationMode.CARD_PULSE,
    modifier: Modifier = Modifier,
) {
    val swipeState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    onToggleTaskDone()
                    false
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    onSnoozeTomorrow()
                    false
                }
                SwipeToDismissBoxValue.Settled -> false
            }
        },
    )
    val swipeLock = LocalSwipeLockCoordinator.current
    SwipeToDismissBox(
        state = swipeState,
        modifier = modifier.claimHorizontalSwipeLock("task_${task.id}", swipeLock),
        backgroundContent = {
            val isComplete = swipeState.dismissDirection == SwipeToDismissBoxValue.StartToEnd
            val bg = if (isComplete) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.tertiaryContainer
            val fg = if (isComplete) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onTertiaryContainer
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(MaterialTheme.shapes.medium)
                    .background(bg)
                    .padding(horizontal = 20.dp),
                horizontalArrangement = if (isComplete) Arrangement.Start else Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HabitatMorphIcon(
                    actionId = if (isComplete) HabitatActionId.COMPLETE_TASK else HabitatActionId.SCHEDULE_TASK,
                    active = isComplete,
                    tint = fg,
                    contentDescription = null,
                )
                Text(
                    text = if (isComplete) "  Done" else "Tomorrow  ",
                    style = MaterialTheme.typography.labelLarge,
                    color = fg,
                )
            }
        },
    ) {
        TaskCard(
            task = task,
            onOpenDetail = onOpenDetail,
            onToggleTaskDone = onToggleTaskDone,
            onToggleSubtask = onToggleSubtask,
            onOpenProofCamera = onOpenProofCamera,
            onScheduleTask = onScheduleTask,
            collapseDelayMs = collapseDelayMs,
            celebrationMode = celebrationMode,
        )
    }
}

@Composable
internal fun TaskFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String,
) {
    val tokens = LocalHabitatDesignTokens.current
    Surface(
        modifier = Modifier.clip(CircleShape).clickable(onClick = onClick).testTag(tag),
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(tokens.hairlineWidth, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.tabular(),
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
        )
    }
}
