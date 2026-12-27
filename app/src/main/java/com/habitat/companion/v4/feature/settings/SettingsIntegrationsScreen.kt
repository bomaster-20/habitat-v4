package com.habitat.companion.v4.feature.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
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
import com.habitat.companion.v4.core.design.motion.HabitatLeadingIconBadge
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.domain.curbox.CurboxConnectionStatus
import com.habitat.companion.v4.core.domain.model.TasksConflictWinner
import com.habitat.companion.v4.core.domain.module.HabitatModuleManifest
import com.habitat.companion.v4.core.domain.module.ModuleAvailability
import com.habitat.companion.v4.core.domain.module.ModuleTrafficLight

/**
 * Manifest-driven Modules & Integrations screen:
 * - OS permissions with ON_RESUME refresh (Camera, Notifications, Mic for Voice Yap)
 * - Live traffic-light status across HabitatModuleManifest entries + official HTTPS links
 * - Curbox Option C controls + Tasks.org dual-provider discovery & conflict winner chips
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SettingsIntegrationsScreen(
    state: SettingsUiState,
    viewModel: SettingsViewModel,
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

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        val liveCount = HabitatModuleManifest.entries.count { it.availability == ModuleAvailability.LIVE }
        val upcomingCount = HabitatModuleManifest.entries.count { it.availability != ModuleAvailability.LIVE }
        HabitatSurfaceCard(useContainerHigh = true) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Integrations Deck", style = MaterialTheme.typography.titleMedium)
                Text("$liveCount Live · $upcomingCount Upcoming", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                filters.forEach { label ->
                    FilterChip(
                        selected = activeFilter == label,
                        onClick = { activeFilter = label },
                        label = { Text(label, maxLines = 1, softWrap = false) },
                    )
                }
            }
        }

        if (activeFilter == "All" || activeFilter == "Live" || activeFilter == "Needs Setup") {
            HabitatSurfaceCard {
                Text("OS Permissions (ON_RESUME refresh)", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                PermissionStatusRow(Icons.Outlined.CameraAlt, IconMotionKind.LENS_CLICK, "Camera (Live Proofs)", cameraGranted, "settings_perm_camera") {
                    cameraLauncher.launch(Manifest.permission.CAMERA)
                }
                Spacer(Modifier.height(8.dp))
                PermissionStatusRow(Icons.Outlined.Mic, IconMotionKind.SPRING_POP, "Microphone (Voice Yap)", micGranted, "settings_perm_mic") {
                    micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
                Spacer(Modifier.height(8.dp))
                PermissionStatusRow(Icons.Outlined.CheckCircle, IconMotionKind.SPRING_POP, "Calendar (${if (calWriteGranted) "Read/Write" else if (calReadGranted) "Read-Only" else "Off"})", calReadGranted && calWriteGranted, "settings_perm_calendar") {
                    calLauncher.launch(arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR))
                }
                Spacer(Modifier.height(8.dp))
                PermissionStatusRow(Icons.Outlined.Notifications, IconMotionKind.WIGGLE_BELL, "Notifications (Tamper Watch)", notifGranted, "settings_perm_notifications") {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) else notifGranted = true
                }
            }
        }

        if (activeFilter == "All" || activeFilter == "Live") {
            HabitatSurfaceCard {
                Text("Tasks.org Dual-Provider Bridge", style = MaterialTheme.typography.titleMedium)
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
                Text("Conflict Resolution Winner", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TasksConflictWinner.entries.forEach { winner ->
                        FilterChip(selected = state.settings.tasksConflictWinner == winner, onClick = { viewModel.modules.setTasksConflictWinner(winner) }, label = { Text(winner.label, maxLines = 1, softWrap = false) })
                    }
                }
            }

            SettingsIntegrationsCurboxSection(state, viewModel) { curboxPermLauncher.launch(it) }
            SettingsCurboxCard(state.settings, viewModel::setEarlyRelockSnapFocus, viewModel::setCompanionHost, viewModel::setAutoDndOnHardLock, viewModel::setTamperNotifications)
        }

        val filteredManifest = HabitatModuleManifest.entries.filter { mod ->
            when (activeFilter) {
                "Live" -> mod.availability == ModuleAvailability.LIVE
                "Upcoming" -> mod.availability != ModuleAvailability.LIVE
                "Needs Setup" -> mod.availability == ModuleAvailability.LIVE && when (mod.id) {
                    "curbox" -> state.curbox.connection.status != CurboxConnectionStatus.CONNECTED
                    "gemini_byok" -> !state.hasApiKey
                    "tasks_org" -> !tasksPermGranted
                    "calendar" -> !calReadGranted
                    else -> false
                }
                else -> true
            }
        }
        HabitatSurfaceCard {
            Text("Integration Manifest (${filteredManifest.size}/${HabitatModuleManifest.count()})", style = MaterialTheme.typography.titleMedium)
            filteredManifest.forEachIndexed { idx, mod ->
                if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                val light = when (mod.id) {
                    "curbox" -> if (state.curbox.connection.status == CurboxConnectionStatus.CONNECTED) ModuleTrafficLight.GREEN else ModuleTrafficLight.YELLOW
                    "gemini_byok" -> if (state.hasApiKey) ModuleTrafficLight.GREEN else ModuleTrafficLight.YELLOW
                    "tasks_org" -> if (tasksPermGranted) ModuleTrafficLight.GREEN else ModuleTrafficLight.YELLOW
                    "calendar" -> if (calReadGranted && calWriteGranted) ModuleTrafficLight.GREEN else if (calReadGranted) ModuleTrafficLight.YELLOW else ModuleTrafficLight.YELLOW
                    else -> ModuleTrafficLight.NEUTRAL
                }
                val dotColor = when (light) {
                    ModuleTrafficLight.GREEN -> MaterialTheme.colorScheme.primary
                    ModuleTrafficLight.YELLOW -> MaterialTheme.colorScheme.tertiary
                    ModuleTrafficLight.RED -> MaterialTheme.colorScheme.error
                    ModuleTrafficLight.NEUTRAL -> MaterialTheme.colorScheme.outlineVariant
                }
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(dotColor))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${mod.title} · ${if (mod.availability == ModuleAvailability.LIVE) light.label else mod.targetSliceLabel}", style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(mod.honestyNote ?: mod.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    mod.officialUrl?.let { url ->
                        OutlinedButton(onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } }, shape = CircleShape) {
                            Icon(Icons.Outlined.OpenInNew, contentDescription = "Open docs", modifier = Modifier.size(14.dp))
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
