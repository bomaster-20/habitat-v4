package com.habitat.companion.v4.integration.curbox

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Bundle
import android.os.DeadObjectException
import android.os.IBinder
import android.os.RemoteException
import com.habitat.companion.v4.core.domain.curbox.CurboxCommandGuard
import com.habitat.companion.v4.core.domain.curbox.CurboxInstallation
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
 * Low-level Binder transport wrapper around Curbox AIDL v7.
 * All Binder calls run on Dispatchers.IO and catch RemoteException / DeadObjectException.
 */
class CurboxBinderClient(
    private val context: Context,
    private val onEvent: (BinderEvent) -> Unit,
) {
    private val appContext = context.applicationContext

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
        if (bindingRequested && boundPackage == packageName) return true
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

    suspend fun apiVersion(): Int? = ioCall { it.apiVersion() }

    suspend fun isGranted(): Boolean? = ioCall { it.isGranted }

    suspend fun query(state: String): String? = ioCall { it.query(state) }

    suspend fun list(kind: String): String? = ioCall { it.list(kind) }

    suspend fun execute(command: String, args: Bundle, exitable: Boolean? = null): String? {
        CurboxCommandGuard.requirePermitted(command = command, exitable = exitable)
        return ioCall { it.execute(command, args) }
    }

    suspend fun ensureListenerRegistered(version: Int) {
        if (!CurboxCommandGuard.supportsListenersAndCompanion(version) || listenerRegistered) return
        val remote = api ?: return
        withContext(Dispatchers.IO) {
            try {
                remote.addListener(listener)
                listenerRegistered = true
            } catch (_: RemoteException) {
                listenerRegistered = false
            }
        }
    }

    fun currentBoundPackage(): String? = boundPackage

    private suspend fun <T> ioCall(block: (ICurboxApi) -> T): T? {
        val remote = api ?: return null
        return withContext(Dispatchers.IO) {
            try {
                block(remote)
            } catch (_: DeadObjectException) {
                api = null
                listenerRegistered = false
                onEvent(BinderEvent.Died)
                null
            } catch (_: RemoteException) {
                null
            }
        }
    }

    companion object {
        const val ACTION_BIND = "neth.iecal.curbox.api.BIND"
        const val ACTION_REQUEST_PERMISSION = "neth.iecal.curbox.api.REQUEST_PERMISSION"
        const val ACTION_CHECK_UNLOCK = "neth.iecal.curbox.api.CHECK_UNLOCK_CONDITION"
    }
}
