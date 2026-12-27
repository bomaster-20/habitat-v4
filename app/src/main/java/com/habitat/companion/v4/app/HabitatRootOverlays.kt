package com.habitat.companion.v4.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.habitat.companion.v4.core.design.components.FrictionCountdownSheet
import com.habitat.companion.v4.core.design.components.HabitatCommandSearchSheet
import com.habitat.companion.v4.core.domain.calendar.ActivityDaySummary
import com.habitat.companion.v4.core.domain.model.ModuleId
import com.habitat.companion.v4.core.domain.proof.ProofRecord
import com.habitat.companion.v4.core.domain.tasks.TaskItem
import com.habitat.companion.v4.core.domain.time.HabitatClock
import com.habitat.companion.v4.core.design.components.FrictionGateController
import com.habitat.companion.v4.feature.calendar.ActivityHeatmapSheet
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Composable
internal fun HabitatRootOverlays(
    searchOpen: Boolean,
    heatmapOpen: Boolean,
    enabledModules: Set<ModuleId>,
    tasks: List<TaskItem>,
    proofs: List<ProofRecord>,
    earnedTodayMinutes: Int,
    clock: HabitatClock,
    frictionGate: FrictionGateController,
    onNavigateTab: (String) -> Unit,
    onDismissSearch: () -> Unit,
    onDismissHeatmap: () -> Unit,
) {
    if (searchOpen) {
        HabitatCommandSearchSheet(
            enabledModules = enabledModules,
            tasks = tasks,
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
            proofs.filter { it.status.name == "PASS" }.forEach { p ->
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
