package com.habitat.companion.v4.feature.settings

import android.Manifest
import android.content.pm.PackageManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.habitat.companion.v4.core.design.motion.HabitatIconButton
import com.habitat.companion.v4.core.design.motion.HabitatLeadingIconBadge
import com.habitat.companion.v4.core.design.motion.HabitatMorphIcon
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.domain.curbox.CurboxConnectionStatus

/**
 * Clean 6-row V2 Settings Hub with live Search Bar, colored readiness dots
 * (Curbox, Tasks.org, Gemini, Camera), and single hairline container.
 */
@Composable
internal fun SettingsHomeScreen(
    state: SettingsUiState,
    searchQuery: String,
    selectedRouteForTablet: SettingsRoute?,
    onSearchChange: (String) -> Unit,
    onOpenRoute: (SettingsRoute) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalHabitatDesignTokens.current
    val context = LocalContext.current
    val curboxReady = state.curbox.connection.status == CurboxConnectionStatus.CONNECTED
    val cameraReady = remember(context) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    }
    val tasksReady = remember(context) {
        ContextCompat.checkSelfPermission(context, "org.tasks.permission.READ_TASKS") == PackageManager.PERMISSION_GRANTED
    }
    val geminiReady = state.hasApiKey

    val summaries = remember(state.settings, state.hasApiKey, curboxReady) {
        mapOf(
            SettingsRoute.APPEARANCE to "${state.settings.themeConfig.baseMode.label} • ${state.settings.themeConfig.customSeedHex} • ${state.settings.themeConfig.harmonyStyle.label}",
            SettingsRoute.MOTION to "${state.settings.themeConfig.pageTransitionStyle.label} • ${state.settings.themeConfig.navBarStyle.label}",
            SettingsRoute.LOCKDOWN to if (curboxReady) "Curbox v${state.curbox.connection.apiVersion} linked" else "Curbox Option C • Permissions",
            SettingsRoute.STUDY_AI to "${if (geminiReady) "Key saved" else "No key"} • ${state.settings.economyMode.label}",
            SettingsRoute.BACKUPS to "Non-secret JSON schema v1",
            SettingsRoute.WIZARD to "${state.settings.enabledModules.size} modules • 5-step walkthrough",
        )
    }
    val searchHits = remember(searchQuery) {
        if (searchQuery.isBlank()) emptyList() else SettingsSearchIndex.filter(searchQuery)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = tokens.screenHorizontalPadding, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineMedium)

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("Search theme, Curbox, Gemini, caps...") },
            singleLine = true,
            shape = CircleShape,
            leadingIcon = {
                HabitatMorphIcon(idleIcon = Icons.Outlined.Search, contentDescription = null, iconSize = 20.dp)
            },
            trailingIcon = if (searchQuery.isNotEmpty()) {
                {
                    HabitatIconButton(
                        onClick = { onSearchChange("") },
                        idleIcon = Icons.Outlined.Close,
                        contentDescription = "Clear search",
                        motionKind = IconMotionKind.SPRING_POP,
                    )
                }
            } else null,
            modifier = Modifier.fillMaxWidth().testTag("settings_search_input"),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StatusDotChip("Curbox", curboxReady, Modifier.weight(1f))
            StatusDotChip("Tasks.org", tasksReady, Modifier.weight(1f))
            StatusDotChip("Gemini", geminiReady, Modifier.weight(1f))
            StatusDotChip("Camera", cameraReady, Modifier.weight(1f))
        }

        Surface(
            shape = RoundedCornerShape(tokens.cardCornerRadius),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(tokens.hairlineWidth, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                if (searchQuery.isNotBlank()) {
                    if (searchHits.isEmpty()) {
                        Text(
                            text = "No matching settings for \"$searchQuery\".",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp),
                        )
                    } else {
                        searchHits.forEachIndexed { idx, hit ->
                            if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            SettingsIndexRow(
                                title = hit.label,
                                subtitle = hit.route.title,
                                icon = hit.route.icon,
                                highlighted = selectedRouteForTablet == hit.route,
                                testTag = "settings_search_hit_${hit.route.name.lowercase()}",
                                onClick = { onOpenRoute(hit.route) },
                            )
                        }
                    }
                } else {
                    SettingsRoute.entries.forEachIndexed { idx, route ->
                        if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        SettingsIndexRow(
                            title = route.title,
                            subtitle = summaries[route].orEmpty(),
                            icon = route.icon,
                            highlighted = selectedRouteForTablet == route,
                            testTag = "settings_row_${route.name.lowercase()}",
                            onClick = { onOpenRoute(route) },
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(104.dp))
    }
}

@Composable
private fun StatusDotChip(label: String, ready: Boolean, modifier: Modifier = Modifier) {
    val tokens = LocalHabitatDesignTokens.current
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(tokens.hairlineWidth, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (ready) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error.copy(alpha = 0.7f)),
            )
            Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun SettingsIndexRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    highlighted: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (highlighted) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceContainerLow)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HabitatLeadingIconBadge(
            icon = icon,
            tint = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSecondaryContainer,
            containerColor = if (highlighted) MaterialTheme.colorScheme.surfaceContainerLowest else MaterialTheme.colorScheme.secondaryContainer,
            active = highlighted,
            motionKind = IconMotionKind.SPRING_POP,
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        HabitatMorphIcon(
            idleIcon = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            active = highlighted,
            motionKind = IconMotionKind.ARROW_NUDGE,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
