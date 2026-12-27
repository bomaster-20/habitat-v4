package com.habitat.companion.v4.feature.tasks

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import com.habitat.companion.v4.core.design.components.HabitatProgressBar
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphButton
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphChip
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphIconButton
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphSheetHandle
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphSwitch
import com.habitat.companion.v4.core.design.motion.HabitatActionId
import com.habitat.companion.v4.core.design.motion.HabitatMorphIcon
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.domain.model.SpeechLanguageMode
import com.habitat.companion.v4.integration.speech.HabitatSpeechController

/**
 * Custom in-app continuous SpeechRecognizer Yap Window.
 * Live RMS HabitatProgressBar, partial + committed transcript, EN/AR/Auto chips,
 * auto-restart toggle, RECORD_AUDIO runtime permission flow with manual text fallback,
 * zero audio saved/uploaded, clean stop() on dispose.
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
) {
    val context = LocalContext.current
    val tokens = LocalHabitatDesignTokens.current
    val state by controller.state.collectAsStateWithLifecycle()
    var language by remember { mutableStateOf(initialLanguage) }
    var autoRestart by remember { mutableStateOf(initialAutoRestart) }
    var micTrigger by remember { mutableIntStateOf(0) }
    var permissionDenied by remember { mutableStateOf(false) }

    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            permissionDenied = false
            micTrigger++
            controller.start(language, autoRestart)
        } else {
            permissionDenied = true
        }
    }

    DisposableEffect(Unit) {
        onDispose { controller.stop() }
    }

    ModalBottomSheet(
        onDismissRequest = { controller.stop(); onDismiss() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        dragHandle = { HabitatMorphSheetHandle() },
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .testTag("voice_yap_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Voice Yap Window", style = MaterialTheme.typography.titleLarge)
                    Text(hintText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                HabitatMorphIconButton(
                    actionId = HabitatActionId.CLOSE_SHEET,
                    onClick = { controller.stop(); onDismiss() },
                    contentDescription = "Close yap window",
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SpeechLanguageMode.entries.forEach { mode ->
                    HabitatMorphChip(
                        label = mode.label,
                        selected = language == mode,
                        onClick = { language = mode },
                        testTag = "yap_lang_${mode.name.lowercase()}",
                    )
                }
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(tokens.hairlineWidth, if (state.isListening) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HabitatMorphIcon(
                            idleIcon = Icons.Outlined.Mic,
                            activeIcon = Icons.Filled.Stop,
                            active = state.isListening,
                            trigger = micTrigger,
                            passiveKey = state.isListening,
                            motionKind = IconMotionKind.SPRING_POP,
                            tint = if (state.isListening) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            contentDescription = "Microphone state",
                            iconSize = 22.dp,
                        )
                        Text(
                            when {
                                state.isListening -> "Listening continuously…"
                                permissionDenied -> "Mic permission denied — type below instead."
                                !state.isAvailable -> "Speech service unavailable — type below."
                                else -> "Tap Listen to start (zero audio stored)."
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    HabitatProgressBar(progress = if (state.isListening) state.rmsNormalized.coerceIn(0.04f, 1f) else 0f, height = 8.dp)
                }
            }

            OutlinedTextField(
                value = state.combinedTranscript,
                onValueChange = controller::setTranscript,
                modifier = Modifier.fillMaxWidth().testTag("yap_transcript_input"),
                placeholder = { Text("Your words appear live here — or type directly.") },
                minLines = 3,
                maxLines = 5,
            )

            state.errorMessage?.let { err ->
                Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Auto-restart after pauses", style = MaterialTheme.typography.bodyMedium)
                HabitatMorphSwitch(checked = autoRestart, onCheckedChange = { autoRestart = it })
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HabitatMorphButton(
                    actionId = HabitatActionId.VOICE_YAP,
                    outlined = true,
                    onClick = {
                        if (state.isListening) {
                            micTrigger++
                            controller.stop()
                        } else {
                            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                micTrigger++
                                controller.start(language, autoRestart)
                            } else {
                                micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("yap_toggle_listen"),
                ) {
                    Text(if (state.isListening) "Stop" else "Listen", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                }
                HabitatMorphButton(
                    actionId = HabitatActionId.COMPLETE_TASK,
                    onClick = {
                        val finalText = state.combinedTranscript.trim()
                        controller.stop()
                        if (finalText.isNotEmpty()) onApplyTranscript(finalText)
                        controller.clear()
                        onDismiss()
                    },
                    enabled = state.combinedTranscript.isNotBlank(),
                    modifier = Modifier.weight(1f).testTag("yap_apply_btn"),
                ) {
                    Text("Use Text", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}
