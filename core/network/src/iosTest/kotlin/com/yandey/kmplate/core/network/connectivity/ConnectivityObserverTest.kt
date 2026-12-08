package com.yandey.kmplate.core.network.connectivity

import kotlinx.coroutines.CoroutineScope

/** [ConnectivityObserverContractTest] against the Network framework's path monitor. */
class ConnectivityObserverTest : ConnectivityObserverContractTest() {
    override fun createObserver(appScope: CoroutineScope): ConnectivityObserver = ConnectivityObserverImpl(appScope)
}