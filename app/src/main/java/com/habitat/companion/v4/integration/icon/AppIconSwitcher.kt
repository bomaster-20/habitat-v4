package com.habitat.companion.v4.integration.icon

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.habitat.companion.v4.core.domain.event.HabitatDomainEvent
import com.habitat.companion.v4.core.domain.event.HabitatDomainEventBus
import com.habitat.companion.v4.core.domain.icon.AppIconSwitchPlanner
import com.habitat.companion.v4.core.domain.icon.HabitatAppIconId
import com.habitat.companion.v4.core.domain.time.HabitatClock
import com.habitat.companion.v4.core.domain.util.HabitatResult
import com.habitat.companion.v4.core.domain.util.SingleFlightAction

/**
 * Safely switches between the 9 adaptive launcher icon aliases via PackageManager.
 * Enforces ENABLE-FIRST, DISABLE-OLD-8-SECOND using DONT_KILL_APP so the app never ends up iconless.
 */
class AppIconSwitcher(
    private val context: Context,
    private val eventBus: HabitatDomainEventBus,
    private val singleFlight: SingleFlightAction = SingleFlightAction(),
    private val clock: HabitatClock? = null,
) {
    fun currentEnabledIcon(): HabitatAppIconId {
        val pm = context.packageManager
        val pkg = context.packageName
        for (icon in HabitatAppIconId.entries) {
            val comp = ComponentName(pkg, "$pkg.${icon.aliasSimpleName}")
            val state = pm.getComponentEnabledSetting(comp)
            if (state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) return icon
            if (icon == HabitatAppIconId.DEFAULT && state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT) return icon
        }
        return HabitatAppIconId.DEFAULT
    }

    suspend fun applyIcon(target: HabitatAppIconId): HabitatResult<HabitatAppIconId> {
        var result: HabitatResult<HabitatAppIconId> = HabitatResult.Conflict("Icon switch already in progress.")
        singleFlight.runExclusive("switch_app_icon") {
            val pm = context.packageManager
            val pkg = context.packageName
            val plan = AppIconSwitchPlanner.buildPlan(target)
            result = try {
                for (step in plan) {
                    val component = ComponentName(pkg, "$pkg.${step.aliasSimpleName}")
                    val nextState = if (step.enable) {
                        PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                    } else {
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                    }
                    pm.setComponentEnabledSetting(component, nextState, PackageManager.DONT_KILL_APP)
                }
                eventBus.emit(HabitatDomainEvent.IconChanged(target.name, clock?.wallNowMs() ?: 0L))
                HabitatResult.Ok(target)
            } catch (e: SecurityException) {
                HabitatResult.IoFailure("Launcher denied icon alias switch.", e.message ?: "security restriction")
            } catch (e: IllegalArgumentException) {
                HabitatResult.InvalidInput("iconAlias", "Unknown launcher alias for ${target.label}: ${e.message ?: "manifest mismatch"}")
            }
        }
        return result
    }

    fun queuePendingIcon(target: HabitatAppIconId) {
        prefs().edit().putString(KEY_PENDING_ICON, target.name).apply()
    }

    fun pendingIcon(): HabitatAppIconId? =
        prefs().getString(KEY_PENDING_ICON, null)?.let { HabitatAppIconId.fromAliasOrDefault(it) }

    /** Safe synchronous apply intended for Activity.onStop() so switching never disrupts the live UI. */
    fun applyPendingIconIfQueued(): HabitatResult<HabitatAppIconId>? {
        val raw = prefs().getString(KEY_PENDING_ICON, null) ?: return null
        val target = HabitatAppIconId.fromAliasOrDefault(raw)
        prefs().edit().remove(KEY_PENDING_ICON).apply()
        val pm = context.packageManager
        val pkg = context.packageName
        val plan = AppIconSwitchPlanner.buildPlan(target)
        return try {
            for (step in plan) {
                val component = ComponentName(pkg, "$pkg.${step.aliasSimpleName}")
                val nextState = if (step.enable) {
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                } else {
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                }
                pm.setComponentEnabledSetting(component, nextState, PackageManager.DONT_KILL_APP)
            }
            HabitatResult.Ok(target)
        } catch (e: SecurityException) {
            HabitatResult.IoFailure("Launcher denied icon alias switch.", e.message ?: "security restriction")
        } catch (e: IllegalArgumentException) {
            HabitatResult.InvalidInput("iconAlias", "Unknown launcher alias for ${target.label}: ${e.message ?: "manifest mismatch"}")
        }
    }

    private fun prefs() = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREFS_NAME = "habitat_icon_queue"
        private const val KEY_PENDING_ICON = "pending_icon_id"
    }
}
