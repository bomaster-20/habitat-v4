package com.habitat.companion.v4.feature.today

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.habitat.companion.v4.core.design.components.HabitatArcGauge
import com.habitat.companion.v4.core.design.components.HabitatProgressBar
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.timebank.TimeBankSummary

/** Preset 1: Asymmetric living arc gauge beside large balance + liquid piggy pill. */
@Composable
internal fun HeroLivingVaultArcContent(bank: TimeBankSummary, onOpenBumTimeBank: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val pct = (bank.balanceMinutes.toFloat() / 90f).coerceIn(0f, 1f)
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("${bank.balanceMinutes}", style = MaterialTheme.typography.headlineLarge.copy(fontSize = 44.sp, lineHeight = 46.sp, fontWeight = FontWeight.Bold).tabular(), color = cs.onSurface)
                Text("min", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, modifier = Modifier.padding(bottom = 6.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = cs.secondaryContainer, modifier = Modifier.clip(CircleShape).clickable(onClick = onOpenBumTimeBank)) {
                    Text("Piggy ${bank.piggyBankMinutes}m", style = MaterialTheme.typography.labelSmall.tabular(), color = cs.onSecondaryContainer, modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp))
                }
                Text("+${bank.earnedTodayMinutes}m today", style = MaterialTheme.typography.labelSmall.tabular(), color = cs.primary)
            }
            HabitatProgressBar(progress = pct, height = 7.dp)
        }
        HabitatArcGauge(progress = pct, size = 86.dp, strokeWidth = 8.dp) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${(pct * 100).toInt()}%", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold).tabular(), color = cs.onSurface)
                Text("CAP", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.8.sp), color = cs.onSurfaceVariant)
            }
        }
    }
}

/** Preset 2: High-contrast editorial serif numeral ticket with crisp hairline divider. */
@Composable
internal fun HeroEditorialSerifTicketContent(bank: TimeBankSummary, onOpenBumTimeBank: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                "${bank.balanceMinutes} min",
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 46.sp, lineHeight = 48.sp).tabular(),
                color = cs.onSurface,
            )
            Column(horizontalAlignment = Alignment.End, modifier = Modifier.clickable(onClick = onOpenBumTimeBank)) {
                Text("PIGGY VAULT", style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp), color = cs.onSurfaceVariant)
                Text("${bank.piggyBankMinutes}m", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold).tabular(), color = cs.primary)
            }
        }
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.7f))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Earned +${bank.earnedTodayMinutes}m", style = MaterialTheme.typography.labelMedium.tabular(), color = cs.primary)
            Text("Spent −${bank.spentTodayMinutes}m", style = MaterialTheme.typography.labelMedium.tabular(), color = cs.onSurfaceVariant)
            if (bank.expiredTodayMinutes > 0) {
                Text("Exp ${bank.expiredTodayMinutes}m", style = MaterialTheme.typography.labelMedium.tabular(), color = cs.error)
            }
        }
    }
}

/** Preset 3: High-density dual-column M3E split bento tile. */
@Composable
internal fun HeroCompactSplitBentoContent(bank: TimeBankSummary, onOpenBumTimeBank: () -> Unit) {
    val tokens = LocalHabitatDesignTokens.current
    val cs = MaterialTheme.colorScheme
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(16.dp),
            color = cs.primaryContainer.copy(alpha = 0.5f),
            border = BorderStroke(tokens.hairlineWidth, cs.primary.copy(alpha = 0.35f)),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("AVAILABLE", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = cs.primary)
                Text("${bank.balanceMinutes}m", style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold).tabular(), color = cs.onSurface)
                Text("+${bank.earnedTodayMinutes}m / −${bank.spentTodayMinutes}m", style = MaterialTheme.typography.labelSmall.tabular(), color = cs.onSurfaceVariant)
            }
        }
        Surface(
            modifier = Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).clickable(onClick = onOpenBumTimeBank),
            shape = RoundedCornerShape(16.dp),
            color = cs.surfaceContainerLow,
            border = BorderStroke(tokens.hairlineWidth, cs.outlineVariant.copy(alpha = 0.7f)),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("PIGGY BANK", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurfaceVariant)
                Text("${bank.piggyBankMinutes}m", style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold).tabular(), color = cs.onSurface)
                Text("Tap to exchange", style = MaterialTheme.typography.labelSmall, color = cs.primary)
            }
        }
    }
}
