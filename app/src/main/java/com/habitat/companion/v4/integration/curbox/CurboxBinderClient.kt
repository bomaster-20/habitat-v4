package com.habitat.companion.v4.integration.curbox

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Bundle
import android.os.IBinder
import android.os.RemoteException
import com.habitat.companion.v4.core.domain.curbox.CurboxCommandGuard
import com.habitat.companion.v4.core.domain.curbox.CurboxFocusGroupDetail
import com.habitat.companion.v4.core.domain.curbox.CurboxInstallation
import com.habitat.companion.v4.core.domain.curbox.CurboxWireLogEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import neth.iecal.curbox.api.ICurboxApi
import neth.iecal.curbox.api.ICurboxListener

sealed interface BinderEvent {
    data class Connected(val packageName: String) : BinderEvent
    data object Disconnected : BinderEvent
    data object Died : BinderEvent
    data class NullBinding(val packageName: String) : BinderEvent
    data class Changed(val what: String?) : BinderEvent
}

/**
 * Low-level Binder transport wrapping Curbox AIDL v7 and routing ALL RPCs through
 * [SingleFlightBinderClient] (single-flight mutex, preflight check, wire ring buffer).
 */
class CurboxBinderClient(
    context: Context,
    nowEpochMsProvider: () -> Long,
    private val onEvent: (BinderEvent) -> Unit,
) {
    private val appContext = context.applicationContext
    private val singleFlight = SingleFlightBinderClient(nowEpochMsProvider = nowEpochMsProvider)

    @Volatile
    private var api: ICurboxApi? = null

    @Volatile
    private var listenerRegistered: Boolean = false

    private var bindingRequested: Boolean = false
    private var boundPackage: String? = null

    private val listener = object : ICurboxListener.Stub() {
        override fun onChanged(what: String?) {
            onEvent(BinderEvent.Changed(what))
        }
    }

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName, service: IBinder) {
            api = ICurboxApi.Stub.asInterface(service)
            listenerRegistered = false
            onEvent(BinderEvent.Connected(name.packageName))
        }

        override fun onServiceDisconnected(name: ComponentName) {
            api = null
            listenerRegistered = false
            onEvent(BinderEvent.Disconnected)
        }

        override fun onBindingDied(name: ComponentName) {
            disconnect()
            onEvent(BinderEvent.Died)
        }

        override fun onNullBinding(name: ComponentName) {
            val pkg = name.packageName
            disconnect()
            onEvent(BinderEvent.NullBinding(pkg))
        }
    }

    fun discoverInstallations(): List<CurboxInstallation> {
        val pm = appContext.packageManager
        val intent = Intent(ACTION_BIND)
        val services = runCatching { pm.queryIntentServices(intent, 0) }.getOrDefault(emptyList())
        return services
            .distinctBy { it.serviceInfo.packageName }
            .map { resolveInfo ->
                val pkg = resolveInfo.serviceInfo.packageName
                val label = runCatching { resolveInfo.loadLabel(pm).toString() }.getOrDefault(pkg)
                CurboxInstallation(packageName = pkg, label = label)
            }
            .sortedBy { it.packageName }
    }

    fun connect(packageName: String): Boolean {
        if (bindingRequested && boundPackage == packageName && isBinderAlive()) return true
        if (bindingRequested) disconnect()
        boundPackage = packageName
        return try {
            val accepted = appContext.bindService(
                Intent(ACTION_BIND).setPackage(packageName),
                connection,
                Context.BIND_AUTO_CREATE,
            )
            bindingRequested = accepted
            if (!accepted) boundPackage = null
            accepted
        } catch (_: SecurityException) {
            api = null
            bindingRequested = false
            boundPackage = null
            false
        }
    }

    fun rebindIfNeeded(preferredPackage: String?): Boolean {
        val pkg = preferredPackage?.takeIf { it.isNotBlank() } ?: boundPackage ?: return false
        if (isBound() && isBinderAlive() && boundPackage == pkg) return true
        return connect(pkg)
    }

    fun disconnect() {
        val remote = api
        if (remote != null && listenerRegistered) {
            runCatching { remote.removeListener(listener) }
        }
        listenerRegistered = false
        if (bindingRequested) {
            runCatching { appContext.unbindService(connection) }
            bindingRequested = false
        }
        boundPackage = null
        api = null
    }

    fun isBound(): Boolean = bindingRequested && api != null
    fun isBinderAlive(): Boolean = api?.asBinder()?.isBinderAlive == true
    fun currentBoundPackage(): String? = boundPackage
    fun wireLogs(): List<CurboxWireLogEntry> = singleFlight.wireHistory()
    fun recordWireEvent(command: String, argsSummary: String, response: String) =
        singleFlight.recordExternal(command, argsSummary, response)

    suspend fun apiVersion(): Int? = singleFlight.apiVersion(api)
    suspend fun isGranted(): Boolean = singleFlight.preflightGranted(api)
    suspend fun query(state: String): String? = singleFlight.queryRaw(api, state)
    suspend fun queryJsonStrings(state: String): Map<String, String> = singleFlight.queryJsonStrings(api, state)
    suspend fun list(kind: String): String? = singleFlight.listRaw(api, kind)

    suspend fun execute(command: String, args: Bundle, exitable: Boolean? = null): String? {
        CurboxCommandGuard.requirePermitted(command = command, exitable = exitable)
        return singleFlight.executeOnce(api, command, args)
    }

    suspend fun executeBaselineRestore(
        apiVersion: Int,
        baseline: CurboxFocusGroupDetail,
        restorePayload: CurboxFocusGroupDetail,
    ): String? {
        CurboxCommandGuard.requireBaselineRestore(apiVersion, baseline, restorePayload)
        val args = Bundle().apply {
            putString("target", restorePayload.id)
            putString("name", restorePayload.name)
            putStringArrayList("apps", ArrayList(restorePayload.packages))
            putStringArrayList("websites", ArrayList(restorePayload.websites))
            putString("block_mode", restorePayload.blockMode)
            putBoolean("exitable", restorePayload.exitable)
        }
        return singleFlight.executeOnce(api, CurboxCommandGuard.CMD_SAVE_FOCUS_GROUP_INTERNAL, args)
    }

    suspend fun ensureListenerRegistered(version: Int) {
        if (!CurboxCommandGuard.supportsListenersAndCompanion(version) || listenerRegistered) return
        val remote = api ?: return
        if (!remote.asBinder().isBinderAlive) return
        withContext(Dispatchers.IO) {
            try {
                if (remote.isGranted) {
                    remote.addListener(listener)
                    listenerRegistered = true
                }
            } catch (_: RemoteException) {
                listenerRegistered = false
            }
        }
    }

    companion object {
        const val ACTION_BIND = "neth.iecal.curbox.api.BIND"
        const val ACTION_REQUEST_PERMISSION = "neth.iecal.curbox.api.REQUEST_PERMISSION"
        const val ACTION_CHECK_UNLOCK = "neth.iecal.curbox.api.CHECK_UNLOCK_CONDITION"
    }
}
