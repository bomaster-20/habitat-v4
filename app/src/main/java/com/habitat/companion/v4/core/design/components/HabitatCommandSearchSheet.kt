package com.habitat.companion.v4.core.design.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.motion.HabitatIconButton
import com.habitat.companion.v4.core.design.motion.HabitatMorphIcon
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.domain.calendar.CalendarEventInstance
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
 * Overhauled Global Command Search (Slice 4.5):
 * - Sleek 52dp elevated rounded-pill search bar, auto-focus keyboard + IME Search
 * - Integrated filter icon button opening inline chips (All/Settings/Tasks/Events/Guarded/Free/Needs Setup)
 * - Grouped result headers, leading HabitatMorphIcon, accurate badges (ZERO generic "Action"!)
 * - Removed deleted Proofs tab route -> routes Proof Log to Settings -> Data & Proof Log.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitatCommandSearchSheet(
    enabledModules: Set<ModuleId>,
    tasks: List<TaskItem> = emptyList(),
    events: List<CalendarEventInstance> = emptyList(),
    proofs: List<ProofRecord> = emptyList(),
    onNavigateTab: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val tokens = LocalHabitatDesignTokens.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val focusRequester = remember { FocusRequester() }
    var query by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(SearchFrictionFilter.ALL) }
    var filtersExpanded by remember { mutableStateOf(false) }
    val recentSearches = remember { mutableStateListOf("Focus Dial", "Tasks.org", "Calendar", "Proof Log") }

    LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }

    val index = remember(enabledModules, tasks, events, proofs) {
        buildSearchIndex(tasks, events, proofs)
    }
    val filtered = remember(query, activeFilter, index) {
        val base = HabitatSearchEngine.filterAndRank(index, query, activeFilter, limit = 50)
        if (query.isBlank() && activeFilter == SearchFrictionFilter.ALL) base.filter { it.kind == SearchResultKind.ACTION }.take(4) else base
    }
    val grouped = remember(filtered) { HabitatSearchEngine.groupResults(filtered) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surfaceContainerLow,
        contentColor = cs.onSurface,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp).imePadding().padding(horizontal = 16.dp).padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Sleek 52dp elevated rounded-pill search bar
            Surface(
                shape = CircleShape,
                color = cs.surfaceContainerHigh,
                border = BorderStroke(tokens.hairlineWidth, cs.outlineVariant.copy(alpha = 0.7f)),
                tonalElevation = 3.dp,
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("command_search_pill"),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HabitatMorphIcon(idleIcon = Icons.Outlined.Search, contentDescription = null, tint = cs.primary, iconSize = 20.dp)
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = cs.onSurface),
                        cursorBrush = SolidColor(cs.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = {
                            filtered.firstOrNull()?.let { hit ->
                                if (query.isNotBlank() && query !in recentSearches) recentSearches.add(0, query.trim().take(24))
                                if (hit.routeHint.isNotBlank()) onNavigateTab(hit.routeHint)
                                onDismiss()
                            }
                        }),
                        decorationBox = { inner ->
                            if (query.isEmpty()) Text("Search tasks, events, rules, settings...", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            inner()
                        },
                        modifier = Modifier.weight(1f).focusRequester(focusRequester).testTag("command_search_input"),
                    )
                    if (query.isNotEmpty()) {
                        HabitatIconButton(onClick = { query = "" }, idleIcon = Icons.Outlined.Close, contentDescription = "Clear search", motionKind = IconMotionKind.SPRING_POP, modifier = Modifier.testTag("command_search_clear"))
                    }
                    HabitatIconButton(
                        onClick = { filtersExpanded = !filtersExpanded },
                        idleIcon = Icons.Outlined.Tune,
                        contentDescription = "Toggle search filters",
                        tint = if (filtersExpanded || activeFilter != SearchFrictionFilter.ALL) cs.primary else cs.onSurfaceVariant,
                        motionKind = IconMotionKind.SPRING_POP,
                        modifier = Modifier.testTag("command_search_filter_btn"),
                    )
                }
            }

            AnimatedVisibility(visible = filtersExpanded || activeFilter != SearchFrictionFilter.ALL) {
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SearchFrictionFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = activeFilter == filter,
                            onClick = { activeFilter = filter },
                            label = { Text(filter.label, maxLines = 1, softWrap = false) },
                            modifier = Modifier.testTag("search_filter_${filter.name.lowercase()}"),
                        )
                    }
                }
            }

            if (query.isBlank() && activeFilter == SearchFrictionFilter.ALL) {
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    recentSearches.take(4).forEach { chip ->
                        Surface(
                            shape = CircleShape,
                            color = cs.surfaceContainerHighest.copy(alpha = 0.7f),
                            modifier = Modifier.clip(CircleShape).clickable { query = chip },
                        ) {
                            Text(chip, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, maxLines = 1, softWrap = false, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                        }
                    }
                }
            } else if (activeFilter != SearchFrictionFilter.ALL) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("${filtered.size} shown · ${activeFilter.label}", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    Surface(shape = CircleShape, color = cs.primaryContainer, modifier = Modifier.clip(CircleShape).clickable { activeFilter = SearchFrictionFilter.ALL }) {
                        Text("Show All", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = cs.onPrimaryContainer, maxLines = 1, softWrap = false, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                    }
                }
            }

            LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                grouped.forEach { (groupTitle, itemsInGroup) ->
                    item(key = "grp_$groupTitle", contentType = "group_header") {
                        Text(groupTitle.uppercase(), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = cs.primary, modifier = Modifier.padding(top = 8.dp, bottom = 2.dp))
                    }
                    items(itemsInGroup, key = { it.id }, contentType = { it.kind.name }) { entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (query.isNotBlank() && query !in recentSearches) recentSearches.add(0, query.trim().take(24))
                                    if (entry.routeHint.isNotBlank()) onNavigateTab(entry.routeHint)
                                    onDismiss()
                                }
                                .padding(vertical = 10.dp, horizontal = 4.dp)
                                .testTag("cmd_${entry.id}"),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            HabitatMorphIcon(
                                idleIcon = when (entry.kind) {
                                    SearchResultKind.ACTION -> Icons.Outlined.Bolt
                                    SearchResultKind.NAVIGATE -> Icons.Outlined.Home
                                    SearchResultKind.TASK -> Icons.Outlined.CheckCircle
                                    SearchResultKind.EVENT -> Icons.Outlined.CalendarMonth
                                    SearchResultKind.SETTING -> Icons.Outlined.Settings
                                    SearchResultKind.FRICTION_RULE -> Icons.Outlined.Shield
                                    SearchResultKind.MODULE -> Icons.Outlined.Extension
                                    SearchResultKind.PROOF -> Icons.Outlined.History
                                },
                                contentDescription = null,
                                tint = if (entry.isGuarded) cs.tertiary else cs.primary,
                                iconSize = 18.dp,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(entry.subtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Surface(shape = CircleShape, color = if (entry.isGuarded) cs.tertiaryContainer else cs.secondaryContainer) {
                                Text(entry.kind.label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = if (entry.isGuarded) cs.onTertiaryContainer else cs.onSecondaryContainer, maxLines = 1, softWrap = false, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                            }
                        }
                        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.45f))
                    }
                }
                if (filtered.isEmpty()) {
                    item(key = "empty", contentType = "empty") {
                        Text("No matches for \"$query\".", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, modifier = Modifier.padding(vertical = 20.dp))
                    }
                }
            }
        }
    }
}

private fun buildSearchIndex(tasks: List<TaskItem>, events: List<CalendarEventInstance>, proofs: List<ProofRecord>): List<HabitatSearchItem> = buildList {
    add(HabitatSearchItem("act_focus", SearchResultKind.ACTION, "Start Focus Dial", "180° dial lock-in with Curbox Option C", listOf("lock", "timer", "pomodoro"), routeHint = "focus_dial"))
    add(HabitatSearchItem("act_proof", SearchResultKind.ACTION, "Snap Proof", "Floating CameraX live AI verification", listOf("photo", "camera", "gemini"), routeHint = "proof_floating"))
    add(HabitatSearchItem("act_wizard", SearchResultKind.ACTION, "Setup Wizard", "Guided permissions & integration link", listOf("onboard", "permissions"), routeHint = "setup_wizard"))
    add(HabitatSearchItem("act_proof_log", SearchResultKind.ACTION, "Open Proof Log", "Full verification history in Settings", listOf("vault", "history", "log"), routeHint = "settings_proof_log"))
    add(HabitatSearchItem("tab_home", SearchResultKind.NAVIGATE, "Home", "Bum Time Bank, focus status & Frog task", listOf("bank", "today"), routeHint = "home"))
    add(HabitatSearchItem("tab_tasks", SearchResultKind.NAVIGATE, "Tasks", "Today, Overdue, subtasks & Tasks.org", listOf("todo", "dump"), routeHint = "tasks"))
    add(HabitatSearchItem("tab_calendar", SearchResultKind.NAVIGATE, "Calendar", "Agenda, Day, Week, Month & device sync", listOf("events", "schedule", "exams", "labs"), routeHint = "calendar"))
    add(HabitatSearchItem("tab_settings", SearchResultKind.NAVIGATE, "Settings", "Customization Studio, Integrations & Proof Log", listOf("theme", "studio", "gear"), routeHint = "settings"))

    SettingSpecRegistry.all.forEach { spec ->
        add(HabitatSearchItem("set_${spec.key}", SearchResultKind.SETTING, spec.title, "${spec.section.label} · ${spec.summary}", spec.searchKeywords + spec.section.label, isGuarded = spec.frictionRuleId != null, routeHint = "settings"))
    }
    FrictionRuleRegistry.allRules.forEach { rule ->
        add(HabitatSearchItem("rule_${rule.id}", SearchResultKind.FRICTION_RULE, rule.title, "${rule.countdownSeconds}s guard · ${rule.rationale}", listOf("friction", "guard", "30s", rule.id), isGuarded = true, routeHint = "settings"))
    }
    HabitatModuleManifest.entries.forEach { mod ->
        add(HabitatSearchItem("mod_${mod.id}", SearchResultKind.MODULE, mod.title, "${mod.availability.badge} · ${mod.subtitle}", listOf(mod.availability.badge, mod.id), needsSetup = mod.availability.badge == "LIVE", routeHint = "settings_integrations"))
    }
    tasks.take(60).forEach { task ->
        add(HabitatSearchItem("task_${task.id}", SearchResultKind.TASK, task.title, "${task.sourceList} · ${task.category}", task.tags + listOf(task.sourceList, task.category), isGuarded = task.aiProofRequired, routeHint = "tasks"))
    }
    events.take(40).forEach { ev ->
        add(HabitatSearchItem("ev_${ev.instanceKey}", SearchResultKind.EVENT, ev.title, ev.calendarName.ifBlank { "Calendar event" }, listOf(ev.calendarName, ev.location), routeHint = "calendar"))
    }
    proofs.take(30).forEach { proof ->
        add(HabitatSearchItem("proof_${proof.id}", SearchResultKind.PROOF, proof.taskTitle.ifBlank { "Quick Proof" }, "${proof.status.label} · +${proof.awardedMinutes}m", listOf(proof.category, proof.status.label), routeHint = "settings_proof_log"))
    }
}
