package com.habitat.companion.v4.feature.today

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.habitat.companion.v4.core.design.components.HabitatSurfaceCard
import com.habitat.companion.v4.core.design.motion.HabitatIconButton
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.domain.tasks.TaskItem

@Composable
internal fun EatTheFrogCard(
    frog: TaskItem?,
    onSnapProof: (TaskItem) -> Unit,
    onStartFocus: () -> Unit,
    onComplete: (TaskItem) -> Unit,
    onOpenTasks: () -> Unit,
) {
    val tokens = LocalHabitatDesignTokens.current
    HabitatSurfaceCard(
        modifier = Modifier.fillMaxWidth().testTag("home_eat_frog_card"),
        useContainerHigh = frog != null,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("EAT THE FROG · PRIORITY", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp), color = MaterialTheme.colorScheme.primary)
                if (frog != null) {
                    Text(
                        if (frog.aiProofRequired) "AI Proof" else "Direct",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (frog == null) {
                Text("Pin your hardest task as today's Frog.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    "Open Tasks ->",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clip(CircleShape).clickable(onClick = onOpenTasks).padding(vertical = 4.dp),
                )
            } else {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(frog.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text("${frog.sourceList} · ${frog.category}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    HabitatIconButton(
                        onClick = { onSnapProof(frog) },
                        idleIcon = Icons.Outlined.PhotoCamera,
                        contentDescription = "Snap proof for Frog task",
                        motionKind = IconMotionKind.LENS_CLICK,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    HabitatIconButton(
                        onClick = { onComplete(frog) },
                        idleIcon = Icons.Outlined.CheckCircle,
                        contentDescription = "Complete Frog task",
                        motionKind = IconMotionKind.SPRING_POP,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        modifier = Modifier.clip(CircleShape).clickable(onClick = onStartFocus),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(tokens.hairlineWidth, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Text("Focus Now", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                    }
                    Surface(
                        modifier = Modifier.clip(CircleShape).clickable { onSnapProof(frog) },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Text("Verify Proof", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                    }
                }
            }
        }
    }
}

@Composable
internal fun TodayUpNextCard(
    tasks: List<TaskItem>,
    activeCount: Int,
    onOpenTasks: () -> Unit,
    onSnapProof: (TaskItem) -> Unit,
) {
    val tokens = LocalHabitatDesignTokens.current
    HabitatSurfaceCard(modifier = Modifier.fillMaxWidth().testTag("home_up_next_card")) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("UP NEXT ($activeCount)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    "See all ->",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clip(CircleShape).clickable(onClick = onOpenTasks).padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
            if (tasks.isEmpty()) {
                Text("Clear runway. Dump tasks from the Tasks tab.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                tasks.forEach { task ->
                    Surface(
                        modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).clickable(onClick = onOpenTasks),
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(tokens.hairlineWidth, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(modifier = Modifier.size(6.dp).clip(CircleShape))
                            Spacer(Modifier.width(4.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(task.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${task.sourceList} · ${task.priority.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (task.aiProofRequired) {
                                HabitatIconButton(
                                    onClick = { onSnapProof(task) },
                                    idleIcon = Icons.Outlined.PhotoCamera,
                                    contentDescription = "Snap proof",
                                    motionKind = IconMotionKind.LENS_CLICK,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(1.dp))
        }
    }
}
