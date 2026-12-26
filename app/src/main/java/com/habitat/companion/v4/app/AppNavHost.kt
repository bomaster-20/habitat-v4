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
import com.habitat.companion.v4.core.domain.proof.ProofTier
import com.habitat.companion.v4.feature.focus.FocusScreen
import com.habitat.companion.v4.feature.focus.FocusViewModel
import com.habitat.companion.v4.feature.proof.ProofGallerySheet
import com.habitat.companion.v4.feature.proof.ProofViewModel
import com.habitat.companion.v4.feature.proof.SubmitProofSheet
import com.habitat.companion.v4.feature.settings.SettingsScreen
import com.habitat.companion.v4.feature.settings.SettingsViewModel
import com.habitat.companion.v4.feature.tasks.TasksScreen
import com.habitat.companion.v4.feature.tasks.TasksViewModel
import com.habitat.companion.v4.feature.today.TodayScreen
import com.habitat.companion.v4.feature.today.TodayViewModel
import com.habitat.companion.v4.feature.wrapped.WrappedRecapSheet
import com.habitat.companion.v4.feature.wrapped.WrappedViewModel

private const val ROUTE_PROOF_SUBMIT = "proof_submit"
private const val ROUTE_PROOF_SUBMIT_PATTERN = "proof_submit?title={title}&tier={tier}"
private const val ROUTE_PROOF_GALLERY = "proof_gallery"
private const val ROUTE_WRAPPED = "wrapped"

/** Root navigation graph (<= 120 lines; zero feature StateFlows collected here). */
@Composable
fun AppNavHost(
    navController: NavHostController,
    container: AppContainer,
    onNavigateTab: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val openProofSubmit: (String?, ProofTier?) -> Unit = { title, tier ->
        val encoded = if (title.isNullOrBlank()) "" else Uri.encode(title.take(120))
        navController.navigate("$ROUTE_PROOF_SUBMIT?title=$encoded&tier=${tier?.name.orEmpty()}")
    }
    NavHost(navController = navController, startDestination = HabitatDestination.TODAY.route, modifier = modifier) {
        composable(HabitatDestination.TODAY.route) {
            val vm: TodayViewModel = viewModel(
                factory = TodayViewModel.factory(
                    container.settingsRepository, container.metaRepository, container.timeBankRepository,
                    container.curboxRepository, container.proofRepository, container.taskRepository,
                ),
            )
            TodayScreen(
                viewModel = vm,
                onOpenSettings = { onNavigateTab(HabitatDestination.SETTINGS.route) },
                onOpenFocus = { onNavigateTab(HabitatDestination.FOCUS.route) },
                onOpenSubmitProof = { openProofSubmit(null, null) },
                onOpenProofGallery = { navController.navigate(ROUTE_PROOF_GALLERY) },
                onOpenWrapped = { navController.navigate(ROUTE_WRAPPED) },
                onOpenTasks = { onNavigateTab(HabitatDestination.TASKS.route) },
            )
        }
        composable(HabitatDestination.FOCUS.route) {
            val vm: FocusViewModel = viewModel(
                factory = FocusViewModel.factory(container.settingsRepository, container.curboxRepository, container.timeBankRepository),
            )
            FocusScreen(
                viewModel = vm,
                onOpenSubmitProof = { openProofSubmit(null, null) },
                onOpenProofGallery = { navController.navigate(ROUTE_PROOF_GALLERY) },
            )
        }
        composable(HabitatDestination.TASKS.route) {
            val vm: TasksViewModel = viewModel(factory = TasksViewModel.factory(container.settingsRepository, container.taskRepository))
            TasksScreen(viewModel = vm, onVerifyWithProof = { title, tier -> openProofSubmit(title, tier) })
        }
        composable(HabitatDestination.SETTINGS.route) {
            val vm: SettingsViewModel = viewModel(
                factory = SettingsViewModel.factory(
                    container.settingsRepository, container.curboxRepository, container.proofRepository, container.backupManager,
                ),
            )
            SettingsScreen(viewModel = vm)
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
                viewModel = vm,
                photoStore = container.proofPhotoStore,
                initialTitle = initTitle,
                initialTier = initTier,
                onOpenGallery = { navController.navigate(ROUTE_PROOF_GALLERY) },
                onOpenSettings = { onNavigateTab(HabitatDestination.SETTINGS.route) },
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
