package com.habitat.companion.v4.feature.tasks

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.components.HabitatSurfaceCard
import com.habitat.companion.v4.core.design.motion.HabitatExpressiveMotion
import com.habitat.companion.v4.core.design.motion.habitatHitImpact
import com.habitat.companion.v4.core.design.motion.rememberHabitatHapticSnap
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.tasks.ParsedTaskDump
import kotlinx.coroutines.delay

/**
 * Offline-first voice & text dump bar.
 * Uses system RecognizerIntent (zero RECORD_AUDIO permission) with graceful fallback when unavailable.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TaskDumpBar(
    draft: String,
    parsed: ParsedTaskDump?,
    voiceAiRefineEnabled: Boolean,
    refiningWithAi: Boolean,
    onDraftChange: (String) -> Unit,
    onVoiceTranscript: (String) -> Unit,
    onSaveDump: () -> Unit,
    onRefineWithAi: () -> Unit,
    onReportMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hapticSnap = rememberHabitatHapticSnap()
    val reduced = LocalReducedMotion.current
    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val top = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!top.isNullOrBlank()) {
                hapticSnap()
                onVoiceTranscript(top)
            }
        }
    }

    val previewTokens = remember(parsed) { buildPreviewTokens(parsed) }
    var visibleChipCount by remember(parsed) { mutableIntStateOf(if (reduced) previewTokens.size else 0) }
    LaunchedEffect(previewTokens, reduced) {
        if (reduced) {
            visibleChipCount = previewTokens.size
            return@LaunchedEffect
        }
        visibleChipCount = 0
        for (i in 1..previewTokens.size) {
            delay(40L)
            visibleChipCount = i
        }
    }

    HabitatSurfaceCard(useContainerHigh = true, modifier = modifier) {
        Text("Quick Dump", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = draft,
            onValueChange = onDraftChange,
            placeholder = { Text("e.g., NEU205 Ch 3 tomorrow 5pm high priority: read notes, Anki deck") },
            minLines = 1,
            maxLines = 4,
            trailingIcon = {
                IconButton(
                    onClick = {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak a task or list of steps")
                        }
                        try {
                            speechLauncher.launch(intent)
                        } catch (_: ActivityNotFoundException) {
                            onReportMessage("System voice recognizer unavailable — type your task instead.")
                        }
                    },
                    modifier = Modifier.testTag("tasks_voice_mic_button"),
                ) {
                    Icon(Icons.Outlined.Mic, contentDescription = "Voice dump")
                }
            },
            modifier = Modifier.fillMaxWidth().testTag("tasks_dump_input"),
        )

        if (parsed != null) {
            Spacer(Modifier.height(8.dp))
            if (parsed.isBumFiller) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.habitatHitImpact(draft.length),
                ) {
                    Text(
                        text = "0m • ${parsed.bumRoast.orEmpty()}",
                        style = MaterialTheme.typography.labelMedium.tabular(),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
                Spacer(Modifier.height(6.dp))
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                previewTokens.forEachIndexed { idx, chipText ->
                    AnimatedVisibility(
                        visible = idx < visibleChipCount,
                        enter = fadeIn(HabitatExpressiveMotion.effectsFast()) +
                            scaleIn(HabitatExpressiveMotion.spatialFast(), initialScale = 0.86f),
                    ) {
                        AssistChip(
                            onClick = {},
                            label = { Text(chipText, style = MaterialTheme.typography.labelSmall.tabular()) },
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (voiceAiRefineEnabled && draft.isNotBlank()) {
                OutlinedButton(
                    onClick = onRefineWithAi,
                    enabled = !refiningWithAi,
                    modifier = Modifier.testTag("tasks_refine_ai_button"),
                ) {
                    if (refiningWithAi) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text("Refine")
                }
            }
            Button(
                onClick = {
                    hapticSnap()
                    onSaveDump()
                },
                enabled = draft.isNotBlank(),
                modifier = Modifier.weight(1f).testTag("tasks_dump_save_button"),
            ) {
                Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Dump Task")
            }
        }
    }
}

private fun buildPreviewTokens(parsed: ParsedTaskDump?): List<String> {
    if (parsed == null) return emptyList()
    return buildList {
        add(parsed.category)
        if (parsed.priority.sortRank > 0) add(parsed.priority.label)
        add(parsed.suggestedTier.label)
        if (parsed.subtasks.isNotEmpty()) add("${parsed.subtasks.size} steps")
        parsed.tags.take(3).forEach { add("#$it") }
    }
}
