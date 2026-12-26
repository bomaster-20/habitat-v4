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
import com.habitat.companion.v4.feature.proof.ProofGallerySheet
import com.habitat.companion.v4.feature.proof.ProofViewModel
import com.habitat.companion.v4.feature.proof.SubmitProofSheet
import com.habitat.companion.v4.feature.wrapped.WrappedRecapSheet
import com.habitat.companion.v4.feature.wrapped.WrappedViewModel

const val ROUTE_TABS = "tabs"
const val ROUTE_PROOF_SUBMIT = "proof_submit"
private const val ROUTE_PROOF_SUBMIT_PATTERN = "proof_submit?title={title}&tier={tier}"
const val ROUTE_PROOF_GALLERY = "proof_gallery"
const val ROUTE_WRAPPED = "wrapped"

/** Root navigation graph (<= 120 lines; zero feature StateFlows collected here). */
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
                selectedTab = selectedTab,
                onSelectTab = onSelectTab,
                container = container,
                onOpenProofSubmit = openProofSubmit,
                onOpenProofGallery = { navController.navigate(ROUTE_PROOF_GALLERY) },
                onOpenWrapped = { navController.navigate(ROUTE_WRAPPED) },
            )
        }
        composable(
            route = ROUTE_PROOF_SUBMIT_PATTERN,
            arguments = listOf(
                navArgument("title") { type = NavType.StringType; defaultValue = "" },
                navArgument("tier") { type = NavType.StringType; defaultValue = "" },
            ),
        ) { entry ->
            val vm: ProofViewModel = viewModel(factory = ProofViewModel.factory(container.settingsRepository, container.proofRepository))
            val initTitle = entry.arguments?.getString("title")?.takeIf { it.isNotBlank() }
            val initTier = entry.arguments?.getString("tier")?.let { raw -> ProofTier.entries.firstOrNull { it.name == raw } }
            SubmitProofSheet(
                viewModel = vm, photoStore = container.proofPhotoStore, initialTitle = initTitle, initialTier = initTier,
                onOpenGallery = { navController.navigate(ROUTE_PROOF_GALLERY) },
                onOpenSettings = { navController.popBackStack(ROUTE_TABS, false); onSelectTab(HabitatDestination.SETTINGS) },
                onBack = { navController.popBackStack() },
            )
        }
        composable(ROUTE_PROOF_GALLERY) {
            val vm: ProofViewModel = viewModel(factory = ProofViewModel.factory(container.settingsRepository, container.proofRepository))
            ProofGallerySheet(
                viewModel = vm,
                onOpenSubmitProof = { openProofSubmit(null, null) },
                onOpenWrapped = { navController.navigate(ROUTE_WRAPPED) },
                onBack = { navController.popBackStack() },
            )
        }
        composable(ROUTE_WRAPPED) {
            val vm: WrappedViewModel = viewModel(
                factory = WrappedViewModel.factory(container.settingsRepository, container.proofRepository, container.timeBankRepository),
            )
            WrappedRecapSheet(viewModel = vm, onBack = { navController.popBackStack() })
        }
    }
}
