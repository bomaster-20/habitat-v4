package com.habitat.companion.v4.integration.curbox

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.habitat.companion.v4.R
import com.habitat.companion.v4.core.domain.curbox.CurboxTamperAlert

/**
 * Posts optional tamper-watch notifications only when POST_NOTIFICATIONS is explicitly granted.
 * Zero unguarded notify() calls so lint stays clean with zero [MissingPermission] errors.
 */
class CurboxTamperNotifier(context: Context) {
    private val appContext = context.applicationContext

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun notifyAlert(alert: CurboxTamperAlert): Boolean {
        if (!hasNotificationPermission()) return false
        ensureChannel()
        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle("Curbox guardrail changed")
            .setContentText(alert.summary)
            .setStyle(NotificationCompat.BigTextStyle().bigText("${alert.callout}\n${alert.summary}"))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        return try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    appContext,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                NotificationManagerCompat.from(appContext)
                    .notify(alert.groupKey.hashCode(), notification)
                true
            } else {
                false
            }
        } catch (_: SecurityException) {
            false
        }
    }

    private fun ensureChannel() {
        val manager = appContext.getSystemService(NotificationManager::class.java) ?: return
        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Curbox Tamper Watch",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Alerts when a monitored Curbox focus group hash or standalone count changes."
        }
        manager.createNotificationChannel(channel)
    }

    companion object {
        const val CHANNEL_ID = "curbox_tamper_watch"
    }
}
