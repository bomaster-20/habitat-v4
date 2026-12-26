package com.habitat.companion.v4.integration.curbox

import android.app.Service
import android.content.Intent
import android.os.Binder
import android.os.IBinder
import com.habitat.companion.v4.app.HabitatApplication
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

/**
 * Optional Curbox v6+ companion host service.
 * Returns null from onBind when companionHostEnabled is false so Curbox cleanly declines hosting.
 */
class HabitatCompanionService : Service() {
    private val localBinder = Binder()

    override fun onBind(intent: Intent?): IBinder? {
        if (intent?.action != ACTION_COMPANION) return null
        val app = application as? HabitatApplication ?: return null
        val enabled = runCatching {
            runBlocking { app.container.settingsRepository.settings.first().companionHostEnabled }
        }.getOrDefault(false)
        return if (enabled) localBinder else null
    }

    companion object {
        const val ACTION_COMPANION = "neth.iecal.curbox.api.COMPANION"
    }
}
