package com.yandey.kmplate.core.network.connectivity

import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.CoroutineScope

/** [ConnectivityObserverContractTest] against Android's `ConnectivityManager` callbacks. */
class ConnectivityObserverTest : ConnectivityObserverContractTest() {
    override fun createObserver(appScope: CoroutineScope): ConnectivityObserver = ConnectivityObserverImpl(InstrumentationRegistry.getInstrumentation().targetContext, appScope)
}