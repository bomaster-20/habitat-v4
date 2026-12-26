package com.habitat.companion.v4.feature.today

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.R
import com.habitat.companion.v4.core.design.components.HabitatArcGauge
import com.habitat.companion.v4.core.design.components.HabitatSurfaceCard
import com.habitat.companion.v4.core.design.motion.HabitatExpressiveMotion
import com.habitat.companion.v4.core.design.motion.habitatHitImpact
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.curbox.CurboxConnectionStatus
import com.habitat.companion.v4.core.domain.curbox.CurboxFocusPhase

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TodayHeroCard(
    state: TodayUiState,
    onBadgeTap: () -> Unit,
    onOpenFocus: () -> Unit,
    onOpenSubmitProof: () -> Unit,
    onOpenProofGallery: () -> Unit,
    onOpenWrapped: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focus = state.curbox.focusState
    val unlock = state.timeBank.activeSession
    val conn = state.curbox.connection
    val statusText = when {
        focus.active && focus.focusPhase == CurboxFocusPhase.BREAK -> "Break • ${focus.remainingMinutes}m"
        focus.active -> "Hard Focus • ${focus.remainingMinutes}m"
        unlock != null -> "Unlocked • ${unlock.plannedMinutes}m"
        conn.isGranted -> "Protected"
        conn.status == CurboxConnectionStatus.PERMISSION_NEEDED -> "Grant Access"
        else -> "Offline"
    }
    val statusActive = focus.active || conn.isGranted
    val dotColor = when {
        unlock != null -> MaterialTheme.colorScheme.error
        statusActive -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outline
    }

    val balanceProgress = (state.timeBank.balanceMinutes / 60f).coerceIn(0.06f, 1f)

    HabitatSurfaceCard(modifier = modifier, useContainerHigh = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier
                        .clickable(onClick = onOpenFocus)
                        .testTag("today_live_status_pill"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(dotColor),
                        )
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelMedium.tabular(),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = state.greeting.headline,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = state.greeting.subtext,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .habitatHitImpact(state.badgeTapCount + state.celebrationTrigger)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .clickable(onClick = onBadgeTap)
                    .testTag("today_habitat_badge"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = stringResource(R.string.cd_habitat_badge),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        AnimatedVisibility(
            visible = state.secretReaction != null,
            enter = fadeIn(HabitatExpressiveMotion.effectsFast()),
            exit = fadeOut(HabitatExpressiveMotion.effectsFast()),
        ) {
            state.secretReaction?.let { line ->
                Text(
                    text = line,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .testTag("today_secret_reaction"),
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            HabitatArcGauge(
                progress = balanceProgress,
                size = 136.dp,
                strokeWidth = 11.dp,
                useErrorTint = unlock != null,
                modifier = Modifier.clickable(onClick = onOpenFocus),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${state.timeBank.balanceMinutes}m",
                        style = MaterialTheme.typography.headlineLarge.tabular().copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Bum Time",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatMiniPill("Earned", "+${state.timeBank.earnedTodayMinutes}m")
                    StatMiniPill("Spent", "-${state.timeBank.spentTodayMinutes}m")
                    StatMiniPill("Screen", state.curbox.screenTimeTodayMinutes?.let { "${it}m" } ?: "—")
                    StatMiniPill("Reels", state.curbox.reelsToday?.toString() ?: "—")
                }
                TextButton(
                    onClick = onOpenProofGallery,
                    modifier = Modifier.testTag("today_open_proof_gallery"),
                ) {
                    Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (state.pendingProofCount > 0) {
                            "Vault (${state.savedProofCount}) • ${state.pendingProofCount} pending"
                        } else {
                            "Vault (${state.savedProofCount})"
                        },
                        style = MaterialTheme.typography.labelMedium.tabular(),
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = onOpenSubmitProof,
                shape = CircleShape,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("today_open_submit_proof"),
            ) {
                Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Snap Proof")
            }
            OutlinedButton(
                onClick = onOpenWrapped,
                shape = CircleShape,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("today_open_wrapped"),
            ) {
                Text("Wrapped")
            }
        }
    }
}

@Composable
private fun StatMiniPill(label: String, value: String) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.tabular().copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
