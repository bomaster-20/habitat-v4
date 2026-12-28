package com.habitat.companion.v4.feature.tasks

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphIconButton
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphSheetHandle
import com.habitat.companion.v4.core.design.expressive.HabitatLiquidButton
import com.habitat.companion.v4.core.design.expressive.HabitatLiquidButtonGroup
import com.habitat.companion.v4.core.design.expressive.HabitatLiquidToggle
import com.habitat.companion.v4.core.design.motion.HabitatActionId
import com.habitat.companion.v4.core.design.yap.HabitatVoiceYapOrb
import com.habitat.companion.v4.core.design.yap.HabitatVoiceWaveformStrip
import com.habitat.companion.v4.core.domain.model.SpeechLanguageMode
import com.habitat.companion.v4.core.domain.tasks.ParsedTaskDump
import com.habitat.companion.v4.core.domain.yap.YapReviewItem
import com.habitat.companion.v4.core.domain.yap.YapSplitParser
import com.habitat.companion.v4.integration.speech.HabitatSpeechController

/**
 * 2-Step Morphing Voice Yap Window:
 * Step 1: Liquid ShapeMorphCache Mic Orb + zero-alloc RMS waveform + Local/AI selector.
 * Step 2: Mandatory Quick Review with checkboxes, 30m default, Split ×1..×3 & 24 Tag Presets.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceYapSheet(
    controller: HabitatSpeechController,
    initialLanguage: SpeechLanguageMode,
    initialAutoRestart: Boolean,
    hintText: String = "Yap freely… pauses won't cut you off.",
    onApplyTranscript: (String) -> Unit,
    onDismiss: () -> Unit,
    onApplyBatch: ((List<ParsedTaskDump>) -> Unit)? = null,
    hasGeminiKey: Boolean = true,
    onConfigureGeminiKey: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val state by controller.state.collectAsStateWithLifecycle()
    var language by remember { mutableStateOf(initialLanguage) }
    var autoRestart by remember { mutableStateOf(initialAutoRestart) }
    var useAiBadge by remember { mutableStateOf(false) }
    var step by remember { mutableIntStateOf(0) } // 0 = Yap, 1 = Quick Review
    var reviewItems by remember { mutableStateOf<List<YapReviewItem>>(emptyList()) }
    var permissionDenied by remember { mutableStateOf(false) }

    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            permissionDenied = false
            controller.start(language, autoRestart)
        } else {
            permissionDenied = true
        }
    }

    DisposableEffect(Unit) { onDispose { controller.stop() } }

    val toggleListen = {
        if (state.isListening) controller.stop()
        else {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
            if (granted) controller.start(language, autoRestart)
            else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    ModalBottomSheet(
        onDismissRequest = { controller.stop(); onDismiss() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        dragHandle = { HabitatMorphSheetHandle() },
        containerColor = cs.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 26.dp).testTag("voice_yap_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(if (step == 0) "Voice Yap" else "Review Tasks", style = MaterialTheme.typography.titleLarge)
                    Text(if (step == 0) hintText else "Split, tag & confirm before saving.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                }
                HabitatMorphIconButton(actionId = HabitatActionId.CLOSE_SHEET, onClick = { controller.stop(); onDismiss() }, contentDescription = "Close yap window")
            }

            AnimatedContent(targetState = step, label = "voice_yap_step") { activeStep ->
                if (activeStep == 0) {
                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        val modes = SpeechLanguageMode.entries
                        HabitatLiquidButtonGroup(
                            options = modes.map { it.label },
                            selectedIndex = modes.indexOf(language),
                            onSelect = { idx -> language = modes[idx] },
                            modifier = Modifier.testTag("yap_lang_group"),
                        )
                        HabitatVoiceYapOrb(listening = state.isListening, rmsNormalized = state.rmsNormalized, onClick = toggleListen)
                        HabitatVoiceWaveformStrip(listening = state.isListening, rmsNormalized = state.rmsNormalized)
                        Text(
                            when {
                                state.isListening -> "Listening continuously… tap orb to pause"
                                permissionDenied -> "Mic permission denied — type freely below."
                                !state.isAvailable -> "Speech service unavailable — type below."
                                else -> "Tap orb to talk (zero audio saved)."
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = cs.onSurfaceVariant,
                        )
                        OutlinedTextField(
                            value = state.combinedTranscript,
                            onValueChange = controller::setTranscript,
                            modifier = Modifier.fillMaxWidth().testTag("yap_transcript_input"),
                            placeholder = { Text("e.g. Solve 30 anatomy MCQs and then review physio slides 60m") },
                            minLines = 3,
                            maxLines = 5,
                        )
                        state.errorMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = cs.tertiary) }
                        HabitatLiquidButtonGroup(
                            options = listOf("Local Split", "AI Tag Hint"),
                            selectedIndex = if (useAiBadge) 1 else 0,
                            onSelect = { useAiBadge = it == 1 },
                        )
                        if (!hasGeminiKey && onConfigureGeminiKey != null) {
                            HabitatLiquidButton(
                                onClick = {
                                    controller.stop()
                                    onDismiss()
                                    onConfigureGeminiKey()
                                },
                                tonal = true,
                                modifier = Modifier.fillMaxWidth().testTag("yap_configure_gemini_btn"),
                            ) {
                                Text("Configure Gemini key", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Auto-restart after pauses", style = MaterialTheme.typography.bodyMedium)
                            HabitatLiquidToggle(checked = autoRestart, onCheckedChange = { autoRestart = it })
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            HabitatLiquidButton(onClick = toggleListen, outlined = true, modifier = Modifier.weight(1f).testTag("yap_toggle_listen")) {
                                Text(if (state.isListening) "Stop" else "Listen", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            }
                            HabitatLiquidButton(
                                onClick = {
                                    controller.stop()
                                    val text = state.combinedTranscript.trim()
                                    reviewItems = YapSplitParser.parseToReviewItems(text, System.currentTimeMillis())
                                    step = 1
                                },
                                enabled = state.combinedTranscript.isNotBlank(),
                                modifier = Modifier.weight(1.2f).testTag("yap_review_next_btn"),
                            ) {
                                Text("Quick Review →", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                } else {
                    VoiceYapReviewStep(
                        items = reviewItems,
                        aiRefined = useAiBadge,
                        onUpdateItem = { idx, updated ->
                            reviewItems = reviewItems.toMutableList().apply { if (idx in indices) set(idx, updated) }
                        },
                        onBack = { step = 0 },
                        onConfirm = {
                            val selected = reviewItems.filter { it.selected }
                            val rawText = state.combinedTranscript.trim()
                            controller.stop()
                            if (onApplyBatch != null && selected.isNotEmpty()) {
                                onApplyBatch(selected.map { it.parsedDump })
                            } else if (rawText.isNotEmpty()) {
                                onApplyTranscript(rawText)
                            }
                            controller.clear()
                            onDismiss()
                        },
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}
