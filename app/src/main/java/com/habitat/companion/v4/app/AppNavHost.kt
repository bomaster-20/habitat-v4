package com.habitat.companion.v4.app

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.habitat.companion.v4.feature.focus.FocusScreen
import com.habitat.companion.v4.feature.focus.FocusViewModel
import com.habitat.companion.v4.feature.settings.SettingsScreen
import com.habitat.companion.v4.feature.settings.SettingsViewModel
import com.habitat.companion.v4.feature.tasks.TasksPlaceholderScreen
import com.habitat.companion.v4.feature.today.TodayScreen
import com.habitat.companion.v4.feature.today.TodayViewModel

/**
 * Root navigation graph (capped at <= 120 lines; zero feature StateFlows collected here).
 */
@Composable
fun AppNavHost(
    navController: NavHostController,
    container: AppContainer,
    onNavigateTab: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = HabitatDestination.TODAY.route,
        modifier = modifier,
    ) {
        composable(HabitatDestination.TODAY.route) {
            val vm: TodayViewModel = viewModel(
                factory = TodayViewModel.factory(
                    container.settingsRepository,
                    container.metaRepository,
                    container.timeBankRepository,
                    container.curboxRepository,
                ),
            )
            TodayScreen(
                viewModel = vm,
                onOpenSettings = { onNavigateTab(HabitatDestination.SETTINGS.route) },
                onOpenFocus = { onNavigateTab(HabitatDestination.FOCUS.route) },
            )
        }
        composable(HabitatDestination.FOCUS.route) {
            val vm: FocusViewModel = viewModel(
                factory = FocusViewModel.factory(
                    container.settingsRepository,
                    container.curboxRepository,
                    container.timeBankRepository,
                ),
            )
            FocusScreen(viewModel = vm)
        }
        composable(HabitatDestination.TASKS.route) {
            TasksPlaceholderScreen()
        }
        composable(HabitatDestination.SETTINGS.route) {
            val vm: SettingsViewModel = viewModel(
                factory = SettingsViewModel.factory(
                    container.settingsRepository,
                    container.curboxRepository,
                    container.backupManager,
                ),
            )
            SettingsScreen(viewModel = vm)
        }
    }
}
