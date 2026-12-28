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
        return postSafely(alert.groupKey.hashCode(), notification)
    }

    fun notifyUnlockWarning60s(label: String): Boolean {
        if (!hasNotificationPermission()) return false
        ensureChannel()
        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle("60 seconds left")
            .setContentText("$label re-locks in 60s.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        return postSafely(NOTIF_ID_WARNING_60S, notification)
    }

    fun notifyUnlockExpired(label: String, relocked: Boolean): Boolean {
        if (!hasNotificationPermission()) return false
        ensureChannel()
        val body = if (relocked) "$label ended — Curbox re-locked." else "$label timer ended — verify Curbox lock state."
        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle("Unlock ended")
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        return postSafely(NOTIF_ID_EXPIRED, notification)
    }

    private fun postSafely(id: Int, notification: android.app.Notification): Boolean {
        return try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    appContext,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                NotificationManagerCompat.from(appContext).notify(id, notification)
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
            "Curbox Watchdog & Timers",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "60-second unlock warnings and Curbox tamper watchdog alerts."
        }
        manager.createNotificationChannel(channel)
    }

    companion object {
        const val CHANNEL_ID = "curbox_tamper_watch"
        private const val NOTIF_ID_WARNING_60S = 41060
        private const val NOTIF_ID_EXPIRED = 41061
    }
}
