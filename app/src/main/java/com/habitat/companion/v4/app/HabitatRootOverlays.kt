package com.habitat.companion.v4.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import com.habitat.companion.v4.core.design.components.FrictionCountdownSheet
import com.habitat.companion.v4.core.design.components.FrictionGateController
import com.habitat.companion.v4.core.design.components.HabitatCommandSearchSheet
import com.habitat.companion.v4.core.domain.calendar.ActivityDaySummary
import com.habitat.companion.v4.core.domain.calendar.CalendarEventInstance
import com.habitat.companion.v4.core.domain.model.ModuleId
import com.habitat.companion.v4.core.domain.proof.ProofRecord
import com.habitat.companion.v4.core.domain.proof.ProofStatus
import com.habitat.companion.v4.core.domain.proof.ProofTier
import com.habitat.companion.v4.core.domain.tasks.TaskItem
import com.habitat.companion.v4.core.domain.time.HabitatClock
import com.habitat.companion.v4.feature.calendar.ActivityHeatmapSheet
import com.habitat.companion.v4.feature.proof.ProofBottomDrawer
import com.habitat.companion.v4.feature.proof.ProofViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Composable
internal fun HabitatRootOverlays(
    container: AppContainer,
    searchOpen: Boolean,
    heatmapOpen: Boolean,
    floatingProofOpen: Boolean,
    floatingProofTitle: String?,
    floatingProofTier: ProofTier?,
    enabledModules: Set<ModuleId>,
    tasks: List<TaskItem>,
    events: List<CalendarEventInstance>,
    proofs: List<ProofRecord>,
    earnedTodayMinutes: Int,
    clock: HabitatClock,
    frictionGate: FrictionGateController,
    onNavigateTab: (String) -> Unit,
    onOpenProofLog: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismissSearch: () -> Unit,
    onDismissHeatmap: () -> Unit,
    onDismissFloatingProof: () -> Unit,
) {
    if (floatingProofOpen) {
        val proofVm: ProofViewModel = viewModel(factory = ProofViewModel.factory(container.settingsRepository, container.proofRepository))
        ProofBottomDrawer(
            viewModel = proofVm,
            photoStore = container.proofPhotoStore,
            initialTitle = floatingProofTitle,
            initialTier = floatingProofTier,
            onOpenFullProofLog = onOpenProofLog,
            onOpenSettings = { onDismissFloatingProof(); onOpenSettings() },
            onClose = onDismissFloatingProof,
        )
    }

    if (searchOpen) {
        HabitatCommandSearchSheet(
            enabledModules = enabledModules,
            tasks = tasks,
            events = events,
            proofs = proofs,
            onNavigateTab = onNavigateTab,
            onDismiss = onDismissSearch,
        )
    }

    if (heatmapOpen) {
        val zone = remember { ZoneId.systemDefault() }
        val today = remember(clock) { clock.today(zone) }
        val byDate = remember(tasks, proofs, earnedTodayMinutes, today) {
            val map = mutableMapOf<LocalDate, ActivityDaySummary>()
            tasks.filter { it.status.name == "DONE" }.forEach { t ->
                val d = Instant.ofEpochMilli(t.updatedAtEpochMs).atZone(zone).toLocalDate()
                val cur = map[d] ?: ActivityDaySummary(date = d.toString())
                map[d] = cur.copy(tasksCompleted = cur.tasksCompleted + 1)
            }
            proofs.filter { it.status == ProofStatus.SAVED_PASS }.forEach { p ->
                val d = Instant.ofEpochMilli(p.createdAtEpochMs).atZone(zone).toLocalDate()
                val cur = map[d] ?: ActivityDaySummary(date = d.toString())
                map[d] = cur.copy(proofsPassed = cur.proofsPassed + 1, focusMinutes = cur.focusMinutes + p.awardedMinutes)
            }
            val curToday = map[today] ?: ActivityDaySummary(date = today.toString())
            map[today] = curToday.copy(focusMinutes = maxOf(curToday.focusMinutes, earnedTodayMinutes))
            map
        }
        ActivityHeatmapSheet(today = today, byDate = byDate, onDismiss = onDismissHeatmap)
    }

    FrictionCountdownSheet(controller = frictionGate)
}
