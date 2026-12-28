package com.habitat.companion.v4.feature.tasks

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habitat.companion.v4.core.design.components.HabitatEmptyStateCard
import com.habitat.companion.v4.core.design.components.LocalHabitatUndo
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphButton
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphFab
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphIconButton
import com.habitat.companion.v4.core.design.motion.CelebrationBurstOverlay
import com.habitat.companion.v4.core.design.motion.HabitatActionId
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.domain.copy.PersonalityCopy
import com.habitat.companion.v4.core.domain.tasks.TaskItem
import com.habitat.companion.v4.core.domain.vibes.PlayfulVibesCatalog
import com.habitat.companion.v4.integration.speech.HabitatSpeechController

/**
 * Tasks tab (Slice 4.5): ZERO big page header (starts cleanly under transparent floating chrome),
 * amber Overdue (N) section at top of Today, balanced empty state with quick actions, and pull-to-refresh.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksScreen(
    viewModel: TasksViewModel,
    speechController: HabitatSpeechController,
    onOpenFocusDial: () -> Unit,
    onOpenProofCamera: (TaskItem) -> Unit,
    onScheduleTask: ((TaskItem) -> Unit)? = null,
    todayAgendaSlot: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val tokens = LocalHabitatDesignTokens.current
    val cs = MaterialTheme.colorScheme
    val copy = remember(state.settings.personality) { PersonalityCopy.forTone(state.settings.personality) }
    val undoHost = LocalHabitatUndo.current
    var voiceYapOpen by remember { mutableStateOf(false) }
    val chromeCommand = com.habitat.companion.v4.core.design.components.LocalHabitatChromeCommand.current
    LaunchedEffect(chromeCommand.seq) {
        if (chromeCommand.seq > 0) {
            when (chromeCommand.action) {
                com.habitat.companion.v4.core.domain.model.TabGestureAction.VOICE_YAP -> voiceYapOpen = true
                com.habitat.companion.v4.core.domain.model.TabGestureAction.JUMP_TO_FROG -> {
                    viewModel.onFilterSelected(TaskFilter.TODAY)
                    state.filteredTasks.firstOrNull { it.isFrog }?.let(viewModel::openTaskDetail)
                }
                else -> Unit
            }
        }
    }

    LaunchedEffect(state.feedbackMessage, state.undoCandidate?.id) {
        val msg = state.feedbackMessage ?: return@LaunchedEffect
        val candidate = state.undoCandidate
        if (candidate != null) {
            val token = com.habitat.companion.v4.core.domain.mvi.UndoToken(
                id = "del_${candidate.id}",
                expiresAtElapsedMs = android.os.SystemClock.elapsedRealtime() + 4_000L,
                onUndo = { viewModel.undoDelete() },
            )
            undoHost?.showAction(msg, token.label, {
                token.tryConsume(android.os.SystemClock.elapsedRealtime())
            })
        } else {
            undoHost?.showMessage(msg)
        }
        viewModel.clearFeedback()
    }

    val renderTaskRow: @Composable (TaskItem) -> Unit = { task ->
        SwipeableTaskRow(
            task = task,
            onOpenDetail = { viewModel.openTaskDetail(task) },
            onToggleTaskDone = { viewModel.toggleTaskDone(task) },
            onSnoozeTomorrow = { viewModel.snoozeToTomorrow(task) },
            onToggleSubtask = { subId ->
                val nextDone = task.subtasks.firstOrNull { it.id == subId }?.isDone?.not() ?: true
                viewModel.toggleSubtask(subId, nextDone)
            },
            onOpenProofCamera = { onOpenProofCamera(task) },
            onScheduleTask = onScheduleTask?.let { fn -> { fn(task) } },
            collapseDelayMs = state.settings.themeConfig.taskCollapseDelayMs,
            celebrationMode = state.settings.themeConfig.taskCelebrationMode,
        )
    }

    Box(modifier = modifier.fillMaxSize().statusBarsPadding(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.fillMaxSize().widthIn(max = 920.dp).padding(top = 50.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = tokens.screenHorizontalPadding, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TaskFilter.entries.forEach { f ->
                        val label = when (f) {
                            TaskFilter.TODAY -> "Today · ${state.todayCount}"
                            TaskFilter.UPCOMING -> "Upcoming · ${state.upcomingCount}"
                            TaskFilter.ANYTIME -> "Anytime"
                            TaskFilter.DONE -> "Done"
                        }
                        TaskFilterPill(label, state.activeFilter == f, { viewModel.onFilterSelected(f) }, "tasks_tab_${f.name.lowercase()}")
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HabitatMorphIconButton(actionId = HabitatActionId.VOICE_YAP, onClick = { voiceYapOpen = true }, contentDescription = "Voice Yap", modifier = Modifier.testTag("tasks_yap_btn"))
                    HabitatMorphIconButton(actionId = HabitatActionId.IMPORT_TASKS, onClick = viewModel::openImportSheet, contentDescription = "Import Tasks.org", modifier = Modifier.testTag("tasks_import_btn"))
                    HabitatMorphIconButton(actionId = HabitatActionId.SEARCH_OPEN, onClick = viewModel::toggleSearchOpen, contentDescription = "Search tasks")
                }
            }

            if (state.searchOpen) {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = viewModel::onSearchQueryChanged,
                    placeholder = { Text("Search tasks, categories, #tags...") },
                    singleLine = true,
                    trailingIcon = {
                        HabitatMorphIconButton(actionId = HabitatActionId.CLOSE_SHEET, onClick = viewModel::toggleSearchOpen, contentDescription = "Close search")
                    },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = tokens.screenHorizontalPadding).padding(bottom = 8.dp),
                )
            }

            if (state.availableLists.size > 2) {
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = tokens.screenHorizontalPadding),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    state.availableLists.forEach { listName ->
                        TaskFilterPill(listName, state.selectedList == listName, { viewModel.onListSelected(listName) }, "tasks_list_$listName")
                    }
                }
            }

            PullToRefreshBox(
                isRefreshing = state.importing,
                onRefresh = viewModel::pullLiveFromTasksOrg,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(top = 6.dp),
                    contentPadding = PaddingValues(start = tokens.screenHorizontalPadding, end = tokens.screenHorizontalPadding, bottom = 128.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (todayAgendaSlot != null && state.activeFilter == TaskFilter.TODAY) {
                        item(key = "today_agenda_slot", contentType = "agenda") { todayAgendaSlot() }
                    }
                    if (state.filteredTasks.isEmpty()) {
                        item(key = "tasks_empty", contentType = "empty") {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                HabitatEmptyStateCard(
                                    icon = Icons.Outlined.CheckCircle,
                                    badge = "TASKS • ${state.activeFilter.name}",
                                    title = if (state.activeFilter == TaskFilter.DONE) "No completed tasks" else copy.emptyTasksHeadline,
                                    description = PlayfulVibesCatalog.emptyBoardQuip(state.allTasks.size + state.activeFilter.ordinal, state.settings.themeConfig.playfulVibesEnabled),
                                )
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    HabitatMorphButton(actionId = HabitatActionId.VOICE_YAP, outlined = true, onClick = { voiceYapOpen = true }, modifier = Modifier.weight(1f)) { Text("Voice Yap", maxLines = 1, softWrap = false) }
                                    HabitatMorphButton(actionId = HabitatActionId.ADD_TASK, onClick = viewModel::openDumpSheet, modifier = Modifier.weight(1f)) { Text("New Task", maxLines = 1, softWrap = false) }
                                    HabitatMorphButton(actionId = HabitatActionId.IMPORT_TASKS, tonal = true, onClick = viewModel::openImportSheet, modifier = Modifier.weight(1f)) { Text("Import", maxLines = 1, softWrap = false) }
                                }
                            }
                        }
                    } else if (state.activeFilter == TaskFilter.TODAY && state.overdueTasks.isNotEmpty()) {
                        item(key = "overdue_header", contentType = "section_header") {
                            Text(
                                text = "Overdue (${state.overdueTasks.size})",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = cs.tertiary,
                                modifier = Modifier.padding(top = 4.dp).testTag("tasks_overdue_header"),
                            )
                        }
                        items(state.overdueTasks, key = { "ov_${it.id}" }, contentType = { "task" }) { task -> renderTaskRow(task) }
                        if (state.dueTodayTasks.isNotEmpty()) {
                            item(key = "due_today_header", contentType = "section_header") {
                                Text(
                                    text = "Due Today (${state.dueTodayTasks.size})",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = cs.primary,
                                    modifier = Modifier.padding(top = 8.dp),
                                )
                            }
                            items(state.dueTodayTasks, key = { it.id }, contentType = { if (it.isFrog) "frog" else "task" }) { task -> renderTaskRow(task) }
                        }
                    } else {
                        items(state.filteredTasks, key = { it.id }, contentType = { if (it.isFrog) "frog" else "task" }) { task -> renderTaskRow(task) }
                    }
                }
            }
        }

        HabitatMorphFab(
            actionId = HabitatActionId.ADD_TASK,
            onClick = viewModel::openDumpSheet,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 20.dp, bottom = 104.dp).testTag("tasks_fab_dump"),
        )
        CelebrationBurstOverlay(state.celebrationTrigger, state.settings.themeConfig.celebrationStyle, viewModel::clearCelebration, Modifier.fillMaxSize())
    }

    if (state.dumpSheetOpen) {
        TaskDumpSheet(state.dumpDraft, state.parsedPreview, state.refiningWithAi, state.settings.voiceAiRefineEnabled, viewModel::onDumpDraftChanged, { voiceYapOpen = true }, viewModel::refineDumpWithGemini, viewModel::saveDump, viewModel::dismissDumpSheet)
    }
    if (voiceYapOpen) {
        VoiceYapSheet(
            controller = speechController,
            initialLanguage = state.settings.speechLanguageMode,
            initialAutoRestart = state.settings.speechAutoRestart,
            hintText = copy.yapHint,
            onApplyTranscript = { spoken -> viewModel.onVoiceTranscriptReceived(spoken); if (!state.dumpSheetOpen) viewModel.openDumpSheet() },
            onDismiss = { voiceYapOpen = false },
            onApplyBatch = { batch -> viewModel.saveDumpBatch(batch) },
        )
    }
    if (state.importSheetOpen) {
        TasksImportSheet(state.syncReport, state.importPreview, state.importing, viewModel::pullLiveFromTasksOrg, viewModel::previewJsonBackup, { viewModel.confirmJsonImport(true) }, viewModel::refreshTasksOrgProbe, viewModel::dismissImportSheet)
    }
    state.detailTask?.let { t ->
        TaskDetailSheet(
            task = t, onDismiss = viewModel::dismissTaskDetail,
            onStartFocus = { viewModel.dismissTaskDetail(); onOpenFocusDial() },
            onSnapProof = { viewModel.dismissTaskDetail(); onOpenProofCamera(it) },
            onToggleDone = { viewModel.toggleTaskDone(t) }, onSetFrog = { viewModel.setFrog(t) },
            onSetAiProof = { viewModel.setAiProofRequired(t, it) }, onSnoozeTomorrow = { viewModel.snoozeToTomorrow(t) },
            onSaveEdit = { title, notes, cat, prio -> viewModel.updateTaskDetails(t.id, title, notes, cat, prio) },
            onAddSubtask = { viewModel.addSubtask(t.id, it) }, onToggleSubtask = viewModel::toggleSubtask,
            onDeleteSubtask = viewModel::deleteSubtask, onDelete = { viewModel.deleteTask(t.id) },
            onScheduleTask = onScheduleTask?.let { fn -> { task -> viewModel.dismissTaskDetail(); fn(task) } },
        )
    }
}
