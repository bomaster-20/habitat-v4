package com.habitat.companion.v4.feature.settings

import android.Manifest
import android.content.pm.PackageManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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

/** Exact 5-row V2 Settings Hub with live search, CB/GM/TK/CAM contractions, and Setup & Help footer. */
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
    val cs = MaterialTheme.colorScheme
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
        val cfg = state.settings.themeConfig
        mapOf(
            SettingsRoute.STUDIO to "${cfg.baseMode.label} · ${cfg.fontPairing.label} · ${cfg.heroCardPreset.label}",
            SettingsRoute.INTEGRATIONS to "${if (curboxReady) "CB ok" else "CB!"} · ${if (geminiReady) "GM ok" else "GM!"} · ${state.settings.economyMode.label}",
            SettingsRoute.FEATURES to "${state.settings.enabledModules.size} live · Ledger ${if (cfg.showLedgerTab) "ON" else "Hidden"}",
            SettingsRoute.BACKUPS to "Non-secret JSON schema v2",
            SettingsRoute.HELP to "5-step guided check & notes",
        )
    }
    val searchHits = remember(searchQuery) {
        if (searchQuery.isBlank()) emptyList() else SettingsSearchIndex.filter(searchQuery)
    }
    val mainRoutes = remember { SettingsRoute.entries.filterNot { it.isFooter } }
    val footerRoute = remember { SettingsRoute.entries.first { it.isFooter } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = tokens.screenHorizontalPadding, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineMedium, color = cs.onBackground)

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("Search theme, haptics, Curbox, Gemini...") },
            singleLine = true,
            shape = CircleShape,
            leadingIcon = { HabitatMorphIcon(idleIcon = Icons.Outlined.Search, contentDescription = null, iconSize = 20.dp) },
            trailingIcon = if (searchQuery.isNotEmpty()) {
                { HabitatIconButton(onClick = { onSearchChange("") }, idleIcon = Icons.Outlined.Close, contentDescription = "Clear search", motionKind = IconMotionKind.SPRING_POP) }
            } else null,
            modifier = Modifier.fillMaxWidth().testTag("settings_search_input"),
        )

        val calReady = remember(context) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            ReadinessBadge(if (curboxReady) "CB" else "CB!", "Curbox", curboxReady, Modifier.weight(1f))
            ReadinessBadge(if (geminiReady) "GM" else "GM!", "Gemini", geminiReady, Modifier.weight(1f))
            ReadinessBadge(if (tasksReady) "TK" else "TK!", "Tasks", tasksReady, Modifier.weight(1f))
            ReadinessBadge(if (calReady) "CL" else "CL!", "Cal", calReady, Modifier.weight(1f))
            ReadinessBadge(if (cameraReady) "CM" else "CM!", "Cam", cameraReady, Modifier.weight(1f))
        }

        Surface(
            shape = RoundedCornerShape(tokens.cardCornerRadius),
            color = cs.surfaceContainerLow.copy(alpha = tokens.cardOpacity),
            border = BorderStroke(tokens.hairlineWidth, cs.outlineVariant.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                if (searchQuery.isNotBlank()) {
                    if (searchHits.isEmpty()) {
                        Text(
                            "No matching settings for \"$searchQuery\".",
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp),
                        )
                    } else {
                        searchHits.forEachIndexed { idx, hit ->
                            if (idx > 0) HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))
                            SettingsIndexRow(hit.label, hit.route.title, hit.route.icon, selectedRouteForTablet == hit.route, "settings_search_hit_${hit.route.name.lowercase()}") { onOpenRoute(hit.route) }
                        }
                    }
                } else {
                    mainRoutes.forEachIndexed { idx, route ->
                        if (idx > 0) HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))
                        SettingsIndexRow(route.title, summaries[route].orEmpty(), route.icon, selectedRouteForTablet == route, "settings_row_${route.name.lowercase()}") { onOpenRoute(route) }
                    }
                }
            }
        }

        // Dedicated Setup & Help footer row (row #5)
        Surface(
            shape = RoundedCornerShape(tokens.cardCornerRadius),
            color = cs.surfaceContainerLow.copy(alpha = tokens.cardOpacity),
            border = BorderStroke(tokens.hairlineWidth, cs.outlineVariant.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            SettingsIndexRow(
                title = footerRoute.title,
                subtitle = summaries[footerRoute].orEmpty(),
                icon = footerRoute.icon,
                highlighted = selectedRouteForTablet == footerRoute,
                testTag = "settings_row_${footerRoute.name.lowercase()}",
                onClick = { onOpenRoute(footerRoute) },
            )
        }
        Spacer(Modifier.height(104.dp))
    }
}

@Composable
private fun ReadinessBadge(token: String, label: String, ready: Boolean, modifier: Modifier = Modifier) {
    val tokens = LocalHabitatDesignTokens.current
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = if (ready) cs.primaryContainer.copy(alpha = 0.6f) else cs.errorContainer.copy(alpha = 0.6f),
        border = BorderStroke(tokens.hairlineWidth, if (ready) cs.primary.copy(alpha = 0.4f) else cs.error.copy(alpha = 0.4f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(token, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (ready) cs.onPrimaryContainer else cs.onErrorContainer, maxLines = 1)
            Text(label, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (highlighted) cs.primaryContainer.copy(alpha = 0.45f) else cs.surface.copy(alpha = 0f))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HabitatLeadingIconBadge(
            icon = icon,
            tint = if (highlighted) cs.primary else cs.onSecondaryContainer,
            containerColor = if (highlighted) cs.surfaceContainerLowest else cs.secondaryContainer,
            active = highlighted,
            motionKind = IconMotionKind.SPRING_POP,
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = cs.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        HabitatMorphIcon(
            idleIcon = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            active = highlighted,
            motionKind = IconMotionKind.ARROW_NUDGE,
            tint = cs.onSurfaceVariant,
        )
    }
}
