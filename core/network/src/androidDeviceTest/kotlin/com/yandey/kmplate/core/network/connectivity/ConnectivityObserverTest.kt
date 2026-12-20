package com.yandey.kmplate.core.network.connectivity

import androidx.test.platform.app.InstrumentationRegistry
import com.yandey.kmplate.core.common.coroutines.ApplicationScope

/** [ConnectivityObserverContractTest] against Android's `ConnectivityManager` callbacks. */
class ConnectivityObserverTest : ConnectivityObserverContractTest() {
    override fun createObserver(appScope: ApplicationScope): ConnectivityObserver = ConnectivityObserverImpl(InstrumentationRegistry.getInstrumentation().targetContext, appScope)
}