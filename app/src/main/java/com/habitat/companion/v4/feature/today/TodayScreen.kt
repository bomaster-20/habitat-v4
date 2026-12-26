package com.habitat.companion.v4.feature.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habitat.companion.v4.core.design.motion.CelebrationBurstOverlay
import com.habitat.companion.v4.core.design.motion.rememberHabitatHapticSnap
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens

@Composable
fun TodayScreen(
    viewModel: TodayViewModel,
    onOpenSettings: () -> Unit,
    onOpenFocus: () -> Unit,
    onOpenSubmitProof: () -> Unit,
    onOpenProofGallery: () -> Unit,
    onOpenWrapped: () -> Unit,
    onOpenTasks: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val tokens = LocalHabitatDesignTokens.current
    val hapticSnap = rememberHabitatHapticSnap()

    Box(modifier = modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isTablet = maxWidth >= 840.dp
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = tokens.screenHorizontalPadding, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(tokens.sectionGap),
            ) {
                if (isTablet) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(tokens.sectionGap),
                        verticalAlignment = Alignment.Top,
                    ) {
                        TodayHeroCard(
                            state = state,
                            onBadgeTap = {
                                hapticSnap()
                                viewModel.onBadgeTapped()
                            },
                            onOpenFocus = onOpenFocus,
                            onOpenSubmitProof = onOpenSubmitProof,
                            onOpenProofGallery = onOpenProofGallery,
                            onOpenWrapped = onOpenWrapped,
                            modifier = Modifier.weight(1f),
                        )
                        TodayUpNextCard(
                            state = state,
                            onOpenTasks = onOpenTasks,
                            modifier = Modifier.weight(1f),
                        )
                    }
                } else {
                    TodayHeroCard(
                        state = state,
                        onBadgeTap = {
                            hapticSnap()
                            viewModel.onBadgeTapped()
                        },
                        onOpenFocus = onOpenFocus,
                        onOpenSubmitProof = onOpenSubmitProof,
                        onOpenProofGallery = onOpenProofGallery,
                        onOpenWrapped = onOpenWrapped,
                    )
                    TodayUpNextCard(state = state, onOpenTasks = onOpenTasks)
                }
                Spacer(Modifier.height(104.dp))
            }
        }

        CelebrationBurstOverlay(
            triggerId = state.celebrationTrigger,
            style = state.settings.themeConfig.celebrationStyle,
            onFinished = viewModel::onCelebrationFinished,
        )
    }
}
