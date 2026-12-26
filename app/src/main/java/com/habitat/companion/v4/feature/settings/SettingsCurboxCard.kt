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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.habitat.companion.v4.core.design.components.HabitatSurfaceCard
import com.habitat.companion.v4.core.domain.model.AppSettings

@Composable
internal fun SettingsCurboxCard(
    settings: AppSettings,
    onEarlyRelockSnapFocus: (Boolean) -> Unit,
    onCompanionHost: (Boolean) -> Unit,
    onAutoDndOnHardLock: (Boolean) -> Unit,
    onTamperNotifications: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        onTamperNotifications(granted)
    }

    HabitatSurfaceCard(modifier = modifier) {
        Text("Curbox Option C", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Unlock condition ID: ${settings.curboxUnlockConditionId}" +
                (settings.selectedCurboxPackage?.let { " • Pinned: $it" } ?: ""),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        CurboxToggleRow(
            title = "Early re-lock snap-back focus",
            subtitle = if (settings.earlyRelockFocusGroupId != null) {
                "Starts focus group ${settings.earlyRelockFocusGroupId} on early re-lock."
            } else {
                "Starts the first exitable focus group (15m) on early re-lock."
            },
            checked = settings.earlyRelockSnapFocusEnabled,
            onCheckedChange = onEarlyRelockSnapFocus,
            testTag = "setting_curbox_snap_focus",
        )
        CurboxToggleRow(
            title = "Companion hosting (v6+)",
            subtitle = "Allows Curbox to bind HabitatCompanionService while blocking runs.",
            checked = settings.companionHostEnabled,
            onCheckedChange = onCompanionHost,
            testTag = "setting_curbox_companion",
        )
        CurboxToggleRow(
            title = "Opt-in DND on hard lock",
            subtitle = "Requests SET_DND when starting a focus lock (requires Curbox policy access).",
            checked = settings.autoDndOnHardLock,
            onCheckedChange = onAutoDndOnHardLock,
            testTag = "setting_curbox_auto_dnd",
        )
        CurboxToggleRow(
            title = "Tamper watch notifications",
            subtitle = "Posts a local alert if a baseline hash or count changes.",
            checked = settings.tamperNotificationsEnabled,
            onCheckedChange = { enable ->
                if (!enable || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                    onTamperNotifications(enable)
                } else {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS,
                    ) == PackageManager.PERMISSION_GRANTED
                    if (granted) onTamperNotifications(true)
                    else notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
            testTag = "setting_curbox_tamper_notif",
        )
    }
}

@Composable
private fun CurboxToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
        )
    }
}
