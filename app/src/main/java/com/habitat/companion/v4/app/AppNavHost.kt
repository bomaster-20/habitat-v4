package com.habitat.companion.v4.app

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.habitat.companion.v4.core.design.motion.HabitatPageTransitions
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion
import com.habitat.companion.v4.core.domain.proof.ProofTier
import com.habitat.companion.v4.feature.focus.FocusDialScreen
import com.habitat.companion.v4.feature.focus.FocusViewModel
import com.habitat.companion.v4.feature.onboarding.SetupWizardScreen
import com.habitat.companion.v4.feature.onboarding.SetupWizardViewModel
import com.habitat.companion.v4.feature.proof.ProofCameraStudioScreen
import com.habitat.companion.v4.feature.proof.ProofGallerySheet
import com.habitat.companion.v4.feature.proof.ProofViewModel
import com.habitat.companion.v4.feature.settings.SettingsScreen
import com.habitat.companion.v4.feature.settings.SettingsViewModel
import com.habitat.companion.v4.feature.wrapped.WrappedRecapSheet
import com.habitat.companion.v4.feature.wrapped.WrappedViewModel

const val ROUTE_TABS = "tabs"
const val ROUTE_FOCUS_DIAL = "focus_dial"
const val ROUTE_PROOF_SUBMIT = "proof_submit"
private const val ROUTE_PROOF_SUBMIT_PATTERN = "proof_submit?title={title}&tier={tier}"
const val ROUTE_PROOF_GALLERY = "proof_gallery"
const val ROUTE_WRAPPED = "wrapped"
const val ROUTE_SETTINGS = "settings"
const val ROUTE_SETUP_WIZARD = "setup_wizard"

/** Root navigation graph (strictly <= 120 lines; zero feature StateFlows collected here). */
@Composable
fun AppNavHost(
    navController: NavHostController,
    container: AppContainer,
    selectedTab: HabitatDestination,
    onSelectTab: (HabitatDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalHabitatDesignTokens.current
    val reduced = LocalReducedMotion.current
    val openProofSubmit: (String?, ProofTier?) -> Unit = { title, tier ->
        val encoded = if (title.isNullOrBlank()) "" else Uri.encode(title.take(120))
        navController.navigate("$ROUTE_PROOF_SUBMIT?title=$encoded&tier=${tier?.name.orEmpty()}")
    }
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
                selectedTab = selectedTab, onSelectTab = onSelectTab, container = container,
                onOpenFocusDial = { navController.navigate(ROUTE_FOCUS_DIAL) },
                onOpenProofSubmit = openProofSubmit,
                onOpenWrapped = { navController.navigate(ROUTE_WRAPPED) },
                onOpenSetupWizard = { navController.navigate(ROUTE_SETUP_WIZARD) },
            )
        }
        composable(ROUTE_FOCUS_DIAL) {
            val vm: FocusViewModel = viewModel(factory = FocusViewModel.factory(container.settingsRepository, container.curboxRepository, container.timeBankRepository))
            FocusDialScreen(viewModel = vm, onBack = { navController.popBackStack() })
        }
        composable(
            route = ROUTE_PROOF_SUBMIT_PATTERN,
            arguments = listOf(
                navArgument("title") { type = NavType.StringType; defaultValue = "" },
                navArgument("tier") { type = NavType.StringType; defaultValue = "" },
            ),
        ) { entry ->
            val vm: ProofViewModel = viewModel(factory = ProofViewModel.factory(container.settingsRepository, container.proofRepository))
            ProofCameraStudioScreen(
                viewModel = vm, photoStore = container.proofPhotoStore,
                initialTitle = entry.arguments?.getString("title")?.takeIf { it.isNotBlank() },
                initialTier = entry.arguments?.getString("tier")?.let { raw -> ProofTier.entries.firstOrNull { it.name == raw } },
                onOpenGallery = { navController.navigate(ROUTE_PROOF_GALLERY) },
                onOpenSettings = { navController.navigate(ROUTE_SETTINGS) },
                onBack = { navController.popBackStack() },
            )
        }
        composable(ROUTE_PROOF_GALLERY) {
            val vm: ProofViewModel = viewModel(factory = ProofViewModel.factory(container.settingsRepository, container.proofRepository))
            ProofGallerySheet(viewModel = vm, onOpenSubmitProof = { openProofSubmit(null, null) }, onOpenWrapped = { navController.navigate(ROUTE_WRAPPED) }, onBack = { navController.popBackStack() })
        }
        composable(ROUTE_WRAPPED) {
            val vm: WrappedViewModel = viewModel(factory = WrappedViewModel.factory(container.settingsRepository, container.proofRepository, container.timeBankRepository, container.clock))
            WrappedRecapSheet(viewModel = vm, onBack = { navController.popBackStack() })
        }
        composable(ROUTE_SETTINGS) {
            val vm: SettingsViewModel = viewModel(factory = SettingsViewModel.factory(container.settingsRepository, container.curboxRepository, container.proofRepository, container.backupManager, container.taskRepository, container.singleFlight))
            SettingsScreen(viewModel = vm, onOpenSetupWizard = { navController.navigate(ROUTE_SETUP_WIZARD) })
        }
        composable(ROUTE_SETUP_WIZARD) {
            val vm: SetupWizardViewModel = viewModel(factory = SetupWizardViewModel.factory(container.settingsRepository, container.curboxRepository, container.proofRepository, container.taskRepository))
            SetupWizardScreen(viewModel = vm, onDone = { navController.popBackStack() })
        }
    }
}
