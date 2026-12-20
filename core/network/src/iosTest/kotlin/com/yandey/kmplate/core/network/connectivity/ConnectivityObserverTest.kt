package com.yandey.kmplate.core.network.connectivity

import com.yandey.kmplate.core.common.coroutines.ApplicationScope

/** [ConnectivityObserverContractTest] against the Network framework's path monitor. */
class ConnectivityObserverTest : ConnectivityObserverContractTest() {
    override fun createObserver(appScope: ApplicationScope): ConnectivityObserver = ConnectivityObserverImpl(appScope)
}