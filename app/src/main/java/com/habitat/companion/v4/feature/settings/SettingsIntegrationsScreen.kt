package com.habitat.companion.v4.feature.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.net.toUri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.habitat.companion.v4.core.design.components.HabitatIndeterminateBar
import com.habitat.companion.v4.core.design.components.HabitatSurfaceCard
import com.habitat.companion.v4.core.design.expressive.HabitatLiquidButtonGroup
import com.habitat.companion.v4.core.design.motion.HabitatLeadingIconBadge
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.domain.integrations.IntegrationHealthTone
import com.habitat.companion.v4.core.domain.integrations.IntegrationState
import com.habitat.companion.v4.core.domain.integrations.IntegrationStateResolver
import com.habitat.companion.v4.core.domain.model.TasksConflictWinner
import com.habitat.companion.v4.core.domain.module.HabitatModuleManifest
import com.habitat.companion.v4.core.domain.module.ModuleAvailability

/**
 * Overhauled Integrations Hub (shattered 12-card wall -> 4 scannable cards + connected ButtonGroups):
 * - Single-row connected filter bar (All | Live | Needs Setup | Upcoming)
 * - Honest IntegrationStateResolver dots (never false-green when Tasks.org raw = 0 or bridge OFF)
 * - Hosts optional Tasks.org diagnostic slot & Calendar settings slot from HabitatSettingsSlots.
 */
@Composable
internal fun SettingsIntegrationsScreen(
    state: SettingsUiState,
    viewModel: SettingsViewModel,
    tasksDiagnosticSlot: (@Composable () -> Unit)? = null,
    calendarSettingsSlot: (@Composable () -> Unit)? = null,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var cameraGranted by remember { mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) }
    var micGranted by remember { mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) }
    var notifGranted by remember {
        mutableStateOf(Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)
    }
    var tasksPermGranted by remember { mutableStateOf(ContextCompat.checkSelfPermission(context, "org.tasks.permission.READ_TASKS") == PackageManager.PERMISSION_GRANTED) }
    var calReadGranted by remember { mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED) }
    var calWriteGranted by remember { mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALENDAR) == PackageManager.PERMISSION_GRANTED) }
    var activeFilter by remember { mutableStateOf("All") }
    var probingTasks by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                cameraGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                micGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                notifGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                tasksPermGranted = ContextCompat.checkSelfPermission(context, "org.tasks.permission.READ_TASKS") == PackageManager.PERMISSION_GRANTED
                calReadGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED
                calWriteGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALENDAR) == PackageManager.PERMISSION_GRANTED
                viewModel.modules.rebindCurboxOnResume()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { cameraGranted = it }
    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { micGranted = it }
    val calLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        calReadGranted = res[Manifest.permission.READ_CALENDAR] == true
        calWriteGranted = res[Manifest.permission.WRITE_CALENDAR] == true
    }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        notifGranted = it
        if (it) viewModel.setTamperNotifications(true)
    }
    val curboxPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { viewModel.refreshCurbox() }
    val filters = remember { listOf("All", "Live", "Needs Setup", "Upcoming") }

    val totalTasksRaw = state.tasksProviders.sumOf { it.taskCount }
    val tasksState = remember(state.settings.tasksOrgSyncEnabled, tasksPermGranted, state.tasksProviders) {
        IntegrationStateResolver.resolveTasksOrg(
            bridgeEnabled = state.settings.tasksOrgSyncEnabled,
            hasReadPermission = tasksPermGranted,
            providerInstalled = state.tasksProviders.any { it.reachable },
            rawCount = totalTasksRaw,
            importedCount = totalTasksRaw,
        )
    }
    val calState = remember(calReadGranted, calWriteGranted) { IntegrationStateResolver.resolveCalendar(calReadGranted, calWriteGranted, 0) }
    val geminiState = remember(state.hasApiKey) { IntegrationStateResolver.resolveGemini(state.hasApiKey, null) }
    val curboxState = remember(state.curbox, state.settings.curboxMode) {
        val c = state.curbox
        IntegrationStateResolver.resolveCurbox(c.connection.status, c.connection.isGranted, c.connection.isBound, c.integrityReport.hasTamper, c.activeUnlockEndsAtMs > 0L, c.unlockConditionRegistered, state.settings.curboxMode)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val liveCount = HabitatModuleManifest.entries.count { it.availability == ModuleAvailability.LIVE }
        val upcomingCount = HabitatModuleManifest.entries.count { it.availability != ModuleAvailability.LIVE }
        HabitatSurfaceCard(useContainerHigh = true) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Integrations", style = MaterialTheme.typography.titleMedium)
                Text("$liveCount Live · $upcomingCount Planned", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(6.dp))
            Box(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                HabitatLiquidButtonGroup(
                    options = filters,
                    selectedIndex = filters.indexOf(activeFilter).coerceAtLeast(0),
                    onSelect = { activeFilter = filters[it] },
                    modifier = Modifier.testTag("integrations_filter_group"),
                )
            }
        }

        if (activeFilter == "All" || activeFilter == "Live" || activeFilter == "Needs Setup") {
            HabitatSurfaceCard {
                Text("OS Permissions", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                PermissionStatusRow(Icons.Outlined.CameraAlt, IconMotionKind.LENS_CLICK, "Camera (Live Proofs)", cameraGranted, "settings_perm_camera") { cameraLauncher.launch(Manifest.permission.CAMERA) }
                Spacer(Modifier.height(8.dp))
                PermissionStatusRow(Icons.Outlined.Mic, IconMotionKind.SPRING_POP, "Microphone (Voice Yap)", micGranted, "settings_perm_mic") { micLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                Spacer(Modifier.height(8.dp))
                PermissionStatusRow(Icons.Outlined.CheckCircle, IconMotionKind.SPRING_POP, "Calendar (${if (calWriteGranted) "R/W" else if (calReadGranted) "Read" else "Off"})", calReadGranted && calWriteGranted, "settings_perm_calendar") {
                    calLauncher.launch(arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR))
                }
                Spacer(Modifier.height(8.dp))
                PermissionStatusRow(Icons.Outlined.Notifications, IconMotionKind.WIGGLE_BELL, "Notifications (Tamper Watch)", notifGranted, "settings_perm_notifications") {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) else notifGranted = true
                }
            }
        }

        if (activeFilter == "All" || activeFilter == "Live") {
            SettingsIntegrationsCurboxSection(state, viewModel) { curboxPermLauncher.launch(it) }

            HabitatSurfaceCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Tasks.org Bridge", style = MaterialTheme.typography.titleMedium)
                    ReadinessDotPill(tasksState.label, tasksState.tone, onClick = { viewModel.modules.probeAllTasksProviders() })
                }
                Text("Google Tasks syncs via Tasks.org account linking — zero separate OAuth SDKs.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (probingTasks) HabitatIndeterminateBar()
                OutlinedButton(
                    onClick = { probingTasks = true; viewModel.modules.probeAllTasksProviders(); probingTasks = false },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth().testTag("tasks_probe_providers_btn"),
                ) { Text("Probe Tasks.org Providers", maxLines = 1, softWrap = false) }
                state.tasksProviders.forEach { provider ->
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(provider.label, style = MaterialTheme.typography.bodyMedium)
                            Text("${provider.authority} · ${if (provider.reachable) "${provider.taskCount} tasks" else "not detected"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Checkbox(checked = provider.authority in state.settings.tasksSelectedProviders, onCheckedChange = { viewModel.modules.toggleTasksProvider(provider.authority) })
                    }
                }
                Text("Conflict Winner", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                val winners = remember { TasksConflictWinner.entries }
                HabitatLiquidButtonGroup(
                    options = winners.map { it.label },
                    selectedIndex = winners.indexOf(state.settings.tasksConflictWinner).coerceAtLeast(0),
                    onSelect = { viewModel.modules.setTasksConflictWinner(winners[it]) },
                    modifier = Modifier.testTag("tasks_conflict_group"),
                )
                tasksDiagnosticSlot?.invoke()
            }

            calendarSettingsSlot?.invoke()
        }

        val filteredManifest = HabitatModuleManifest.entries.filter { mod ->
            when (activeFilter) {
                "Live" -> mod.availability == ModuleAvailability.LIVE
                "Upcoming" -> mod.availability != ModuleAvailability.LIVE
                "Needs Setup" -> mod.availability == ModuleAvailability.LIVE && when (mod.id) {
                    "curbox" -> curboxState !is IntegrationState.Connected && curboxState !is IntegrationState.PendingExternalDelay
                    "gemini_byok" -> geminiState.tone != IntegrationHealthTone.EMERALD
                    "tasks_org" -> tasksState.tone != IntegrationHealthTone.EMERALD
                    "calendar" -> calState.tone != IntegrationHealthTone.EMERALD
                    else -> false
                }
                else -> true
            }
        }
        HabitatSurfaceCard {
            Text("Module Manifest (${filteredManifest.size}/${HabitatModuleManifest.count()})", style = MaterialTheme.typography.titleMedium)
            filteredManifest.forEachIndexed { idx, mod ->
                if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                val tone = when (mod.id) {
                    "curbox" -> curboxState.tone
                    "gemini_byok" -> geminiState.tone
                    "tasks_org" -> tasksState.tone
                    "calendar" -> calState.tone
                    else -> IntegrationHealthTone.NEUTRAL
                }
                val dotColor = when (tone) {
                    IntegrationHealthTone.EMERALD -> MaterialTheme.colorScheme.primary
                    IntegrationHealthTone.AMBER -> MaterialTheme.colorScheme.tertiary
                    IntegrationHealthTone.CORAL -> MaterialTheme.colorScheme.error
                    IntegrationHealthTone.NEUTRAL -> MaterialTheme.colorScheme.outlineVariant
                }
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(dotColor))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${mod.title} · ${if (mod.availability == ModuleAvailability.LIVE) "Live" else mod.targetSliceLabel}", style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(mod.honestyNote ?: mod.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    mod.officialUrl?.let { url ->
                        OutlinedButton(onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri())) } }, shape = CircleShape) {
                            Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = "Open docs", modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionStatusRow(icon: ImageVector, motionKind: IconMotionKind, title: String, granted: Boolean, tag: String, onRequest: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
            HabitatLeadingIconBadge(icon, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f), active = granted, passiveKey = granted, motionKind = motionKind, badgeSize = 36.dp, iconSize = 18.dp)
            Text(title, style = MaterialTheme.typography.bodyMedium)
        }
        if (granted) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(14.dp))
                    Text("Granted", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer, maxLines = 1, softWrap = false)
                }
            }
        } else {
            OutlinedButton(onClick = onRequest, shape = CircleShape, modifier = Modifier.testTag(tag)) {
                Text("Grant", maxLines = 1, softWrap = false)
            }
        }
    }
}
