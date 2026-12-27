package com.habitat.companion.v4.feature.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.clip
import com.habitat.companion.v4.core.design.components.HabitatSurfaceCard
import com.habitat.companion.v4.core.design.components.LocalHabitatChromeCommand
import com.habitat.companion.v4.core.design.components.LocalHabitatUndo
import com.habitat.companion.v4.core.design.expressive.HabitatLiquidButton
import com.habitat.companion.v4.core.design.motion.HabitatIconButton
import com.habitat.companion.v4.core.design.motion.HabitatPageTransitions
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.design.motion.rememberHabitatHaptics
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion
import com.habitat.companion.v4.feature.settings.studio.ThemeStudioScreen

@Composable
internal fun SettingsNavHost(
    state: SettingsUiState,
    viewModel: SettingsViewModel,
    initialSection: String?,
    onExportFile: () -> Unit,
    onImportFile: () -> Unit,
    onOpenSetupWizard: () -> Unit,
    onSubRouteChanged: (String?) -> Unit = {},
    proofLogSlot: @Composable () -> Unit = {},
    calendarSettingsSlot: @Composable () -> Unit = {},
    tasksDiagnosticSlot: @Composable () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var activeRouteName by rememberSaveable { mutableStateOf<String?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val chromeCommand = LocalHabitatChromeCommand.current

    LaunchedEffect(initialSection) {
        when (initialSection?.lowercase()) {
            "studio", "appearance", "motion" -> activeRouteName = SettingsRoute.STUDIO.name
            "integrations", "lockdown", "study_ai" -> activeRouteName = SettingsRoute.INTEGRATIONS.name
            "features" -> activeRouteName = SettingsRoute.FEATURES.name
            "backups", "proof_log" -> activeRouteName = SettingsRoute.BACKUPS.name
            "help", "wizard" -> activeRouteName = SettingsRoute.HELP.name
        }
    }

    LaunchedEffect(chromeCommand.settingsSeq) {
        if (chromeCommand.settingsSeq > 0) {
            when (chromeCommand.settingsTargetRoute) {
                "ROOT" -> activeRouteName = null
                "INTEGRATIONS" -> activeRouteName = SettingsRoute.INTEGRATIONS.name
                "STUDIO" -> activeRouteName = SettingsRoute.STUDIO.name
                "PROOF_LOG", "BACKUPS" -> activeRouteName = SettingsRoute.BACKUPS.name
            }
        }
    }

    LaunchedEffect(activeRouteName) { onSubRouteChanged(activeRouteName) }

    val activeRoute = activeRouteName?.let { name -> SettingsRoute.entries.firstOrNull { it.name == name } }
    val tokens = LocalHabitatDesignTokens.current
    val reduced = LocalReducedMotion.current

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isTwoPane = maxWidth >= 600.dp
        if (isTwoPane) {
            val detailRoute = activeRoute ?: SettingsRoute.STUDIO
            Row(modifier = Modifier.fillMaxSize()) {
                SettingsHomeScreen(
                    state = state,
                    searchQuery = searchQuery,
                    selectedRouteForTablet = detailRoute,
                    onSearchChange = { searchQuery = it },
                    onOpenRoute = { activeRouteName = it.name },
                    modifier = Modifier.weight(0.38f).fillMaxHeight(),
                )
                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsDetailPane(
                    route = detailRoute,
                    state = state,
                    viewModel = viewModel,
                    showBackArrow = false,
                    onBack = {},
                    onExportFile = onExportFile,
                    onImportFile = onImportFile,
                    onOpenSetupWizard = onOpenSetupWizard,
                    proofLogSlot = proofLogSlot,
                    calendarSettingsSlot = calendarSettingsSlot,
                    tasksDiagnosticSlot = tasksDiagnosticSlot,
                    modifier = Modifier.weight(0.62f).fillMaxHeight(),
                )
            }
        } else {
            BackHandler(enabled = activeRoute != null) { activeRouteName = null }
            AnimatedContent(
                targetState = activeRoute,
                transitionSpec = {
                    HabitatPageTransitions.contentTransform(tokens.pageTransitionStyle, targetState != null, reduced, tokens.motionScale)
                },
                label = "settings_drilldown",
            ) { route ->
                if (route == null) {
                    SettingsHomeScreen(state, searchQuery, null, { searchQuery = it }, { activeRouteName = it.name })
                } else {
                    SettingsDetailPane(route, state, viewModel, true, { activeRouteName = null }, onExportFile, onImportFile, onOpenSetupWizard, proofLogSlot, calendarSettingsSlot, tasksDiagnosticSlot)
                }
            }
        }
    }
}

@Composable
private fun SettingsDetailPane(
    route: SettingsRoute,
    state: SettingsUiState,
    viewModel: SettingsViewModel,
    showBackArrow: Boolean,
    onBack: () -> Unit,
    onExportFile: () -> Unit,
    onImportFile: () -> Unit,
    onOpenSetupWizard: () -> Unit,
    proofLogSlot: @Composable () -> Unit = {},
    calendarSettingsSlot: @Composable () -> Unit = {},
    tasksDiagnosticSlot: @Composable () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val tokens = LocalHabitatDesignTokens.current
    if (route == SettingsRoute.STUDIO) {
        // STUDIO owns a keyed LazyColumn + pinned preview (NEVER wrap LazyColumn inside verticalScroll!)
        Column(
            modifier = modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = tokens.screenHorizontalPadding, vertical = 10.dp),
        ) {
            DetailHeader(route, showBackArrow, onBack)
            Spacer(Modifier.height(8.dp))
            ThemeStudioScreen(state = state, viewModel = viewModel, modifier = Modifier.weight(1f))
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = tokens.screenHorizontalPadding, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(tokens.sectionGap),
        ) {
            DetailHeader(route, showBackArrow, onBack)
            when (route) {
                SettingsRoute.INTEGRATIONS -> {
                    tasksDiagnosticSlot()
                    calendarSettingsSlot()
                    SettingsIntegrationsScreen(state, viewModel)
                    SettingsStudyAiRoute(state, viewModel)
                }
                SettingsRoute.FEATURES -> SettingsFeaturesRoute(state, viewModel)
                SettingsRoute.BACKUPS -> {
                    SettingsBackupRoute(onExportFile, onImportFile, viewModel::openBackupSheet)
                    proofLogSlot()
                }
                SettingsRoute.HELP -> {
                    val undo = LocalHabitatUndo.current
                    val haptics = rememberHabitatHaptics()
                    var secretTaps by remember { mutableIntStateOf(0) }
                    HabitatSurfaceCard(useContainerHigh = true) {
                        Text("Guided Setup Wizard", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Inspect all live and upcoming Habitat nodes and run step-by-step checks.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(8.dp))
                        HabitatLiquidButton(onClick = onOpenSetupWizard, modifier = Modifier.fillMaxWidth().testTag("settings_open_wizard")) {
                            Text("Open Setup Wizard", maxLines = 1, softWrap = false)
                        }
                    }
                    HabitatSurfaceCard {
                        Text("System Honesty & Privacy", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "• API keys stay strictly inside AndroidKeyStore (excluded from backups).\n• No broad storage permissions, no privileged bridges, no package-list scanning.\n• Icon morphing is permanently active; only Reduced Motion / 0x scale snaps it.\n• Room schema v6 preserves 1.json–5.json intact via MIGRATION_5_6.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    HabitatSurfaceCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.small)
                                .clickable {
                                    haptics.tick()
                                    secretTaps = (secretTaps + 1).let { if (it > 7) 1 else it }
                                    if (secretTaps == 7) {
                                        haptics.milestone()
                                        undo?.showMessage("Habitat V4 v0.1.8-dev — built for focused days.")
                                    }
                                }
                                .padding(vertical = 6.dp)
                                .testTag("settings_version_secret_row"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Habitat V4 · v0.1.8-dev (Slice 4.6)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                                repeat(7) { idx ->
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (idx < secretTaps) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f),
                                            ),
                                    )
                                }
                            }
                        }
                    }
                }
                SettingsRoute.STUDIO -> Unit
            }
            Spacer(Modifier.height(104.dp))
        }
    }
}

@Composable
private fun DetailHeader(route: SettingsRoute, showBackArrow: Boolean, onBack: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (showBackArrow) {
            HabitatIconButton(
                onClick = onBack,
                idleIcon = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = "Back to Settings",
                motionKind = IconMotionKind.ARROW_NUDGE,
                forwardArrow = false,
                modifier = Modifier.testTag("settings_subscreen_back"),
            )
            Spacer(Modifier.width(4.dp))
        }
        Column {
            Text(route.title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onBackground)
            Text(route.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
