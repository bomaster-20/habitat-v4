package com.habitat.companion.v4

import com.habitat.companion.v4.core.domain.tasks.LocalRoomOnly
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class TasksOrgRemovalGuardTest {
    private fun locateAppFile(relPath: String): File {
        val fromApp = File(relPath)
        if (fromApp.exists()) return fromApp
        val fromRoot = File("app/$relPath")
        assertTrue("Expected file at $relPath or app/$relPath", fromRoot.exists())
        return fromRoot
    }

    @Test
    fun manifestDeclaresExactSevenPermissionsWithoutTasksOrgOrQueries() {
        val manifest = locateAppFile("src/main/AndroidManifest.xml").readText()
        val perms = Regex("""<uses-permission[^>]*android:name="([^"]+)"[^>]*/>""")
            .findAll(manifest)
            .map { it.groupValues[1] }
            .toList()

        assertEquals(
            setOf(
                "android.permission.INTERNET",
                "android.permission.POST_NOTIFICATIONS",
                "android.permission.CAMERA",
                "android.permission.RECORD_AUDIO",
                "android.permission.VIBRATE",
                "android.permission.READ_CALENDAR",
                "android.permission.WRITE_CALENDAR",
            ),
            perms.toSet(),
        )
        assertEquals(7, perms.size)
        assertFalse(manifest.contains("READ_TASKS"))
        assertFalse(manifest.contains("WRITE_TASKS"))
        assertFalse(manifest.contains("org.tasks"))
        assertFalse(manifest.contains("org.dmfs.tasks"))
    }

    @Test
    fun gradleAndCatalogExcludePlayServicesAuth() {
        val buildGradle = locateAppFile("build.gradle.kts").readText()
        assertFalse(buildGradle.contains("play-services-auth"))
        val catalog = if (File("../gradle/libs.versions.toml").exists()) {
            File("../gradle/libs.versions.toml").readText()
        } else {
            File("gradle/libs.versions.toml").readText()
        }
        assertFalse(catalog.contains("play-services-auth"))
    }

    @Test
    fun localRoomOnlyAdapterIsSoleTaskSyncSource() {
        assertEquals("local_room_v6", LocalRoomOnly.adapterId)
        assertTrue(LocalRoomOnly.displayLabel.contains("Local Room v6"))
    }
}
