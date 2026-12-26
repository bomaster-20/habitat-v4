package com.habitat.companion.v4.feature.onboarding

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habitat.companion.v4.core.design.components.HabitatSurfaceCard
import com.habitat.companion.v4.core.design.motion.HabitatIconButton
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.curbox.CurboxConnectionStatus
import com.habitat.companion.v4.core.domain.onboarding.SetupNodeStatus
import com.habitat.companion.v4.integration.curbox.CurboxBinderClient

/**
 * 5-Step Guided Setup Wizard with interactive visual node map
 * (Tasks.org -> CameraX -> Gemini -> Bum Time -> Curbox). All steps skippable.
 */
@Composable
fun SetupWizardScreen(
    viewModel: SetupWizardViewModel,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val tokens = LocalHabitatDesignTokens.current
    var apiKeyDraft by remember { mutableStateOf("") }

    fun refreshOs() {
        val cam = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        val notif = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        val tasksInst = runCatching { context.packageManager.getPackageInfo("org.tasks", 0) }.isSuccess
        val tasksRead = ContextCompat.checkSelfPermission(context, "org.tasks.permission.READ_TASKS") == PackageManager.PERMISSION_GRANTED
        viewModel.updateOsStatus(cam, notif, tasksInst, tasksRead)
    }

    LaunchedEffect(Unit) { refreshOs() }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { refreshOs() }
    val curboxPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { viewModel.discoverCurbox() }

    val steps = listOf("Permissions", "Curbox Link", "Gemini Key", "Tasks.org", "System Check")

    Box(modifier = modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = tokens.screenHorizontalPadding, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HabitatIconButton(
                        onClick = onDone,
                        idleIcon = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Back",
                        motionKind = IconMotionKind.ARROW_NUDGE,
                        forwardArrow = false,
                        modifier = Modifier.testTag("wizard_back"),
                    )
                    Text("Setup Wizard", style = MaterialTheme.typography.headlineSmall)
                }
                Text("${state.report.readyCount}/5 Ready", style = MaterialTheme.typography.labelLarge.tabular(), color = MaterialTheme.colorScheme.primary)
            }

            // Visual Node Map
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                state.report.nodes.forEachIndexed { idx, node ->
                    val dotColor = when (node.status) {
                        SetupNodeStatus.READY -> MaterialTheme.colorScheme.primary
                        SetupNodeStatus.PARTIAL -> MaterialTheme.colorScheme.tertiary
                        SetupNodeStatus.NEEDS_ACTION -> MaterialTheme.colorScheme.error
                    }
                    Surface(
                        modifier = Modifier.clip(CircleShape).clickable { viewModel.selectStep((node.id.stepNumber - 1).coerceIn(0, 4)) },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(tokens.hairlineWidth, if (state.stepIndex == node.id.stepNumber - 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(dotColor))
                            Text(node.id.label, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    if (idx < state.report.nodes.lastIndex) Text("→", color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.align(Alignment.CenterVertically))
                }
            }

            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                steps.forEachIndexed { idx, title ->
                    FilterChip(selected = state.stepIndex == idx, onClick = { viewModel.selectStep(idx) }, label = { Text("${idx + 1}. $title") })
                }
            }

            HabitatSurfaceCard(useContainerHigh = true) {
                when (state.stepIndex) {
                    0 -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("1 · OS Permissions", style = MaterialTheme.typography.titleMedium)
                        Text("Camera powers live proof checks. Notifications enable tamper watch alerts. Zero storage or mic permissions.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Button(onClick = {
                            val list = buildList {
                                add(Manifest.permission.CAMERA)
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            permLauncher.launch(list.toTypedArray())
                        }, shape = CircleShape, modifier = Modifier.fillMaxWidth().testTag("wizard_grant_perms")) {
                            Text(if (state.cameraGranted) "Permissions Checked (Re-check)" else "Grant Camera & Notifications")
                        }
                    }
                    1 -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("2 · Curbox Option C & Group", style = MaterialTheme.typography.titleMedium)
                        Text("Status: ${state.curbox.connection.status.name} · API v${state.curbox.connection.apiVersion}", style = MaterialTheme.typography.labelMedium.tabular(), color = MaterialTheme.colorScheme.primary)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = viewModel::discoverCurbox, shape = CircleShape, modifier = Modifier.weight(1f)) { Text("Discover") }
                            val pkg = state.curbox.connection.selectedPackage
                            if (state.curbox.connection.status == CurboxConnectionStatus.PERMISSION_NEEDED && pkg != null) {
                                Button(onClick = {
                                    runCatching { curboxPermLauncher.launch(Intent(CurboxBinderClient.ACTION_REQUEST_PERMISSION).setPackage(pkg)) }
                                }, shape = CircleShape, modifier = Modifier.weight(1f)) { Text("Allow Access") }
                            }
                        }
                        if (state.curbox.focusGroups.isNotEmpty()) {
                            Text("Default Focus Group", style = MaterialTheme.typography.labelMedium)
                            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                state.curbox.focusGroups.forEach { g ->
                                    FilterChip(selected = state.settings.earlyRelockFocusGroupId == g.id, onClick = { viewModel.selectFocusGroup(g.id) }, label = { Text(g.name) })
                                }
                            }
                        }
                    }
                    2 -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("3 · Gemini BYOK Key & Ping", style = MaterialTheme.typography.titleMedium)
                        Text(if (state.hasApiKey) "Key saved in AndroidKeyStore vault." else "Paste your key to verify proofs & refine task dumps.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedTextField(
                            value = apiKeyDraft,
                            onValueChange = { apiKeyDraft = it },
                            label = { Text("Gemini API key") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Button(onClick = { viewModel.saveApiKeyAndPing(apiKeyDraft); apiKeyDraft = "" }, enabled = apiKeyDraft.isNotBlank() && !state.busy, shape = CircleShape, modifier = Modifier.fillMaxWidth()) {
                            Text("Save & Test Ping")
                        }
                    }
                    3 -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("4 · Tasks.org Live Pull", style = MaterialTheme.typography.titleMedium)
                        Text("${state.localTaskCount} task(s) in habitat.db. Grant Tasks.org read access to pull live lists, or import a .json backup in Tasks.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = {
                                permLauncher.launch(arrayOf("org.tasks.permission.READ_TASKS", "org.tasks.permission.WRITE_TASKS"))
                            }, shape = CircleShape, modifier = Modifier.weight(1f)) { Text("Grant Access") }
                            Button(onClick = viewModel::pullTasksOrg, enabled = state.tasksOrgReadGranted && !state.busy, shape = CircleShape, modifier = Modifier.weight(1f)) { Text("Pull Now") }
                        }
                    }
                    else -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("5 · System Check", style = MaterialTheme.typography.titleMedium)
                        state.report.nodes.forEach { n ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(n.id.label, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                                Text(n.status.label, style = MaterialTheme.typography.labelMedium, color = if (n.status == SetupNodeStatus.READY) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(n.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                state.statusMessage?.let { msg ->
                    Spacer(Modifier.height(6.dp))
                    Text(msg, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { viewModel.finishWizard(onDone) }, modifier = Modifier.testTag("wizard_skip")) { Text("Skip & Finish") }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state.stepIndex > 0) OutlinedButton(onClick = { viewModel.selectStep(state.stepIndex - 1) }, shape = CircleShape) { Text("Back") }
                    Button(
                        onClick = { if (state.stepIndex < 4) viewModel.selectStep(state.stepIndex + 1) else viewModel.finishWizard(onDone) },
                        shape = CircleShape,
                        modifier = Modifier.testTag("wizard_next"),
                    ) { Text(if (state.stepIndex < 4) "Next" else "Done") }
                }
            }
        }
    }
}
