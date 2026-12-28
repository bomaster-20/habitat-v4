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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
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
import com.habitat.companion.v4.core.design.components.LocalHabitatChromeCommand
import com.habitat.companion.v4.core.design.motion.HabitatIconButton
import com.habitat.companion.v4.core.design.motion.HabitatPageTransitions
import com.habitat.companion.v4.core.design.motion.IconMotionKind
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
    modifier: Modifier = Modifier,
) {
    var activeRouteName by rememberSaveable { mutableStateOf<String?>(null) }
    var targetDeck by rememberSaveable { mutableStateOf<String?>(null) }
    var focusAnchorId by rememberSaveable { mutableStateOf<String?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val chromeCommand = LocalHabitatChromeCommand.current

    fun openRoute(route: SettingsRoute, deck: String? = null, anchor: String? = null) {
        activeRouteName = route.name
        targetDeck = deck
        focusAnchorId = anchor
    }

    LaunchedEffect(initialSection) {
        when (initialSection?.lowercase()) {
            "studio", "appearance", "motion" -> openRoute(SettingsRoute.STUDIO)
            "integrations", "lockdown", "study_ai" -> openRoute(SettingsRoute.INTEGRATIONS)
            "features" -> openRoute(SettingsRoute.FEATURES)
            "backups", "proof_log" -> openRoute(SettingsRoute.BACKUPS)
            "help", "wizard" -> openRoute(SettingsRoute.HELP)
        }
    }

    LaunchedEffect(chromeCommand.settingsSeq) {
        if (chromeCommand.settingsSeq > 0) {
            when (chromeCommand.settingsTargetRoute) {
                "ROOT" -> { activeRouteName = null; targetDeck = null; focusAnchorId = null }
                "INTEGRATIONS" -> openRoute(SettingsRoute.INTEGRATIONS, chromeCommand.settingsTargetDeck, chromeCommand.settingsFocusAnchorId)
                "STUDIO" -> openRoute(SettingsRoute.STUDIO, chromeCommand.settingsTargetDeck, chromeCommand.settingsFocusAnchorId)
                "PROOF_LOG", "BACKUPS" -> openRoute(SettingsRoute.BACKUPS)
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
                    onOpenRoute = ::openRoute,
                    onOpenSetupWizard = onOpenSetupWizard,
                    modifier = Modifier.weight(0.38f).fillMaxHeight(),
                )
                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsDetailPane(
                    route = detailRoute, state = state, viewModel = viewModel, showBackArrow = false, onBack = {},
                    targetDeck = targetDeck, focusAnchorId = focusAnchorId,
                    onExportFile = onExportFile, onImportFile = onImportFile, onOpenSetupWizard = onOpenSetupWizard,
                    proofLogSlot = proofLogSlot, calendarSettingsSlot = calendarSettingsSlot,
                    modifier = Modifier.weight(0.62f).fillMaxHeight(),
                )
            }
        } else {
            BackHandler(enabled = activeRoute != null) { activeRouteName = null; targetDeck = null; focusAnchorId = null }
            AnimatedContent(
                targetState = activeRoute,
                transitionSpec = {
                    HabitatPageTransitions.contentTransform(tokens.pageTransitionStyle, targetState != null, reduced, tokens.motionScale)
                },
                label = "settings_drilldown",
            ) { route ->
                if (route == null) {
                    SettingsHomeScreen(state, searchQuery, null, { searchQuery = it }, ::openRoute, onOpenSetupWizard)
                } else {
                    SettingsDetailPane(
                        route = route, state = state, viewModel = viewModel, showBackArrow = true,
                        onBack = { activeRouteName = null; targetDeck = null; focusAnchorId = null },
                        targetDeck = targetDeck, focusAnchorId = focusAnchorId,
                        onExportFile = onExportFile, onImportFile = onImportFile, onOpenSetupWizard = onOpenSetupWizard,
                        proofLogSlot = proofLogSlot, calendarSettingsSlot = calendarSettingsSlot,
                    )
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
    targetDeck: String?,
    focusAnchorId: String?,
    onExportFile: () -> Unit,
    onImportFile: () -> Unit,
    onOpenSetupWizard: () -> Unit,
    proofLogSlot: @Composable () -> Unit = {},
    calendarSettingsSlot: @Composable () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val tokens = LocalHabitatDesignTokens.current
    if (route == SettingsRoute.STUDIO) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = tokens.screenHorizontalPadding, vertical = 10.dp),
        ) {
            DetailHeader(route, showBackArrow, onBack)
            Spacer(Modifier.height(8.dp))
            ThemeStudioScreen(
                state = state,
                viewModel = viewModel,
                requestedDeck = targetDeck,
                focusAnchorId = focusAnchorId,
                modifier = Modifier.weight(1f),
            )
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.statusBars)
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = tokens.screenHorizontalPadding, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(tokens.sectionGap),
        ) {
            DetailHeader(route, showBackArrow, onBack)
            when (route) {
                SettingsRoute.INTEGRATIONS -> {
                    SettingsIntegrationsScreen(
                        state = state,
                        viewModel = viewModel,
                        focusAnchorId = focusAnchorId,
                        calendarSettingsSlot = calendarSettingsSlot,
                    )
                }
                SettingsRoute.FEATURES -> SettingsFeaturesRoute(state, viewModel)
                SettingsRoute.BACKUPS -> {
                    SettingsBackupRoute(onExportFile, onImportFile, viewModel::openBackupSheet)
                    proofLogSlot()
                }
                SettingsRoute.HELP -> SettingsHelpSection(onOpenSetupWizard)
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
