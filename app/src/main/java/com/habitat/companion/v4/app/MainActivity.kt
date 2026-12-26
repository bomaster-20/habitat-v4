package com.habitat.companion.v4.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.habitat.companion.v4.core.design.components.HabitatBottomNavigation
import com.habitat.companion.v4.core.design.components.HabitatCommandSearchSheet
import com.habitat.companion.v4.core.design.components.HabitatSideNavigationRail
import com.habitat.companion.v4.core.design.motion.habitatSheetBackdropDepth
import com.habitat.companion.v4.core.design.theme.HabitatTheme
import com.habitat.companion.v4.core.domain.model.AppSettings

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as HabitatApplication).container
        setContent {
            HabitatRootApp(container = container)
        }
    }
}

@Composable
private fun HabitatRootApp(container: AppContainer) {
    val settings by container.settingsRepository.settings.collectAsStateWithLifecycle(
        initialValue = AppSettings(),
    )
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentDest = HabitatDestination.fromRoute(backStack?.destination?.route)
    var searchOpen by remember { mutableStateOf(false) }

    val chromeItems = remember { HabitatDestination.entries.map { it.toChromeItem() } }
    val navigateTab: (String) -> Unit = remember(navController) {
        { route ->
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    HabitatTheme(
        config = settings.themeConfig,
        accentSlot = currentDest.accentSlot,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .habitatSheetBackdropDepth(if (searchOpen) 1f else 0f),
        ) {
            val useRail = maxWidth >= 600.dp
            val wideTablet = maxWidth >= 840.dp

            Scaffold(
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    if (!useRail) {
                        HabitatBottomNavigation(
                            items = chromeItems,
                            selectedId = currentDest.route,
                            style = settings.themeConfig.navBarStyle,
                            onSelect = navigateTab,
                            onOpenSearch = { searchOpen = true },
                        )
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .windowInsetsPadding(WindowInsets.displayCutout),
                ) {
                    if (useRail) {
                        HabitatSideNavigationRail(
                            items = chromeItems,
                            selectedId = currentDest.route,
                            extendedLabels = wideTablet,
                            onSelect = navigateTab,
                            onOpenSearch = { searchOpen = true },
                        )
                    }
                    AppNavHost(
                        navController = navController,
                        container = container,
                        onNavigateTab = navigateTab,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        if (searchOpen) {
            HabitatCommandSearchSheet(
                enabledModules = settings.enabledModules,
                onNavigateTab = navigateTab,
                onDismiss = { searchOpen = false },
            )
        }
    }
}
