package com.habitat.companion.v4

import com.habitat.companion.v4.core.domain.model.TasksConflictWinner
import com.habitat.companion.v4.core.domain.module.HabitatModuleManifest
import com.habitat.companion.v4.core.domain.tasks.TaskDedupeEngine
import com.habitat.companion.v4.core.domain.tasks.TasksOrgImportedTask
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IntegrationManifestAndTasksDedupeTest {

    @Test
    fun manifestSeparatesLiveAndUpcomingModulesHonestly() {
        assertEquals(3, HabitatModuleManifest.liveEntries().size)
        assertEquals(4, HabitatModuleManifest.upcomingEntries().size)
        assertEquals(7, HabitatModuleManifest.count())
        assertEquals(null, HabitatModuleManifest.byId("tasks_org"))
        assertEquals("Curbox", HabitatModuleManifest.byId("curbox")?.title)
        assertTrue(HabitatModuleManifest.byId("kvaesitso") != null)
        assertTrue(HabitatModuleManifest.byId("ankidroid")!!.honestyNote!!.contains("READ_WRITE_DATABASE"))
    }

    @Test
    fun compositeKeyDedupeAndConflictResolutionWorkDeterministically() {
        val keyA = TaskDedupeEngine.compositeKey("tasks.org", "Main", "Inbox", "42")
        val keyB = TaskDedupeEngine.compositeKey("TASKS.ORG", "main", "inbox", "42")
        assertEquals(keyA, keyB)

        val incoming = listOf(
            TasksOrgImportedTask(remoteId = "r1", title = "Existing Remote"),
            TasksOrgImportedTask(remoteId = "r2", title = "Circuits Lab"),
            TasksOrgImportedTask(remoteId = "r3", title = "Brand New"),
        )
        val preview = TaskDedupeEngine.previewDuplicates(
            incoming = incoming,
            existingRemoteIds = setOf("r1"),
            existingLowerTitles = setOf("circuits lab"),
        )
        assertEquals(3, preview.totalIncoming)
        assertEquals(2, preview.duplicateCount)
        assertEquals(1, preview.newCount)

        assertTrue(TaskDedupeEngine.shouldIncomingWin(TasksConflictWinner.TASKS_ORG, 999L, 1L))
        assertFalse(TaskDedupeEngine.shouldIncomingWin(TasksConflictWinner.HABITAT, 1L, 999L))
        assertTrue(TaskDedupeEngine.shouldIncomingWin(TasksConflictWinner.NEWER_TIMESTAMP, 100L, 200L))
        assertFalse(TaskDedupeEngine.shouldIncomingWin(TasksConflictWinner.NEWER_TIMESTAMP, 200L, 100L))
    }
}
