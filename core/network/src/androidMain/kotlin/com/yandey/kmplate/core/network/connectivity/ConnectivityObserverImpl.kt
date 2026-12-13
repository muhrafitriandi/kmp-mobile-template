package com.yandey.kmplate.core.network.connectivity

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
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
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Single

/** One instance per app ([appScope] lives as long as the process). AVAILABLE only once Android has validated the network. */
@Single
public class ConnectivityObserverImpl(
    @Provided context: Context,
    @Named(KoinQualifiers.APP_SCOPE) appScope: CoroutineScope,
) : ConnectivityObserver {
    private val connectivityManager = context.getSystemService(ConnectivityManager::class.java)

    override val status: StateFlow<ConnectivityStatus> = callbackFlow {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                val usable = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                    capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                trySend(if (usable) ConnectivityStatus.AVAILABLE else ConnectivityStatus.UNAVAILABLE)
            }

            override fun onLost(network: Network) {
                trySend(ConnectivityStatus.UNAVAILABLE)
            }

            override fun onUnavailable() {
                trySend(ConnectivityStatus.UNAVAILABLE)
            }
        }
        connectivityManager.registerDefaultNetworkCallback(callback)
        awaitClose { connectivityManager.unregisterNetworkCallback(callback) }
    }
        .conflate() // a status: only the latest matters, and a full buffer can never fail trySend
        .distinctUntilChanged()
        .stateIn(appScope, SharingStarted.Eagerly, ConnectivityStatus.UNKNOWN)
}