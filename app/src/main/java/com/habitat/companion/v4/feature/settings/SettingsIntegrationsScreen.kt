package com.habitat.companion.v4.feature.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.habitat.companion.v4.core.design.components.HabitatSurfaceCard
import com.habitat.companion.v4.core.design.motion.HabitatLeadingIconBadge
import com.habitat.companion.v4.core.design.motion.HabitatMorphIcon
import com.habitat.companion.v4.core.design.motion.IconMotionKind

/**
 * Integrations & Permissions sub-screen: live OS permission badges (Camera, Notifications),
 * Curbox Option C plumbing (delegated to SettingsIntegrationsCurboxSection), and Tasks.org status.
 */
@Composable
internal fun SettingsIntegrationsScreen(
    state: SettingsUiState,
    viewModel: SettingsViewModel,
) {
    val context = LocalContext.current
    var cameraGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var notifGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    val tasksInstalled = remember {
        runCatching { context.packageManager.getPackageInfo("org.tasks", 0) }.isSuccess
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { cameraGranted = it }
    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        notifGranted = it
        if (it) viewModel.setTamperNotifications(true)
    }
    val curboxPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { viewModel.refreshCurbox() }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        HabitatSurfaceCard(useContainerHigh = true) {
            Text("OS Permissions", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            PermissionStatusRow(
                icon = Icons.Outlined.CameraAlt,
                motionKind = IconMotionKind.LENS_CLICK,
                title = "Camera (Live Proofs)",
                granted = cameraGranted,
                tag = "settings_perm_camera",
                onRequest = { cameraLauncher.launch(Manifest.permission.CAMERA) },
            )
            Spacer(Modifier.height(8.dp))
            PermissionStatusRow(
                icon = Icons.Outlined.Notifications,
                motionKind = IconMotionKind.WIGGLE_BELL,
                title = "Notifications (Tamper Watch)",
                granted = notifGranted,
                tag = "settings_perm_notifications",
                onRequest = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        notifGranted = true
                    }
                },
            )
        }

        SettingsIntegrationsCurboxSection(
            state = state,
            viewModel = viewModel,
            onLaunchCurboxPermission = { curboxPermLauncher.launch(it) },
        )

        SettingsCurboxCard(
            settings = state.settings,
            onEarlyRelockSnapFocus = viewModel::setEarlyRelockSnapFocus,
            onCompanionHost = viewModel::setCompanionHost,
            onAutoDndOnHardLock = viewModel::setAutoDndOnHardLock,
            onTamperNotifications = viewModel::setTamperNotifications,
        )

        HabitatSurfaceCard {
            Text("Tasks.org Bridge", style = MaterialTheme.typography.titleMedium)
            Text(
                text = if (tasksInstalled) {
                    "org.tasks detected on device. Configure sync inside Tasks & Voice Dump."
                } else {
                    "Tasks.org not installed. Habitat runs fully offline using habitat.db."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PermissionStatusRow(
    icon: ImageVector,
    motionKind: IconMotionKind,
    title: String,
    granted: Boolean,
    tag: String,
    onRequest: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
        ) {
            HabitatLeadingIconBadge(
                icon = icon,
                tint = MaterialTheme.colorScheme.primary,
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                active = granted,
                passiveKey = granted,
                motionKind = motionKind,
                badgeSize = 36.dp,
                iconSize = 18.dp,
            )
            Text(title, style = MaterialTheme.typography.bodyMedium)
        }
        if (granted) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    HabitatMorphIcon(
                        idleIcon = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        motionKind = IconMotionKind.SPRING_POP,
                        passiveKey = true,
                        iconSize = 14.dp,
                        modifier = Modifier.size(14.dp),
                    )
                    Text("Granted", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
        } else {
            OutlinedButton(onClick = onRequest, shape = CircleShape, modifier = Modifier.testTag(tag)) {
                Text("Grant")
            }
        }
    }
}
