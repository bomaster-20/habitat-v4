package com.habitat.companion.v4.feature.settings

import android.Manifest
import android.content.pm.PackageManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.ui.graphics.Brush
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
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
 * Calm V2-caliber Settings Home (Slice 4.5):
 * - ZERO "Settings" title header! Starts IMMEDIATELY with the overhauled 52dp rounded-pill Search Bar!
 * - Subtle tinted readiness dots (Curbox, Gemini, Tasks.org, Calendar — zero SZ!)
 * - 5 grouped rows (Customization Studio, Integrations, Features, Data & Proof Log, Setup & Help)
 * - Footer: Replay Guided Tour · Reset Dismissed Tips.
 */
@Composable
internal fun SettingsHomeScreen(
    state: SettingsUiState,
    searchQuery: String,
    selectedRouteForTablet: SettingsRoute?,
    onSearchChange: (String) -> Unit,
    onOpenRoute: (SettingsRoute) -> Unit,
    onOpenSetupWizard: () -> Unit = { onOpenRoute(SettingsRoute.HELP) },
    modifier: Modifier = Modifier,
) {
    val tokens = LocalHabitatDesignTokens.current
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val curboxReady = state.curbox.connection.status == CurboxConnectionStatus.CONNECTED
    val tasksReady = remember(context) {
        ContextCompat.checkSelfPermission(context, "org.tasks.permission.READ_TASKS") == PackageManager.PERMISSION_GRANTED
    }
    val calReady = remember(context) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED
    }
    val geminiReady = state.hasApiKey
    var filterMode by remember { mutableStateOf("All") }
    var filterRowOpen by remember { mutableStateOf(false) }

    val summaries = remember(state.settings, state.hasApiKey, curboxReady) {
        val cfg = state.settings.themeConfig
        mapOf(
            SettingsRoute.STUDIO to "${cfg.baseMode.label} · ${cfg.fontPairing.label}",
            SettingsRoute.INTEGRATIONS to "${if (curboxReady) "CB" else "CB!"} · ${if (geminiReady) "GM" else "GM!"} · ${state.settings.economyMode.label}",
            SettingsRoute.FEATURES to "${state.settings.enabledModules.size} live · Ledger ${if (cfg.showLedgerTab) "ON" else "Hidden"}",
            SettingsRoute.BACKUPS to "Proof history, filters & JSON backup",
            SettingsRoute.HELP to "Guided check & notes",
        )
    }
    val searchHits = remember(searchQuery, filterMode) {
        val base = SettingsSearchIndex.filter(searchQuery)
        when (filterMode) {
            "Studio" -> base.filter { it.route == SettingsRoute.STUDIO }
            "Integrations" -> base.filter { it.route == SettingsRoute.INTEGRATIONS }
            "Features" -> base.filter { it.route == SettingsRoute.FEATURES }
            "Proof Log" -> base.filter { it.route == SettingsRoute.BACKUPS }
            else -> base
        }
    }
    val mainRoutes = remember { SettingsRoute.entries.filterNot { it.isFooter } }
    val footerRoute = remember { SettingsRoute.entries.first { it.isFooter } }

    val scrimBrush = remember(cs.background) {
        Brush.verticalGradient(listOf(cs.background.copy(alpha = 0.92f), cs.background.copy(alpha = 0f)))
    }
    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 50.dp, start = tokens.screenHorizontalPadding, end = tokens.screenHorizontalPadding, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
        // Overhauled 52dp elevated rounded-pill Search Bar (NO "Settings" title header!)
        Surface(
            shape = CircleShape,
            color = cs.surfaceContainerHigh,
            border = BorderStroke(tokens.hairlineWidth, cs.outlineVariant.copy(alpha = 0.72f)),
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("settings_search_pill"),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HabitatMorphIcon(idleIcon = Icons.Outlined.Search, contentDescription = null, tint = cs.primary, iconSize = 20.dp)
                BasicTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = cs.onSurface),
                    cursorBrush = SolidColor(cs.primary),
                    decorationBox = { inner ->
                        if (searchQuery.isEmpty()) Text("Search tasks, events, rules, settings...", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        inner()
                    },
                    modifier = Modifier.weight(1f).testTag("settings_search_input"),
                )
                if (searchQuery.isNotEmpty()) {
                    HabitatIconButton(onClick = { onSearchChange("") }, idleIcon = Icons.Outlined.Close, contentDescription = "Clear search", motionKind = IconMotionKind.SPRING_POP)
                }
                HabitatIconButton(
                    onClick = { filterRowOpen = !filterRowOpen },
                    idleIcon = Icons.Outlined.Tune,
                    contentDescription = "Filter settings",
                    tint = if (filterRowOpen || filterMode != "All") cs.primary else cs.onSurfaceVariant,
                    motionKind = IconMotionKind.SPRING_POP,
                    modifier = Modifier.testTag("settings_search_filter_btn"),
                )
            }
        }

        if (filterRowOpen || filterMode != "All") {
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("All", "Studio", "Integrations", "Features", "Proof Log").forEach { f ->
                    FilterChip(selected = filterMode == f, onClick = { filterMode = f }, label = { Text(f, maxLines = 1, softWrap = false) })
                }
            }
        }

        // Subtle tinted readiness pills (Curbox, Gemini, Tasks.org, Calendar — zero SZ!)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ReadinessDotPill("Curbox", curboxReady, Modifier.weight(1f)) { onOpenRoute(SettingsRoute.INTEGRATIONS) }
            ReadinessDotPill("Gemini", geminiReady, Modifier.weight(1f)) { onOpenRoute(SettingsRoute.INTEGRATIONS) }
            ReadinessDotPill("Tasks.org", tasksReady, Modifier.weight(1f)) { onOpenRoute(SettingsRoute.INTEGRATIONS) }
            ReadinessDotPill("Calendar", calReady, Modifier.weight(1f)) { onOpenRoute(SettingsRoute.INTEGRATIONS) }
        }

        Surface(
            shape = RoundedCornerShape(tokens.cardCornerRadius),
            color = cs.surfaceContainerLow.copy(alpha = tokens.cardOpacity),
            border = BorderStroke(tokens.hairlineWidth, cs.outlineVariant.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                if (searchQuery.isNotBlank() || filterMode != "All") {
                    if (searchHits.isEmpty()) {
                        Text("No matching settings for \"$searchQuery\".", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, modifier = Modifier.padding(16.dp))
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

        Surface(
            shape = RoundedCornerShape(tokens.cardCornerRadius),
            color = cs.surfaceContainerLow.copy(alpha = tokens.cardOpacity),
            border = BorderStroke(tokens.hairlineWidth, cs.outlineVariant.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            SettingsIndexRow(footerRoute.title, summaries[footerRoute].orEmpty(), footerRoute.icon, selectedRouteForTablet == footerRoute, "settings_row_${footerRoute.name.lowercase()}") { onOpenRoute(footerRoute) }
        }

        Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.Center) {
            Text(
                text = "Replay Guided Tour · Help",
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant,
                modifier = Modifier.clip(CircleShape).clickable(onClick = onOpenSetupWizard).padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .height(22.dp)
                .background(scrimBrush)
                .align(Alignment.TopCenter),
        )
    }
}

@Composable
private fun ReadinessDotPill(label: String, ready: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val tokens = LocalHabitatDesignTokens.current
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.clip(CircleShape).clickable(onClick = onClick),
        shape = CircleShape,
        color = if (ready) cs.primaryContainer.copy(alpha = 0.55f) else cs.errorContainer.copy(alpha = 0.48f),
        border = BorderStroke(tokens.hairlineWidth, if (ready) cs.primary.copy(alpha = 0.35f) else cs.error.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(if (ready) cs.primary else cs.error))
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium), color = cs.onSurface, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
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
        HabitatLeadingIconBadge(icon, if (highlighted) cs.primary else cs.onSecondaryContainer, if (highlighted) cs.surfaceContainerLowest else cs.secondaryContainer, active = highlighted, motionKind = IconMotionKind.SPRING_POP)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = cs.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        HabitatMorphIcon(idleIcon = Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, active = highlighted, motionKind = IconMotionKind.ARROW_NUDGE, tint = cs.onSurfaceVariant)
    }
}
