package com.habitat.companion.v4.app

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.habitat.companion.v4.core.design.motion.HabitatPageTransitions
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion
import com.habitat.companion.v4.core.domain.proof.ProofTier
import com.habitat.companion.v4.feature.focus.FocusDialScreen
import com.habitat.companion.v4.feature.focus.FocusViewModel
import com.habitat.companion.v4.feature.onboarding.SetupWizardScreen
import com.habitat.companion.v4.feature.onboarding.SetupWizardViewModel
import com.habitat.companion.v4.feature.settings.SettingsScreen
import com.habitat.companion.v4.feature.settings.SettingsViewModel
import com.habitat.companion.v4.feature.wrapped.WrappedRecapSheet
import com.habitat.companion.v4.feature.wrapped.WrappedViewModel

const val ROUTE_TABS = "tabs"
const val ROUTE_FOCUS_DIAL = "focus_dial"
const val ROUTE_WRAPPED = "wrapped"
const val ROUTE_SETTINGS = "settings"
const val ROUTE_SETUP_WIZARD = "setup_wizard"

/** Root navigation graph (strictly <= 120 lines; Proof camera floats at root instead of black full-screen route). */
@Composable
fun AppNavHost(
    navController: NavHostController,
    container: AppContainer,
    selectedTab: HabitatDestination,
    pendingTab: HabitatDestination?,
    onPendingTabConsumed: () -> Unit,
    onSelectTab: (HabitatDestination) -> Unit,
    onOpenFloatingProof: (String?, ProofTier?) -> Unit,
    onOpenProofLog: () -> Unit,
    onConfigureGeminiKey: () -> Unit,
    onSettingsSubRouteChanged: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalHabitatDesignTokens.current
    val reduced = LocalReducedMotion.current
    NavHost(
        navController = navController,
        startDestination = ROUTE_TABS,
        modifier = modifier,
        enterTransition = { HabitatPageTransitions.contentTransform(tokens.pageTransitionStyle, true, reduced, tokens.motionScale).targetContentEnter },
        exitTransition = { HabitatPageTransitions.contentTransform(tokens.pageTransitionStyle, true, reduced, tokens.motionScale).initialContentExit },
        popEnterTransition = { HabitatPageTransitions.contentTransform(tokens.pageTransitionStyle, false, reduced, tokens.motionScale).targetContentEnter },
        popExitTransition = { HabitatPageTransitions.contentTransform(tokens.pageTransitionStyle, false, reduced, tokens.motionScale).initialContentExit },
    ) {
        composable(ROUTE_TABS) {
            HabitatTabPager(
                selectedTab = selectedTab,
                pendingTab = pendingTab,
                onPendingTabConsumed = onPendingTabConsumed,
                onSelectTab = onSelectTab,
                container = container,
                onOpenFocusDial = { navController.navigate(ROUTE_FOCUS_DIAL) },
                onOpenFloatingProof = onOpenFloatingProof,
                onOpenProofLog = onOpenProofLog,
                onConfigureGeminiKey = onConfigureGeminiKey,
                onOpenWrapped = { navController.navigate(ROUTE_WRAPPED) },
                onOpenSetupWizard = { navController.navigate(ROUTE_SETUP_WIZARD) },
            )
        }
        composable(ROUTE_FOCUS_DIAL) {
            val vm: FocusViewModel = viewModel(factory = FocusViewModel.factory(container.settingsRepository, container.curboxRepository, container.timeBankRepository))
            FocusDialScreen(viewModel = vm, onBack = { navController.popBackStack() })
        }
        composable(ROUTE_WRAPPED) {
            val vm: WrappedViewModel = viewModel(factory = WrappedViewModel.factory(container.settingsRepository, container.proofRepository, container.timeBankRepository, container.clock))
            WrappedRecapSheet(viewModel = vm, onBack = { navController.popBackStack() })
        }
        composable(ROUTE_SETTINGS) {
            val vm: SettingsViewModel = viewModel(factory = SettingsViewModel.factory(container.settingsRepository, container.curboxRepository, container.proofRepository, container.backupManager, container.singleFlight))
            SettingsScreen(
                viewModel = vm,
                onOpenSetupWizard = { navController.navigate(ROUTE_SETUP_WIZARD) },
                onSubRouteChanged = onSettingsSubRouteChanged,
                proofLogSlot = { SettingsProofLogSlot(container, onOpenFloatingProof) { navController.navigate(ROUTE_WRAPPED) } },
                calendarSettingsSlot = { SettingsCalendarSlot(container) },
            )
        }
        composable(ROUTE_SETUP_WIZARD) {
            val vm: SetupWizardViewModel = viewModel(factory = SetupWizardViewModel.factory(container.settingsRepository, container.curboxRepository, container.proofRepository, container.taskRepository))
            SetupWizardScreen(viewModel = vm, onDone = { navController.popBackStack() })
        }
    }
}
