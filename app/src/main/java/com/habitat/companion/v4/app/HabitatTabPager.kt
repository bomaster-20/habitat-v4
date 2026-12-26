package com.habitat.companion.v4.app

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.habitat.companion.v4.core.design.motion.habitatPagerPageTransition
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion
import com.habitat.companion.v4.core.domain.proof.ProofTier
import com.habitat.companion.v4.feature.focus.FocusScreen
import com.habitat.companion.v4.feature.focus.FocusViewModel
import com.habitat.companion.v4.feature.settings.SettingsScreen
import com.habitat.companion.v4.feature.settings.SettingsViewModel
import com.habitat.companion.v4.feature.tasks.TasksScreen
import com.habitat.companion.v4.feature.tasks.TasksViewModel
import com.habitat.companion.v4.feature.today.TodayScreen
import com.habitat.companion.v4.feature.today.TodayViewModel
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * 4-tab HorizontalPager synced 1:1 with HabitatFloatingPill and NavigationRail.
 * Applies the user-selected PageTransitionStyle on the GPU layer while swiping.
 */
@Composable
fun HabitatTabPager(
    selectedTab: HabitatDestination,
    onSelectTab: (HabitatDestination) -> Unit,
    container: AppContainer,
    onOpenProofSubmit: (String?, ProofTier?) -> Unit,
    onOpenProofGallery: () -> Unit,
    onOpenWrapped: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalHabitatDesignTokens.current
    val reduced = LocalReducedMotion.current
    val tabs = HabitatDestination.entries
    val pagerState = rememberPagerState(
        initialPage = selectedTab.ordinal,
        pageCount = { tabs.size },
    )

    LaunchedEffect(selectedTab) {
        if (pagerState.currentPage != selectedTab.ordinal) {
            if (reduced) {
                pagerState.scrollToPage(selectedTab.ordinal)
            } else {
                pagerState.animateScrollToPage(selectedTab.ordinal)
            }
        }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { page ->
                tabs.getOrNull(page)?.let { dest ->
                    if (dest != selectedTab) onSelectTab(dest)
                }
            }
    }

    HorizontalPager(
        state = pagerState,
        beyondViewportPageCount = 1,
        modifier = modifier.fillMaxSize(),
    ) { page ->
        val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
        val pageModifier = Modifier
            .fillMaxSize()
            .habitatPagerPageTransition(
                style = tokens.pageTransitionStyle,
                pageOffset = pageOffset,
                reduced = reduced,
            )

        when (tabs[page]) {
            HabitatDestination.TODAY -> {
                val vm: TodayViewModel = viewModel(
                    factory = TodayViewModel.factory(
                        container.settingsRepository, container.metaRepository, container.timeBankRepository,
                        container.curboxRepository, container.proofRepository, container.taskRepository,
                    ),
                )
                TodayScreen(
                    viewModel = vm,
                    onOpenSettings = { onSelectTab(HabitatDestination.SETTINGS) },
                    onOpenFocus = { onSelectTab(HabitatDestination.FOCUS) },
                    onOpenSubmitProof = { onOpenProofSubmit(null, null) },
                    onOpenProofGallery = onOpenProofGallery,
                    onOpenWrapped = onOpenWrapped,
                    onOpenTasks = { onSelectTab(HabitatDestination.TASKS) },
                    modifier = pageModifier,
                )
            }
            HabitatDestination.FOCUS -> {
                val vm: FocusViewModel = viewModel(
                    factory = FocusViewModel.factory(
                        container.settingsRepository, container.curboxRepository, container.timeBankRepository,
                    ),
                )
                FocusScreen(
                    viewModel = vm,
                    onOpenSubmitProof = { onOpenProofSubmit(null, null) },
                    onOpenProofGallery = onOpenProofGallery,
                    onOpenIntegrations = { onSelectTab(HabitatDestination.SETTINGS) },
                    modifier = pageModifier,
                )
            }
            HabitatDestination.TASKS -> {
                val vm: TasksViewModel = viewModel(
                    factory = TasksViewModel.factory(container.settingsRepository, container.taskRepository),
                )
                TasksScreen(
                    viewModel = vm,
                    onVerifyWithProof = { title, tier -> onOpenProofSubmit(title, tier) },
                    modifier = pageModifier,
                )
            }
            HabitatDestination.SETTINGS -> {
                val vm: SettingsViewModel = viewModel(
                    factory = SettingsViewModel.factory(
                        container.settingsRepository, container.curboxRepository,
                        container.proofRepository, container.backupManager,
                    ),
                )
                SettingsScreen(viewModel = vm, modifier = pageModifier)
            }
        }
    }
}
