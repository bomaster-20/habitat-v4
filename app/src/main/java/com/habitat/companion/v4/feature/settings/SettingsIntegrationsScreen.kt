package com.habitat.companion.v4.feature.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.habitat.companion.v4.core.design.components.HabitatSurfaceCard
import com.habitat.companion.v4.core.design.components.LocalFrictionGate
import com.habitat.companion.v4.core.domain.friction.FrictionRuleRegistry
import com.habitat.companion.v4.core.domain.integrations.IntegrationStateResolver
import com.habitat.companion.v4.core.domain.proof.ProofStrictness
import kotlinx.coroutines.delay

/**
 * Calm 3-Card Integrations Hub (Slice B rebuild):
 *  1. Gemini & AI (permanent top card: BYOK vault, ping, presets, OCR 768px, honest RPD meter)
 *  2. Curbox (routes/embeds untouched Slice A 4-section engine, zero "Option C" jargon)
 *  3. Calendar (R/W events only)
 *  + Compact bottom OS Permissions chip strip (Notifications, Camera, Mic, Calendar).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SettingsIntegrationsScreen(
    state: SettingsUiState,
    viewModel: SettingsViewModel,
    focusAnchorId: String? = null,
    calendarSettingsSlot: (@Composable () -> Unit)? = null,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val gate = LocalFrictionGate.current
    val cs = MaterialTheme.colorScheme

    var cameraGranted by remember { mutableStateOf(hasPerm(context, Manifest.permission.CAMERA)) }
    var micGranted by remember { mutableStateOf(hasPerm(context, Manifest.permission.RECORD_AUDIO)) }
    var notifGranted by remember {
        mutableStateOf(Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || hasPerm(context, Manifest.permission.POST_NOTIFICATIONS))
    }
    var calReadGranted by remember { mutableStateOf(hasPerm(context, Manifest.permission.READ_CALENDAR)) }
    var calWriteGranted by remember { mutableStateOf(hasPerm(context, Manifest.permission.WRITE_CALENDAR)) }
    var activePulseAnchor by remember { mutableStateOf<String?>(null) }

    val geminiRequester = remember { BringIntoViewRequester() }
    val curboxRequester = remember { BringIntoViewRequester() }
    val calendarRequester = remember { BringIntoViewRequester() }

    LaunchedEffect(focusAnchorId) {
        when (focusAnchorId) {
            "gemini_card", "gemini_quota" -> { geminiRequester.bringIntoView(); activePulseAnchor = "gemini_card" }
            "curbox_card" -> { curboxRequester.bringIntoView(); activePulseAnchor = "curbox_card" }
            "calendar_card" -> { calendarRequester.bringIntoView(); activePulseAnchor = "calendar_card" }
        }
        if (focusAnchorId != null) { delay(1_200L); activePulseAnchor = null }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                cameraGranted = hasPerm(context, Manifest.permission.CAMERA)
                micGranted = hasPerm(context, Manifest.permission.RECORD_AUDIO)
                notifGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || hasPerm(context, Manifest.permission.POST_NOTIFICATIONS)
                calReadGranted = hasPerm(context, Manifest.permission.READ_CALENDAR)
                calWriteGranted = hasPerm(context, Manifest.permission.WRITE_CALENDAR)
                viewModel.modules.rebindCurboxOnResume()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val openAppSettings = {
        runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
            context.startActivity(intent)
        }
    }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        cameraGranted = granted; if (!granted) openAppSettings()
    }
    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        micGranted = granted; if (!granted) openAppSettings()
    }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notifGranted = granted; if (granted) viewModel.setTamperNotifications(true) else openAppSettings()
    }
    val calLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        calReadGranted = res[Manifest.permission.READ_CALENDAR] == true
        calWriteGranted = res[Manifest.permission.WRITE_CALENDAR] == true
        if (!calReadGranted && !calWriteGranted) openAppSettings()
    }
    val curboxPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { viewModel.refreshCurbox() }

    val geminiState = remember(state.hasApiKey, state.settings.geminiLastPingOk) {
        IntegrationStateResolver.resolveGemini(state.hasApiKey, state.settings.geminiLastPingOk)
    }
    val curboxState = remember(state.curbox, state.settings.curboxMode) {
        val c = state.curbox
        IntegrationStateResolver.resolveCurbox(c.connection.status, c.connection.isGranted, c.connection.isBound, c.integrityReport.hasTamper, c.activeUnlockEndsAtMs > 0L, c.unlockConditionRegistered, state.settings.curboxMode)
    }
    val calState = remember(calReadGranted, calWriteGranted) { IntegrationStateResolver.resolveCalendar(calReadGranted, calWriteGranted, 0) }
    val s = state.settings

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Card 1 — Gemini & AI (permanent top card)
        PulseAnchorBox(activePulseAnchor == "gemini_card", geminiRequester, "integration_card_gemini") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("1 · Gemini & AI", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                    ReadinessDotPill(geminiState.label, geminiState.tone, onClick = { viewModel.testGeminiConnection() })
                }
                SettingsGeminiCard(
                    settings = s, hasApiKey = state.hasApiKey, pinging = state.pingInProgress,
                    pingMessage = state.pingMessage, pingIsError = state.pingIsError,
                    onSaveApiKey = viewModel::saveApiKey, onClearApiKey = viewModel::clearApiKey,
                    onTestConnection = viewModel::testGeminiConnection, onSelectModelId = viewModel::setGeminiModelId,
                    onOcrHighDetailChange = viewModel::setGeminiOcrHighDetail, onRpdBudgetChange = viewModel::setGeminiRpdBudget,
                    onRequestQuickMinutes = { next ->
                        val dir = FrictionRuleRegistry.classifyNumericIncrease(s.proofQuickMinutes, next)
                        if (gate != null) gate.request(FrictionRuleRegistry.PROOF_PAYOUT, dir, "Quick ${s.proofQuickMinutes}m", "Quick ${next}m") { viewModel.applyQuickMinutes(next) }
                        else viewModel.applyQuickMinutes(next)
                    },
                    onRequestDeepMinutes = { next ->
                        val dir = FrictionRuleRegistry.classifyNumericIncrease(s.proofDeepMinutes, next)
                        if (gate != null) gate.request(FrictionRuleRegistry.PROOF_PAYOUT, dir, "Deep ${s.proofDeepMinutes}m", "Deep ${next}m") { viewModel.applyDeepMinutes(next) }
                        else viewModel.applyDeepMinutes(next)
                    },
                    onRequestHeavyMinutes = { next ->
                        val dir = FrictionRuleRegistry.classifyNumericIncrease(s.proofHeavyMinutes, next)
                        if (gate != null) gate.request(FrictionRuleRegistry.PROOF_PAYOUT, dir, "Heavy ${s.proofHeavyMinutes}m", "Heavy ${next}m") { viewModel.applyHeavyMinutes(next) }
                        else viewModel.applyHeavyMinutes(next)
                    },
                    onRequestFailMinutes = { next ->
                        val dir = FrictionRuleRegistry.classifyNumericIncrease(s.proofFailMinutes, next)
                        if (gate != null) gate.request(FrictionRuleRegistry.PROOF_FAIL_PAYOUT, dir, "FAIL ${s.proofFailMinutes}m", "FAIL ${next}m") { viewModel.applyFailMinutes(next) }
                        else viewModel.applyFailMinutes(next)
                    },
                    onRequestStrictness = { next: ProofStrictness ->
                        val dir = FrictionRuleRegistry.classifyNumericDecreaseIsLoosening(s.proofStrictness.rank, next.rank)
                        if (gate != null) gate.request(FrictionRuleRegistry.PROOF_STRICTNESS, dir, s.proofStrictness.label, next.label) { viewModel.applyProofStrictness(next) }
                        else viewModel.applyProofStrictness(next)
                    },
                    onRequestVerificationEnabled = { next ->
                        val dir = FrictionRuleRegistry.classifyBooleanDisableIsLoosening(s.proofVerificationEnabled, next)
                        if (gate != null) gate.request(FrictionRuleRegistry.PROOF_VERIFICATION_TOGGLE, dir, if (s.proofVerificationEnabled) "ON" else "OFF", if (next) "ON" else "OFF") { viewModel.applyProofVerificationEnabled(next) }
                        else viewModel.applyProofVerificationEnabled(next)
                    },
                )
            }
        }

        // Card 2 — Curbox (untouched Slice A 4-section screen)
        PulseAnchorBox(activePulseAnchor == "curbox_card", curboxRequester, "integration_card_curbox") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("2 · Curbox", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                    ReadinessDotPill(curboxState.label, curboxState.tone, onClick = viewModel::refreshCurbox)
                }
                SettingsIntegrationsCurboxSection(state, viewModel) { curboxPermLauncher.launch(it) }
            }
        }

        // Card 3 — Calendar (R/W events only)
        PulseAnchorBox(activePulseAnchor == "calendar_card", calendarRequester, "integration_card_calendar") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("3 · Calendar", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                    ReadinessDotPill(calState.label, calState.tone, onClick = { calLauncher.launch(arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)) })
                }
                calendarSettingsSlot?.invoke()
            }
        }

        // Compact bottom OS Permissions chip strip
        HabitatSurfaceCard(useContainerHigh = true) {
            Text("OS Permissions", style = MaterialTheme.typography.titleSmall)
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = notifGranted,
                    onClick = { if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) else openAppSettings() },
                    label = { Text(if (notifGranted) "Notifications ✓" else "Notifications") },
                    modifier = Modifier.testTag("settings_perm_notifications"),
                )
                FilterChip(selected = cameraGranted, onClick = { cameraLauncher.launch(Manifest.permission.CAMERA) }, label = { Text(if (cameraGranted) "Camera ✓" else "Camera") }, modifier = Modifier.testTag("settings_perm_camera"))
                FilterChip(selected = micGranted, onClick = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) }, label = { Text(if (micGranted) "Mic ✓" else "Mic") }, modifier = Modifier.testTag("settings_perm_mic"))
                FilterChip(selected = calReadGranted && calWriteGranted, onClick = { calLauncher.launch(arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)) }, label = { Text(if (calReadGranted && calWriteGranted) "Calendar R/W ✓" else "Calendar") }, modifier = Modifier.testTag("settings_perm_calendar"))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PulseAnchorBox(pulsing: Boolean, requester: BringIntoViewRequester, tag: String, content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().bringIntoViewRequester(requester).testTag(tag),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.background.copy(alpha = 0f),
        border = if (pulsing) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
    ) {
        Box(modifier = Modifier.padding(if (pulsing) 4.dp else 0.dp)) { content() }
    }
}

private fun hasPerm(context: android.content.Context, perm: String): Boolean =
    ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
