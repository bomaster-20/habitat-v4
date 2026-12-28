package com.habitat.companion.v4.feature.tasks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.expressive.HabitatLiquidButton
import com.habitat.companion.v4.core.design.expressive.HabitatLiquidButtonGroup
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.tags.HabitatTagPresets
import com.habitat.companion.v4.core.domain.yap.YapReviewItem

/**
 * Step 2 of 2-Step Voice Yap: Quick Review with checkboxes, 30m default, Split ×1/×2/×3,
 * searchable 24 Tag Presets, calendar routing hint, and emerald +Xm Bum Time payout preview.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun VoiceYapReviewStep(
    items: List<YapReviewItem>,
    aiRefined: Boolean,
    onUpdateItem: (Int, YapReviewItem) -> Unit,
    onBack: () -> Unit,
    onConfirm: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val tokens = LocalHabitatDesignTokens.current
    var tagSearch by remember { mutableStateOf("") }
    val presetChoices = remember(tagSearch) { HabitatTagPresets.search(tagSearch).take(10) }
    val selectedCount = items.count { it.selected }
    val totalReward = items.filter { it.selected }.sumOf { it.estimatedRewardMinutes }

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Quick Review · $selectedCount selected", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
            Surface(shape = CircleShape, color = if (aiRefined) cs.primaryContainer else cs.surfaceContainerHigh) {
                Text(
                    if (aiRefined) "AI Refined" else "Local Split",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (aiRefined) cs.onPrimaryContainer else cs.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items.forEachIndexed { idx, item ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = cs.surfaceContainerHigh,
                    border = BorderStroke(tokens.hairlineWidth, if (item.selected) cs.primary.copy(alpha = 0.55f) else cs.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Checkbox(
                                checked = item.selected,
                                onCheckedChange = { onUpdateItem(idx, item.copy(selected = it)) },
                            )
                            Text(
                                item.title,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Surface(shape = CircleShape, color = cs.primaryContainer) {
                                Text(
                                    "+${item.estimatedRewardMinutes}m",
                                    style = MaterialTheme.typography.labelSmall.tabular().copy(fontWeight = FontWeight.Bold),
                                    color = cs.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${item.durationMinutes}m · → ${item.targetCalendarHint}", style = MaterialTheme.typography.labelSmall.tabular(), color = cs.onSurfaceVariant)
                            HabitatLiquidButtonGroup(
                                options = listOf("×1", "×2", "×3"),
                                selectedIndex = (item.splitFactor - 1).coerceIn(0, 2),
                                onSelect = { sIdx ->
                                    val factor = sIdx + 1
                                    val reward = if (item.parsedDump.isBumFiller) 0 else (10 * factor)
                                    onUpdateItem(idx, item.copy(splitFactor = factor, durationMinutes = factor * 30, estimatedRewardMinutes = reward))
                                },
                                modifier = Modifier.fillMaxWidth(0.56f),
                            )
                        }
                        Text(
                            "Chops longer tasks into smaller subtasks (×1 light · ×2 standard · ×3 max).",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant,
                        )
                        if (item.tagIds.isNotEmpty()) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                item.tagIds.forEach { tagId ->
                                    Surface(shape = CircleShape, color = cs.secondaryContainer) {
                                        Text("#$tagId", style = MaterialTheme.typography.labelSmall, color = cs.onSecondaryContainer, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        OutlinedTextField(
            value = tagSearch,
            onValueChange = { tagSearch = it },
            placeholder = { Text("Search 24 tag presets (adds to first selected)…") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("yap_tag_search"),
        )
        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            presetChoices.forEach { preset ->
                Surface(
                    shape = CircleShape,
                    color = cs.surfaceContainerHigh,
                    border = BorderStroke(tokens.hairlineWidth, cs.outlineVariant),
                    modifier = Modifier.clip(CircleShape).clickable {
                        val targetIdx = items.indexOfFirst { it.selected }
                        if (targetIdx >= 0) {
                            val cur = items[targetIdx]
                            val nextTags = (cur.tagIds + preset.id).distinct().take(3)
                            onUpdateItem(targetIdx, cur.copy(tagIds = nextTags, targetCalendarHint = preset.calendarHint, parsedDump = cur.parsedDump.copy(tags = nextTags)))
                        }
                    },
                ) {
                    Text("#${preset.label}", style = MaterialTheme.typography.labelSmall, maxLines = 1, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HabitatLiquidButton(onClick = onBack, outlined = true, modifier = Modifier.weight(0.9f)) {
                Text("Back", maxLines = 1, softWrap = false)
            }
            HabitatLiquidButton(
                onClick = onConfirm,
                enabled = selectedCount > 0,
                modifier = Modifier.weight(1.4f).testTag("yap_confirm_batch_btn"),
            ) {
                Text("Save $selectedCount · +${totalReward}m", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
