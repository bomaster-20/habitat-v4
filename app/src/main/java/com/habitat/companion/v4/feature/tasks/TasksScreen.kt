package com.habitat.companion.v4.feature.tasks

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habitat.companion.v4.core.design.components.HabitatEmptyStateCard
import com.habitat.companion.v4.core.design.components.HabitatInlineStatusCluster
import com.habitat.companion.v4.core.design.motion.CelebrationBurstOverlay
import com.habitat.companion.v4.core.design.motion.HabitatIconButton
import com.habitat.companion.v4.core.design.motion.HabitatMorphIcon
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.domain.copy.PersonalityCopy
import com.habitat.companion.v4.core.domain.tasks.TaskItem
import com.habitat.companion.v4.integration.speech.HabitatSpeechController

@Composable
fun TasksScreen(
    viewModel: TasksViewModel,
    speechController: HabitatSpeechController,
    onOpenProofsTab: () -> Unit,
    onOpenFocusDial: () -> Unit,
    onOpenProofCamera: (TaskItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val tokens = LocalHabitatDesignTokens.current
    val copy = remember(state.settings.personality) { PersonalityCopy.forTone(state.settings.personality) }
    val snackbarHostState = remember { SnackbarHostState() }
    var voiceYapOpen by remember { mutableStateOf(false) }

    LaunchedEffect(state.feedbackMessage, state.undoCandidate) {
        val msg = state.feedbackMessage ?: return@LaunchedEffect
        val actionLabel = if (state.undoCandidate != null) "Undo" else null
        val res = snackbarHostState.showSnackbar(msg, actionLabel = actionLabel, duration = SnackbarDuration.Short)
        if (res == SnackbarResult.ActionPerformed && state.undoCandidate != null) viewModel.undoDelete()
        viewModel.clearUndoCandidate()
        viewModel.clearFeedback()
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.fillMaxSize().widthIn(max = 720.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = tokens.screenHorizontalPadding, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Tasks", style = MaterialTheme.typography.headlineMedium)
                    HabitatInlineStatusCluster(showBankPill = false)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HabitatIconButton(
                        onClick = { voiceYapOpen = true },
                        idleIcon = Icons.Outlined.Mic,
                        contentDescription = "Voice Yap Window",
                        motionKind = IconMotionKind.SPRING_POP,
                        modifier = Modifier.testTag("tasks_yap_btn"),
                    )
                    HabitatIconButton(
                        onClick = viewModel::openImportSheet,
                        idleIcon = Icons.Outlined.CloudDownload,
                        contentDescription = "Import from Tasks.org",
                        motionKind = IconMotionKind.SPRING_POP,
                        modifier = Modifier.testTag("tasks_import_btn"),
                    )
                    HabitatIconButton(
                        onClick = viewModel::toggleSearchOpen,
                        idleIcon = Icons.Outlined.Search,
                        contentDescription = "Search tasks",
                        motionKind = IconMotionKind.LENS_CLICK,
                    )
                }
            }

            if (state.searchOpen) {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = viewModel::onSearchQueryChanged,
                    placeholder = { Text("Search tasks, categories, #tags...") },
                    singleLine = true,
                    trailingIcon = {
                        HabitatIconButton(onClick = viewModel::toggleSearchOpen, idleIcon = Icons.Outlined.Close, contentDescription = "Close search", motionKind = IconMotionKind.SPRING_POP)
                    },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = tokens.screenHorizontalPadding).padding(bottom = 8.dp),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = tokens.screenHorizontalPadding),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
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

            if (state.availableLists.size > 2) {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = tokens.screenHorizontalPadding),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    state.availableLists.forEach { listName ->
                        TaskFilterPill(listName, state.selectedList == listName, { viewModel.onListSelected(listName) }, "tasks_list_$listName")
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(top = 8.dp),
                contentPadding = PaddingValues(start = tokens.screenHorizontalPadding, end = tokens.screenHorizontalPadding, bottom = 128.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (state.filteredTasks.isEmpty()) {
                    item(key = "tasks_empty", contentType = "empty") {
                        HabitatEmptyStateCard(
                            icon = Icons.Outlined.CheckCircle,
                            badge = "TASKS • ${state.activeFilter.name}",
                            title = if (state.activeFilter == TaskFilter.DONE) "No completed tasks" else copy.emptyTasksHeadline,
                            description = copy.emptyTasksBody,
                        )
                    }
                } else {
                    items(state.filteredTasks, key = { it.id }, contentType = { if (it.isFrog) "frog" else "task" }) { task ->
                        SwipeableTaskRow(
                            task = task,
                            onOpenDetail = { viewModel.openTaskDetail(task) },
                            onToggleTaskDone = { viewModel.toggleTaskDone(task) },
                            onSnoozeTomorrow = { viewModel.snoozeToTomorrow(task) },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = viewModel::openDumpSheet,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 20.dp, bottom = 104.dp).testTag("tasks_fab_dump"),
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ) {
            HabitatMorphIcon(idleIcon = Icons.Outlined.Add, contentDescription = "Quick dump task", tint = MaterialTheme.colorScheme.onPrimaryContainer, motionKind = IconMotionKind.SPRING_POP)
        }

        SnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 96.dp))

        CelebrationBurstOverlay(
            triggerId = state.celebrationTrigger,
            style = state.settings.themeConfig.celebrationStyle,
            onFinished = viewModel::clearCelebration,
            modifier = Modifier.fillMaxSize(),
        )
    }

    if (state.dumpSheetOpen) {
        TaskDumpSheet(
            draft = state.dumpDraft,
            parsedPreview = state.parsedPreview,
            refiningWithAi = state.refiningWithAi,
            aiEnabled = state.settings.voiceAiRefineEnabled,
            onDraftChange = viewModel::onDumpDraftChanged,
            onOpenVoiceYap = { voiceYapOpen = true },
            onRefineWithAi = viewModel::refineDumpWithGemini,
            onSave = viewModel::saveDump,
            onDismiss = viewModel::dismissDumpSheet,
        )
    }

    if (voiceYapOpen) {
        VoiceYapSheet(
            controller = speechController,
            initialLanguage = state.settings.speechLanguageMode,
            initialAutoRestart = state.settings.speechAutoRestart,
            hintText = copy.yapHint,
            onApplyTranscript = { spoken ->
                viewModel.onVoiceTranscriptReceived(spoken)
                if (!state.dumpSheetOpen) viewModel.openDumpSheet()
            },
            onDismiss = { voiceYapOpen = false },
        )
    }

    if (state.importSheetOpen) {
        TasksImportSheet(
            report = state.syncReport,
            preview = state.importPreview,
            importing = state.importing,
            onPullLive = viewModel::pullLiveFromTasksOrg,
            onJsonLoaded = viewModel::previewJsonBackup,
            onConfirmJsonImport = { viewModel.confirmJsonImport(true) },
            onRefreshProbe = viewModel::refreshTasksOrgProbe,
            onDismiss = viewModel::dismissImportSheet,
        )
    }

    state.detailTask?.let { t ->
        TaskDetailSheet(
            task = t,
            onDismiss = viewModel::dismissTaskDetail,
            onStartFocus = { viewModel.dismissTaskDetail(); onOpenFocusDial() },
            onSnapProof = { viewModel.dismissTaskDetail(); onOpenProofCamera(it) },
            onToggleDone = { viewModel.toggleTaskDone(t) },
            onSetFrog = { viewModel.setFrog(t) },
            onSetAiProof = { viewModel.setAiProofRequired(t, it) },
            onSnoozeTomorrow = { viewModel.snoozeToTomorrow(t) },
            onSaveEdit = { title, notes, cat, prio -> viewModel.updateTaskDetails(t.id, title, notes, cat, prio) },
            onAddSubtask = { viewModel.addSubtask(t.id, it) },
            onToggleSubtask = viewModel::toggleSubtask,
            onDeleteSubtask = viewModel::deleteSubtask,
            onDelete = { viewModel.deleteTask(t.id) },
        )
    }
}
