package com.habitat.companion.v4.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.motion.HabitatIconButton
import com.habitat.companion.v4.core.design.motion.HabitatLeadingIconBadge
import com.habitat.companion.v4.core.design.motion.HabitatMorphIcon
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.domain.curbox.CurboxConnectionStatus

/**
 * Clean drill-down Settings home screen: live Search Bar, Category Filter Chips,
 * and tonal icon list rows with 1-line live value + trailing chevron (zero accordions).
 */
@Composable
internal fun SettingsHomeScreen(
    state: SettingsUiState,
    searchQuery: String,
    selectedCategory: SettingsCategory,
    selectedRouteForTablet: SettingsRoute?,
    onSearchChange: (String) -> Unit,
    onCategorySelect: (SettingsCategory) -> Unit,
    onOpenRoute: (SettingsRoute) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalHabitatDesignTokens.current
    val curboxLive = when (state.curbox.connection.status) {
        CurboxConnectionStatus.CONNECTED -> "Curbox v${state.curbox.connection.apiVersion}"
        CurboxConnectionStatus.PERMISSION_NEEDED -> "Curbox access needed"
        CurboxConnectionStatus.PICK_INSTALLATION -> "Pick Curbox build"
        CurboxConnectionStatus.NOT_INSTALLED -> "Curbox not installed"
        else -> "Curbox offline"
    }
    val liveSummaries = remember(state.settings, state.hasApiKey, curboxLive) {
        mapOf(
            SettingsRoute.APPEARANCE to "${state.settings.themeConfig.baseMode.label} • ${state.settings.themeConfig.pageTransitionStyle.label}",
            SettingsRoute.INTEGRATIONS to "$curboxLive • Camera & Alerts",
            SettingsRoute.GEMINI to "${if (state.hasApiKey) "Key saved" else "No key"} • ${state.settings.proofStrictness.label} • ${state.settings.economyMode.label}",
            SettingsRoute.TASKS to "AI refine ${if (state.settings.voiceAiRefineEnabled) "ON" else "OFF"} • Tasks.org ${if (state.settings.tasksOrgSyncEnabled) "ON" else "OFF"}",
            SettingsRoute.BACKUP to "Non-secret JSON schema v1",
            SettingsRoute.DEVELOPER to "${state.settings.enabledModules.size} modules enabled • Roadmap",
        )
    }

    val filteredRoutes = remember(selectedCategory) {
        SettingsRoute.entries.filter {
            selectedCategory == SettingsCategory.ALL || it.category == selectedCategory
        }
    }
    val searchHits = remember(searchQuery, selectedCategory) {
        if (searchQuery.isBlank()) emptyList()
        else SettingsSearchIndex.filter(searchQuery, selectedCategory)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = tokens.screenHorizontalPadding, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineMedium)

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("Search theme, Curbox, Gemini, backup...") },
            singleLine = true,
            shape = CircleShape,
            leadingIcon = {
                HabitatMorphIcon(
                    idleIcon = Icons.Outlined.Search,
                    contentDescription = null,
                    passiveKey = searchQuery.isNotEmpty(),
                    motionKind = IconMotionKind.LENS_CLICK,
                    iconSize = 20.dp,
                )
            },
            trailingIcon = if (searchQuery.isNotEmpty()) {
                {
                    HabitatIconButton(
                        onClick = { onSearchChange("") },
                        idleIcon = Icons.Outlined.Close,
                        contentDescription = "Clear search",
                        motionKind = IconMotionKind.SPRING_POP,
                    )
                }
            } else null,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_search_input"),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SettingsCategory.entries.forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { onCategorySelect(cat) },
                    modifier = Modifier.testTag("settings_cat_${cat.name.lowercase()}"),
                    label = { Text(cat.label) },
                )
            }
        }

        if (searchQuery.isNotBlank()) {
            if (searchHits.isEmpty()) {
                Text(
                    text = "No matching settings for \"$searchQuery\".",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            } else {
                searchHits.forEach { hit ->
                    SettingsIndexRow(
                        title = hit.label,
                        subtitle = hit.route.title,
                        icon = hit.route.icon,
                        highlighted = selectedRouteForTablet == hit.route,
                        testTag = "settings_search_hit_${hit.route.name.lowercase()}",
                        onClick = { onOpenRoute(hit.route) },
                    )
                }
            }
        } else {
            filteredRoutes.forEach { route ->
                SettingsIndexRow(
                    title = route.title,
                    subtitle = liveSummaries[route].orEmpty(),
                    icon = route.icon,
                    highlighted = selectedRouteForTablet == route,
                    testTag = "settings_row_${route.name.lowercase()}",
                    onClick = { onOpenRoute(route) },
                )
            }
        }

        Spacer(Modifier.height(104.dp))
    }
}

@Composable
private fun SettingsIndexRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    highlighted: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    val tokens = LocalHabitatDesignTokens.current
    Surface(
        shape = RoundedCornerShape(tokens.cardCornerRadius),
        color = if (highlighted) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(tokens.cardCornerRadius))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HabitatLeadingIconBadge(
                icon = icon,
                tint = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSecondaryContainer,
                containerColor = if (highlighted) MaterialTheme.colorScheme.surfaceContainerLowest else MaterialTheme.colorScheme.secondaryContainer,
                active = highlighted,
                motionKind = IconMotionKind.SPRING_POP,
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            HabitatMorphIcon(
                idleIcon = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                active = highlighted,
                motionKind = IconMotionKind.ARROW_NUDGE,
                tint = if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
