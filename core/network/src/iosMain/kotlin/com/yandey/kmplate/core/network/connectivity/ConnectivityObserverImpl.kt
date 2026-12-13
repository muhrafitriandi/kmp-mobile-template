package com.yandey.kmplate.core.network.connectivity

import com.yandey.kmplate.core.common.di.KoinQualifiers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import org.koin.core.annotation.Named
import org.koin.core.annotation.Single
import platform.Network.nw_path_get_status
import platform.Network.nw_path_monitor_cancel
import platform.Network.nw_path_monitor_create
import platform.Network.nw_path_monitor_set_queue
import platform.Network.nw_path_monitor_set_update_handler
import platform.Network.nw_path_monitor_start
import platform.Network.nw_path_status_satisfied
import platform.darwin.dispatch_queue_create

private const val MONITOR_QUEUE_LABEL = "com.yandey.kmplate.connectivity"

/** One instance per app ([appScope] lives as long as the process). Path updates arrive on a background queue. */
@Single
public class ConnectivityObserverImpl(@Named(KoinQualifiers.APP_SCOPE) appScope: CoroutineScope) : ConnectivityObserver {
    override val status: StateFlow<ConnectivityStatus> = callbackFlow {
        val monitor = nw_path_monitor_create()
        nw_path_monitor_set_update_handler(monitor) { path ->
            val satisfied = nw_path_get_status(path) == nw_path_status_satisfied
            trySend(if (satisfied) ConnectivityStatus.AVAILABLE else ConnectivityStatus.UNAVAILABLE)
        }
        nw_path_monitor_set_queue(monitor, dispatch_queue_create(MONITOR_QUEUE_LABEL, null))
        nw_path_monitor_start(monitor)
        awaitClose { nw_path_monitor_cancel(monitor) }
    }
        .conflate() // a status: only the latest matters, and a full buffer can never fail trySend
        .distinctUntilChanged()
        .stateIn(appScope, SharingStarted.Eagerly, ConnectivityStatus.UNKNOWN)
}