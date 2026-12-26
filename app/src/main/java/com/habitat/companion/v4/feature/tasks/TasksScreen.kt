package com.habitat.companion.v4.feature.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habitat.companion.v4.core.design.components.HabitatEmptyStateCard
import com.habitat.companion.v4.core.design.motion.CelebrationBurstOverlay
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.proof.ProofTier

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TasksScreen(
    viewModel: TasksViewModel,
    onVerifyWithProof: (title: String, tier: ProofTier) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val tokens = LocalHabitatDesignTokens.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.feedbackMessage, state.undoCandidate?.id) {
        val message = state.feedbackMessage ?: return@LaunchedEffect
        val actionLabel = if (state.undoCandidate != null) "Undo" else null
        val result = snackbarHostState.showSnackbar(
            message = message,
            actionLabel = actionLabel,
            duration = if (actionLabel != null) SnackbarDuration.Long else SnackbarDuration.Short,
        )
        if (result == SnackbarResult.ActionPerformed) viewModel.undoDelete()
        else if (actionLabel != null) viewModel.clearUndoCandidate()
        viewModel.clearFeedback()
    }

    Box(modifier = modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isTablet = maxWidth >= 840.dp
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = tokens.screenHorizontalPadding),
                verticalArrangement = Arrangement.spacedBy(tokens.sectionGap),
            ) {
                item(key = "header") {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Tasks", style = MaterialTheme.typography.headlineMedium)
                        AssistChip(
                            onClick = {},
                            modifier = Modifier.testTag("tasks_sync_status_pill"),
                            label = {
                                Text(
                                    state.syncStatus.label,
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                )
                            },
                        )
                    }
                }
                item(key = "dump_bar") {
                    TaskDumpBar(
                        draft = state.dumpDraft,
                        parsed = state.parsedPreview,
                        voiceAiRefineEnabled = state.settings.voiceAiRefineEnabled,
                        refiningWithAi = state.refiningWithAi,
                        onDraftChange = viewModel::onDumpDraftChanged,
                        onVoiceTranscript = viewModel::onVoiceTranscriptReceived,
                        onSaveDump = viewModel::saveDump,
                        onRefineWithAi = viewModel::refineDumpWithGemini,
                        onReportMessage = viewModel::reportMessage,
                    )
                }
                item(key = "search_filters") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = state.searchQuery,
                            onValueChange = viewModel::onSearchQueryChanged,
                            placeholder = { Text("Search tasks, #tags, categories...") },
                            singleLine = true,
                            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(20.dp)) },
                            trailingIcon = if (state.searchQuery.isNotEmpty()) {
                                {
                                    IconButton(onClick = { viewModel.onSearchQueryChanged("") }) {
                                        Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                                    }
                                }
                            } else null,
                            modifier = Modifier.fillMaxWidth().testTag("tasks_search_input"),
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TaskFilter.entries.forEach { filter ->
                                FilterChip(
                                    selected = state.activeFilter == filter,
                                    onClick = { viewModel.onFilterSelected(filter) },
                                    modifier = Modifier.testTag("tasks_filter_${filter.name.lowercase()}"),
                                    label = { Text(filter.label) },
                                )
                            }
                        }
                    }
                }

                if (state.filteredTasks.isEmpty()) {
                    item(key = "empty") {
                        HabitatEmptyStateCard(
                            icon = Icons.Outlined.CheckBox,
                            badge = "LOCAL-FIRST • ROOM V4",
                            title = if (state.activeFilter == TaskFilter.DONE) "Nothing completed yet" else "No tasks in this view",
                            description = "Type or tap the mic above to dump tasks and subtasks. Works completely offline with habitat.db.",
                            detailLines = listOf(
                                "Try: \"NEU205 Ch 3 tomorrow 5pm high priority: read notes, Anki\"",
                                "Complete any task to morph into \"Verify with Proof (+Xm)\".",
                            ),
                        )
                    }
                } else if (isTablet) {
                    val rows = state.filteredTasks.chunked(2)
                    items(items = rows, key = { row -> row.joinToString("_") { it.id } }) { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(tokens.sectionGap),
                            verticalAlignment = Alignment.Top,
                        ) {
                            pair.forEach { task ->
                                TaskCard(
                                    task = task,
                                    settings = state.settings,
                                    expanded = task.id in state.expandedTaskIds,
                                    onToggleExpand = { viewModel.toggleExpanded(task.id) },
                                    onToggleTaskDone = { viewModel.toggleTaskDone(task) },
                                    onToggleSubtask = viewModel::toggleSubtask,
                                    onAddSubtask = { viewModel.addSubtask(task.id, it) },
                                    onDeleteSubtask = viewModel::deleteSubtask,
                                    onEdit = { viewModel.openEditDialog(task) },
                                    onVerifyWithProof = onVerifyWithProof,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                } else {
                    items(items = state.filteredTasks, key = { it.id }) { task ->
                        TaskCard(
                            task = task,
                            settings = state.settings,
                            expanded = task.id in state.expandedTaskIds,
                            onToggleExpand = { viewModel.toggleExpanded(task.id) },
                            onToggleTaskDone = { viewModel.toggleTaskDone(task) },
                            onToggleSubtask = viewModel::toggleSubtask,
                            onAddSubtask = { viewModel.addSubtask(task.id, it) },
                            onDeleteSubtask = viewModel::deleteSubtask,
                            onEdit = { viewModel.openEditDialog(task) },
                            onVerifyWithProof = onVerifyWithProof,
                        )
                    }
                }
                item(key = "bottom_spacer") { Spacer(Modifier.height(104.dp)) }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 96.dp),
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
            )
        }

        CelebrationBurstOverlay(
            triggerId = state.celebrationTrigger,
            style = state.settings.themeConfig.celebrationStyle,
            onFinished = viewModel::clearCelebration,
        )

        state.editingTask?.let { editing ->
            TaskEditDialog(
                task = editing,
                tasksOrgSyncEnabled = state.settings.tasksOrgSyncEnabled,
                onSave = { title, notes, category, prio ->
                    viewModel.updateTaskDetails(editing.id, title, notes, category, prio)
                },
                onDelete = { viewModel.deleteTask(editing.id) },
                onSyncNow = { viewModel.syncTaskNow(editing.id) },
                onDismiss = viewModel::dismissEditDialog,
            )
        }
    }
}
