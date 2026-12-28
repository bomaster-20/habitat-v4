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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.habitat.companion.v4.core.design.expressive.HabitatLiquidButtonGroup
import com.habitat.companion.v4.core.design.motion.HabitatIconButton
import com.habitat.companion.v4.core.design.motion.HabitatMorphIcon
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.domain.curbox.CurboxConnectionStatus
import com.habitat.companion.v4.core.domain.integrations.IntegrationState
import com.habitat.companion.v4.core.domain.integrations.IntegrationStateResolver

/** Calm Settings Home starting with the 52dp Search Bar + honest emerald/amber/coral readiness pills. */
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

    val curboxState = remember(state.curbox.connection.status) {
        when (state.curbox.connection.status) {
            CurboxConnectionStatus.CONNECTED -> IntegrationState.Connected("Bound")
            CurboxConnectionStatus.PERMISSION_NEEDED -> IntegrationState.NeedsPermission()
            CurboxConnectionStatus.NOT_INSTALLED -> IntegrationState.NotInstalled
            else -> IntegrationState.BoundIdle()
        }
    }
    val tasksPerm = remember(context) {
        ContextCompat.checkSelfPermission(context, "org.tasks.permission.READ_TASKS") == PackageManager.PERMISSION_GRANTED
    }
    val tasksState = remember(tasksPerm, state.tasksProviders, state.settings.tasksOrgSyncEnabled) {
        val total = state.tasksProviders.sumOf { it.taskCount }
        val installed = state.tasksProviders.any { it.reachable }
        IntegrationStateResolver.resolveTasksOrg(state.settings.tasksOrgSyncEnabled, tasksPerm, installed, total, total)
    }
    val calRead = remember(context) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED
    }
    val calWrite = remember(context) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALENDAR) == PackageManager.PERMISSION_GRANTED
    }
    val calState = remember(calRead, calWrite) { IntegrationStateResolver.resolveCalendar(calRead, calWrite, 0) }
    val geminiState = remember(state.hasApiKey) { IntegrationStateResolver.resolveGemini(state.hasApiKey, null) }

    var filterMode by remember { mutableStateOf("All") }
    var filterRowOpen by remember { mutableStateOf(false) }

    val summaries = remember(state.settings, curboxState, geminiState) {
        val cfg = state.settings.themeConfig
        mapOf(
            SettingsRoute.STUDIO to "${cfg.baseMode.label} · ${cfg.fontPairing.label}",
            SettingsRoute.INTEGRATIONS to "${if (curboxState is IntegrationState.Connected) "CB" else "CB!"} · ${if (geminiState is IntegrationState.Connected) "GM" else "GM!"} · ${state.settings.economyMode.label}",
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
    val filterOptions = remember { listOf("All", "Studio", "Integrations", "Features", "Proof Log") }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 50.dp, start = tokens.screenHorizontalPadding, end = tokens.screenHorizontalPadding, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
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
                            if (searchQuery.isEmpty()) Text("Search bar, gear, blur, tasks, rules...", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                Box(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                    HabitatLiquidButtonGroup(
                        options = filterOptions,
                        selectedIndex = filterOptions.indexOf(filterMode).coerceAtLeast(0),
                        onSelect = { filterMode = filterOptions[it] },
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ReadinessDotPill("Curbox", curboxState.tone, Modifier.weight(1f)) { onOpenRoute(SettingsRoute.INTEGRATIONS) }
                ReadinessDotPill("Gemini", geminiState.tone, Modifier.weight(1f)) { onOpenRoute(SettingsRoute.INTEGRATIONS) }
                ReadinessDotPill("Tasks.org", tasksState.tone, Modifier.weight(1f)) { onOpenRoute(SettingsRoute.INTEGRATIONS) }
                ReadinessDotPill("Calendar", calState.tone, Modifier.weight(1f)) { onOpenRoute(SettingsRoute.INTEGRATIONS) }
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
        Box(modifier = Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars).height(22.dp).background(scrimBrush).align(Alignment.TopCenter))
    }
}
