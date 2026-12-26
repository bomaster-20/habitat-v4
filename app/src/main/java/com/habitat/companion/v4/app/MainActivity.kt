package com.habitat.companion.v4.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.habitat.companion.v4.core.design.components.HabitatBottomNavigation
import com.habitat.companion.v4.core.design.components.HabitatCommandSearchSheet
import com.habitat.companion.v4.core.design.components.HabitatSideNavigationRail
import com.habitat.companion.v4.core.design.motion.HabitatPageTransitions
import com.habitat.companion.v4.core.design.motion.habitatSheetBackdropDepth
import com.habitat.companion.v4.core.design.theme.HabitatTheme
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion
import com.habitat.companion.v4.core.domain.model.AppSettings
import com.habitat.companion.v4.core.domain.model.HabitatNavBarStyle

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
    val currentRoute = backStack?.destination?.route
    val onTabsRoute = currentRoute == null || currentRoute == ROUTE_TABS
    var selectedTabName by rememberSaveable { mutableStateOf(HabitatDestination.TODAY.name) }
    val selectedTab = HabitatDestination.entries.firstOrNull { it.name == selectedTabName } ?: HabitatDestination.TODAY
    var searchOpen by remember { mutableStateOf(false) }

    val chromeItems = remember { HabitatDestination.entries.map { it.toChromeItem() } }
    val selectTab: (HabitatDestination) -> Unit = remember(navController) {
        { dest ->
            selectedTabName = dest.name
            if (navController.currentDestination?.route != ROUTE_TABS) {
                navController.popBackStack(ROUTE_TABS, false)
            }
        }
    }
    val selectTabByRoute: (String) -> Unit = remember(selectTab) {
        { route -> selectTab(HabitatDestination.fromRoute(route)) }
    }

    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    HabitatTheme(
        config = settings.themeConfig,
        accentSlot = selectedTab.accentSlot,
    ) {
        val tokens = LocalHabitatDesignTokens.current
        val reduced = LocalReducedMotion.current

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .habitatSheetBackdropDepth(if (searchOpen) 1f else 0f),
        ) {
            val useRail = maxWidth >= 600.dp
            val wideTablet = maxWidth >= 840.dp
            val floatingPill = !useRail &&
                settings.themeConfig.navBarStyle == HabitatNavBarStyle.FLOATING_PILL
            val showBottomChrome = !useRail && onTabsRoute && !imeVisible

            Box(modifier = Modifier.fillMaxSize()) {
                Scaffold(
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    bottomBar = {
                        if (showBottomChrome && !floatingPill) {
                            HabitatBottomNavigation(
                                items = chromeItems,
                                selectedId = selectedTab.route,
                                style = settings.themeConfig.navBarStyle,
                                onSelect = selectTabByRoute,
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
                        if (useRail && onTabsRoute) {
                            HabitatSideNavigationRail(
                                items = chromeItems,
                                selectedId = selectedTab.route,
                                extendedLabels = wideTablet,
                                onSelect = selectTabByRoute,
                                onOpenSearch = { searchOpen = true },
                            )
                        }
                        AppNavHost(
                            navController = navController,
                            container = container,
                            selectedTab = selectedTab,
                            onSelectTab = selectTab,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                if (floatingPill) {
                    AnimatedVisibility(
                        visible = showBottomChrome,
                        enter = HabitatPageTransitions.floatingPillEnter(reduced, tokens.motionScale),
                        exit = HabitatPageTransitions.floatingPillExit(reduced, tokens.motionScale),
                        modifier = Modifier.align(Alignment.BottomCenter),
                    ) {
                        HabitatBottomNavigation(
                            items = chromeItems,
                            selectedId = selectedTab.route,
                            style = settings.themeConfig.navBarStyle,
                            onSelect = selectTabByRoute,
                            onOpenSearch = { searchOpen = true },
                        )
                    }
                }
            }
        }

        if (searchOpen) {
            HabitatCommandSearchSheet(
                enabledModules = settings.enabledModules,
                onNavigateTab = selectTabByRoute,
                onDismiss = { searchOpen = false },
            )
        }
    }
}
