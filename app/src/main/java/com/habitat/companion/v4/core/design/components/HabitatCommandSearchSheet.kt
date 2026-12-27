package com.habitat.companion.v4.core.design.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.R
import com.habitat.companion.v4.core.design.motion.HabitatIconButton
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.domain.friction.FrictionRuleRegistry
import com.habitat.companion.v4.core.domain.model.ModuleId
import com.habitat.companion.v4.core.domain.module.HabitatModuleManifest
import com.habitat.companion.v4.core.domain.proof.ProofRecord
import com.habitat.companion.v4.core.domain.search.HabitatSearchEngine
import com.habitat.companion.v4.core.domain.search.HabitatSearchItem
import com.habitat.companion.v4.core.domain.search.SearchFrictionFilter
import com.habitat.companion.v4.core.domain.search.SearchResultKind
import com.habitat.companion.v4.core.domain.settings.SettingSpecRegistry
import com.habitat.companion.v4.core.domain.tasks.TaskItem

/**
 * Upgraded Global Search powered by HabitatSearchEngine across tasks (#tags/notes/lists),
 * SettingSpecRegistry entries, FrictionRuleRegistry rules, HabitatModuleManifest modules,
 * quick actions, and proofs — with All | Guarded (30s) | Free filter chips.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitatCommandSearchSheet(
    enabledModules: Set<ModuleId>,
    tasks: List<TaskItem> = emptyList(),
    proofs: List<ProofRecord> = emptyList(),
    onNavigateTab: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    var frictionFilter by remember { mutableStateOf(SearchFrictionFilter.ALL) }

    val index = remember(enabledModules, tasks, proofs) {
        buildList {
            add(HabitatSearchItem("tab_home", SearchResultKind.ACTION, "Home", "Bum Time Bank, focus status & frog task", listOf("bank", "today"), false, "home"))
            add(HabitatSearchItem("tab_tasks", SearchResultKind.ACTION, "Tasks", "Today, upcoming, subtasks & Tasks.org", listOf("todo", "dump"), false, "tasks"))
            add(HabitatSearchItem("tab_calendar", SearchResultKind.ACTION, "Calendar", "Agenda, Day, Week, Month & R/W device sync", listOf("events", "schedule", "exams", "labs"), false, "calendar"))
            add(HabitatSearchItem("tab_proofs", SearchResultKind.ACTION, "Proofs", "CameraX Vault, verdicts & Wrapped", listOf("camera", "vault"), false, "proofs"))
            add(HabitatSearchItem("tab_ledger", SearchResultKind.ACTION, "Ledger", "Earned, spent, expired & verified history", listOf("history", "timebank"), false, "ledger"))
            add(HabitatSearchItem("act_focus", SearchResultKind.ACTION, "Start Focus Dial", "180° dial lock-in with Curbox Option C", listOf("lock", "timer", "pomodoro"), false, "focus_dial"))
            add(HabitatSearchItem("act_proof", SearchResultKind.ACTION, "Snap Proof", "CameraX live AI verification", listOf("photo", "gemini"), false, "proof_submit"))
            add(HabitatSearchItem("act_wizard", SearchResultKind.ACTION, "Setup Wizard", "Guided permissions & integration link", listOf("onboard", "permissions"), false, "setup_wizard"))
            add(HabitatSearchItem("tab_settings", SearchResultKind.ACTION, "Settings", "Theme Studio, Modules, Rules & Backup", listOf("theme", "studio", "gear"), false, "settings"))

            SettingSpecRegistry.all.forEach { spec ->
                add(
                    HabitatSearchItem(
                        id = "set_${spec.key}",
                        kind = SearchResultKind.SETTING,
                        title = spec.title,
                        subtitle = "${spec.section.label} · ${spec.summary}",
                        keywords = spec.searchKeywords + spec.section.label,
                        isGuarded = spec.frictionRuleId != null,
                        routeHint = "settings",
                    ),
                )
            }
            FrictionRuleRegistry.allRules.forEach { rule ->
                add(
                    HabitatSearchItem(
                        id = "rule_${rule.id}",
                        kind = SearchResultKind.FRICTION_RULE,
                        title = rule.title,
                        subtitle = "${rule.countdownSeconds}s guard · ${rule.rationale}",
                        keywords = listOf("friction", "guard", "30s", rule.id),
                        isGuarded = true,
                        routeHint = "settings",
                    ),
                )
            }
            HabitatModuleManifest.entries.forEach { mod ->
                add(
                    HabitatSearchItem(
                        id = "mod_${mod.id}",
                        kind = SearchResultKind.MODULE,
                        title = mod.title,
                        subtitle = "${mod.availability.badge} · ${mod.subtitle}",
                        keywords = listOf(mod.availability.badge, mod.id, mod.targetSliceLabel),
                        isGuarded = false,
                        routeHint = "settings",
                    ),
                )
            }
            tasks.take(60).forEach { task ->
                add(
                    HabitatSearchItem(
                        id = "task_${task.id}",
                        kind = SearchResultKind.TASK,
                        title = task.title,
                        subtitle = "${task.sourceList} · ${task.category}" + if (task.notes.isNotBlank()) " · ${task.notes.take(40)}" else "",
                        keywords = task.tags + listOf(task.sourceList, task.category) + if (task.isFrog) listOf("frog") else emptyList(),
                        isGuarded = task.aiProofRequired,
                        routeHint = "tasks",
                    ),
                )
            }
            proofs.take(40).forEach { proof ->
                add(
                    HabitatSearchItem(
                        id = "proof_${proof.id}",
                        kind = SearchResultKind.PROOF,
                        title = proof.taskTitle,
                        subtitle = "${proof.status.label} · ${proof.category} · +${proof.awardedMinutes}m",
                        keywords = listOf(proof.category, proof.status.label),
                        isGuarded = false,
                        routeHint = "proofs",
                    ),
                )
            }
        }
    }

    val filtered = remember(query, frictionFilter, index) {
        HabitatSearchEngine.filterAndRank(index, query, frictionFilter, limit = 50)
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
                Text("Global Search", style = MaterialTheme.typography.titleLarge)
                HabitatIconButton(
                    onClick = onDismiss,
                    idleIcon = Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.cd_close_sheet),
                    motionKind = IconMotionKind.SPRING_POP,
                )
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth().testTag("command_search_input"),
                placeholder = { Text("Tasks, #tags, settings, 30s rules, modules...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SearchFrictionFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = frictionFilter == filter,
                        onClick = { frictionFilter = filter },
                        label = { Text(filter.label, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.testTag("search_filter_${filter.name.lowercase()}"),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                items(filtered, key = { it.id }, contentType = { it.kind.name }) { entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (entry.routeHint.isNotBlank()) onNavigateTab(entry.routeHint)
                                onDismiss()
                            }
                            .padding(vertical = 10.dp, horizontal = 4.dp)
                            .testTag("cmd_${entry.id}"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(entry.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                if (entry.isGuarded) {
                                    Text("30s", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                                }
                            }
                            Text(entry.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text(entry.kind.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, maxLines = 1)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
                if (filtered.isEmpty()) {
                    item(key = "empty", contentType = "empty") {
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
