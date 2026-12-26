package com.habitat.companion.v4.core.design.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.R
import com.habitat.companion.v4.core.domain.model.ModuleId
import com.habitat.companion.v4.core.domain.model.ModuleRegistry

data class CommandEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: String,
    val action: () -> Unit,
)

/**
 * In-memory Command Search Sheet launched by double-tapping the floating nav pill
 * or tapping the search icon on the tablet rail. Zero fake commands.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitatCommandSearchSheet(
    enabledModules: Set<ModuleId>,
    onNavigateTab: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }

    val entries = remember(enabledModules) {
        buildList {
            add(CommandEntry("tab_today", "Today", "Cockpit, greeting & module status", "Tab") { onNavigateTab("today") })
            add(CommandEntry("tab_focus", "Focus", "Slice 1 Curbox Option C preview", "Tab") { onNavigateTab("focus") })
            add(CommandEntry("tab_tasks", "Tasks", "Slice 2 Gemini & Slice 3 Tasks.org preview", "Tab") { onNavigateTab("tasks") })
            add(CommandEntry("tab_settings", "Settings", "Theme, motion, economy, modules & backup", "Tab") { onNavigateTab("settings") })
            add(CommandEntry("set_theme", "Base Mode & Presets", "SYSTEM / LIGHT / DARK / AMOLED_DARK", "Setting") { onNavigateTab("settings") })
            add(CommandEntry("set_scope", "Color Scope", "Switch between UNIFIED and PER_TAB_ACCENT", "Setting") { onNavigateTab("settings") })
            add(CommandEntry("set_motion", "Motion Scale & Simple Mode", "0x / 0.75x / 1.0x / 1.5x", "Setting") { onNavigateTab("settings") })
            add(CommandEntry("set_backup", "JSON Backup Export / Import", "Allow-listed non-secret settings JSON", "Setting") { onNavigateTab("settings") })
            ModuleRegistry.all.forEach { spec ->
                val stateLabel = if (spec.id in enabledModules) "Enabled" else "Off"
                add(
                    CommandEntry(
                        id = "mod_${spec.id.name}",
                        title = spec.title,
                        subtitle = "${spec.sliceLabel} • $stateLabel",
                        category = "Module",
                        action = { onNavigateTab("settings") },
                    ),
                )
            }
        }
    }

    val filtered = remember(query, entries) {
        val q = query.trim()
        if (q.isEmpty()) entries
        else entries.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.subtitle.contains(q, ignoreCase = true) ||
                it.category.contains(q, ignoreCase = true)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Quick Jump", style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.cd_close_sheet))
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("command_search_input"),
                placeholder = { Text("Filter tabs, settings, modules...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
            )
            Spacer(Modifier.height(12.dp))
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                items(filtered, key = { it.id }) { entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                entry.action()
                                onDismiss()
                            }
                            .padding(vertical = 12.dp, horizontal = 4.dp)
                            .testTag("cmd_${entry.id}"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.title, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                entry.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            entry.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
                if (filtered.isEmpty()) {
                    item {
                        Text(
                            "No matches for \"$query\".",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 20.dp),
                        )
                    }
                }
            }
        }
    }
}
