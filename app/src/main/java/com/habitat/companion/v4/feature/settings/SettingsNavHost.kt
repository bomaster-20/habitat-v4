package com.habitat.companion.v4.feature.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.habitat.companion.v4.core.design.components.HabitatSurfaceCard
import com.habitat.companion.v4.core.design.motion.HabitatIconButton
import com.habitat.companion.v4.core.design.motion.HabitatPageTransitions
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion
import com.habitat.companion.v4.core.domain.model.EconomyMode

/**
 * Drill-down Settings navigation host using centralized HabitatPageTransitions
 * (zero raw tween/spring calls here) and tablet (>= 840dp) 2-pane Master-Detail layout.
 */
@Composable
internal fun SettingsNavHost(
    state: SettingsUiState,
    viewModel: SettingsViewModel,
    initialSection: String?,
    onExportFile: () -> Unit,
    onImportFile: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeRouteName by rememberSaveable { mutableStateOf<String?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategoryName by rememberSaveable { mutableStateOf(SettingsCategory.ALL.name) }

    LaunchedEffect(initialSection) {
        if (initialSection == "integrations") {
            activeRouteName = SettingsRoute.INTEGRATIONS.name
        }
    }

    val activeRoute = activeRouteName?.let { name ->
        SettingsRoute.entries.firstOrNull { it.name == name }
    }
    val selectedCategory = SettingsCategory.entries.firstOrNull { it.name == selectedCategoryName }
        ?: SettingsCategory.ALL
    val tokens = LocalHabitatDesignTokens.current
    val reduced = LocalReducedMotion.current

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isTablet = maxWidth >= 840.dp
        if (isTablet) {
            val detailRoute = activeRoute ?: SettingsRoute.APPEARANCE
            Row(modifier = Modifier.fillMaxSize()) {
                SettingsHomeScreen(
                    state = state,
                    searchQuery = searchQuery,
                    selectedCategory = selectedCategory,
                    selectedRouteForTablet = detailRoute,
                    onSearchChange = { searchQuery = it },
                    onCategorySelect = { selectedCategoryName = it.name },
                    onOpenRoute = { activeRouteName = it.name },
                    modifier = Modifier.weight(0.42f).fillMaxHeight(),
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
                    modifier = Modifier.weight(0.58f).fillMaxHeight(),
                )
            }
        } else {
            BackHandler(enabled = activeRoute != null) {
                activeRouteName = null
            }
            AnimatedContent(
                targetState = activeRoute,
                transitionSpec = {
                    HabitatPageTransitions.contentTransform(
                        style = tokens.pageTransitionStyle,
                        forward = targetState != null,
                        reduced = reduced,
                        motionScale = tokens.motionScale,
                    )
                },
                label = "settings_drilldown",
            ) { route ->
                if (route == null) {
                    SettingsHomeScreen(
                        state = state,
                        searchQuery = searchQuery,
                        selectedCategory = selectedCategory,
                        selectedRouteForTablet = null,
                        onSearchChange = { searchQuery = it },
                        onCategorySelect = { selectedCategoryName = it.name },
                        onOpenRoute = { activeRouteName = it.name },
                    )
                } else {
                    SettingsDetailPane(
                        route = route,
                        state = state,
                        viewModel = viewModel,
                        showBackArrow = true,
                        onBack = { activeRouteName = null },
                        onExportFile = onExportFile,
                        onImportFile = onImportFile,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsDetailPane(
    route: SettingsRoute,
    state: SettingsUiState,
    viewModel: SettingsViewModel,
    showBackArrow: Boolean,
    onBack: () -> Unit,
    onExportFile: () -> Unit,
    onImportFile: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalHabitatDesignTokens.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = tokens.screenHorizontalPadding, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(tokens.sectionGap),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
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
                Text(route.title, style = MaterialTheme.typography.headlineSmall)
                Text(route.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        when (route) {
            SettingsRoute.APPEARANCE -> {
                ThemePolarityCard(state.settings.themeConfig, viewModel::setBaseMode, viewModel::setColorScope, viewModel::setPresetId)
                ShapeTypographyCard(state.settings.themeConfig, viewModel::setCornerStyle, viewModel::setDensity, viewModel::setFontPairing)
                MotionAndChromeCard(
                    state.settings.themeConfig,
                    viewModel::setMotionScale,
                    viewModel::setSimpleMode,
                    viewModel::setNavBarStyle,
                    viewModel::setCelebrationStyle,
                    viewModel::setHapticsEnabled,
                    viewModel::triggerCelebrationPreview,
                )
                SettingsMotionPlaygroundCard(
                    config = state.settings.themeConfig,
                    onSelectPageTransition = viewModel::setPageTransitionStyle,
                    onToggleIconAnimations = viewModel::setIconAnimationsEnabled,
                    onTogglePassiveMorph = viewModel::setPassiveStatusMorphEnabled,
                )
            }
            SettingsRoute.INTEGRATIONS -> SettingsIntegrationsScreen(state, viewModel)
            SettingsRoute.GEMINI -> {
                HabitatSurfaceCard {
                    Text("Economy Mode", style = MaterialTheme.typography.titleMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EconomyMode.entries.forEach { mode ->
                            FilterChip(
                                selected = state.settings.economyMode == mode,
                                onClick = { viewModel.setEconomyMode(mode) },
                                modifier = Modifier.testTag("setting_economy_${mode.name.lowercase()}"),
                                label = { Text(mode.label) },
                            )
                        }
                    }
                    Text(state.settings.economyMode.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                SettingsGeminiCard(
                    settings = state.settings,
                    hasApiKey = state.hasApiKey,
                    pinging = state.pingInProgress,
                    pingMessage = state.pingMessage,
                    pingIsError = state.pingIsError,
                    onSaveApiKey = viewModel::saveApiKey,
                    onClearApiKey = viewModel::clearApiKey,
                    onTestConnection = viewModel::testGeminiConnection,
                    onSelectModelId = viewModel::setGeminiModelId,
                    onRequestQuickMinutes = viewModel::requestQuickMinutes,
                    onRequestDeepMinutes = viewModel::requestDeepMinutes,
                    onRequestHeavyMinutes = viewModel::requestHeavyMinutes,
                    onRequestFailMinutes = viewModel::requestFailMinutes,
                    onRequestStrictness = viewModel::requestProofStrictness,
                    onRequestVerificationEnabled = viewModel::requestProofVerificationEnabled,
                )
            }
            SettingsRoute.TASKS -> SettingsTasksCard(
                state.settings,
                viewModel::setTasksOrgSync,
                viewModel::setVoiceAiRefine,
                viewModel::requestSubtaskPayoutEnabled,
                viewModel::requestSubtaskPayoutMinutes,
            )
            SettingsRoute.BACKUP -> HabitatSurfaceCard(useContainerHigh = true) {
                Text("Non-Secret JSON Backup", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Export or import allow-listed schema v1 preferences. API keys and vault secrets are excluded by design.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onExportFile, shape = CircleShape, modifier = Modifier.weight(1f).testTag("settings_backup_export")) {
                        Text("Save JSON File")
                    }
                    OutlinedButton(onClick = onImportFile, shape = CircleShape, modifier = Modifier.weight(1f).testTag("settings_backup_import")) {
                        Text("Open JSON File")
                    }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = viewModel::openBackupSheet,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth().testTag("setting_open_backup"),
                ) { Text("Copy / Paste JSON Editor") }
            }
            SettingsRoute.DEVELOPER -> SettingsDeveloperScreen(state.settings, viewModel::setModuleEnabled)
        }

        Spacer(Modifier.height(104.dp))
    }
}
