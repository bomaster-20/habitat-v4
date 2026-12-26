package com.habitat.companion.v4.feature.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.components.HabitatEmptyStateCard
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens

@Composable
fun TasksPlaceholderScreen(modifier: Modifier = Modifier) {
    val tokens = LocalHabitatDesignTokens.current
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isTablet = maxWidth >= 840.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = tokens.screenHorizontalPadding, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(tokens.sectionGap),
        ) {
            Text("Tasks", style = MaterialTheme.typography.headlineMedium)
            if (isTablet) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(tokens.sectionGap),
                ) {
                    GeminiRoadmapCard(modifier = Modifier.weight(1f))
                    TasksBridgeRoadmapCard(modifier = Modifier.weight(1f))
                }
            } else {
                GeminiRoadmapCard()
                TasksBridgeRoadmapCard()
            }
        }
    }
}

@Composable
private fun GeminiRoadmapCard(modifier: Modifier = Modifier) {
    HabitatEmptyStateCard(
        icon = Icons.Outlined.AutoAwesome,
        badge = "SLICE 2 • PENDING",
        title = "BYOK Gemini Proof arrives in Slice 2",
        description = "Slice 0 includes zero INTERNET permission and zero API key fields.",
        modifier = modifier,
        detailLines = listOf(
            "Default model: gemini-3.5-flash-lite + custom model ID.",
            "Keys stored strictly in AndroidKeyStore LocalSecretVault.",
            "Retry proof photos stored in filesDir, never cacheDir.",
        ),
    )
}

@Composable
private fun TasksBridgeRoadmapCard(modifier: Modifier = Modifier) {
    HabitatEmptyStateCard(
        icon = Icons.Outlined.CheckCircle,
        badge = "SLICE 3 • PENDING",
        title = "Tasks.org bridge arrives in Slice 3",
        description = "No dead add buttons or placeholder task lists are shown before the real provider bridge lands.",
        modifier = modifier,
        detailLines = listOf(
            "Explicit ContentResolver projections (zero projection = null).",
            "Nested subtasks, Google Tasks metadata bridge & RecognizerIntent STT.",
            "Calendar big-events view follows in Slice 3.",
        ),
    )
}
