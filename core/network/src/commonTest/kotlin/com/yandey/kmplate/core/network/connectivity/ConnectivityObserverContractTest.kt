package com.yandey.kmplate.core.network.connectivity

import com.yandey.kmplate.core.common.coroutines.ApplicationScope
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlin.test.AfterTest
import kotlin.test.Test

/**
 * What every platform's [ConnectivityObserver] must do, checked against the real platform callbacks. Each platform's
 * `ConnectivityObserverTest` subclasses it. The device or simulator must be online, as CI's are.
 */
abstract class ConnectivityObserverContractTest {
    protected abstract fun createObserver(appScope: ApplicationScope): ConnectivityObserver

    private val appScope = ApplicationScope(CoroutineScope(SupervisorJob() + Dispatchers.Default))

    @AfterTest
    fun stopObserving() = appScope.cancel()

    @Test
    fun startsUnknown_thenReportsAvailable_onAnOnlineDevice() = runTest {
        val observer = createObserver(appScope)

        // The platform answers on its own thread, in real time: not on the test's virtual clock.
        val status = withContext(Dispatchers.Default) { withTimeout(STATUS_TIMEOUT_MS) { observer.status.first { it != ConnectivityStatus.UNKNOWN } } }

        withClue("the test device must be online") { status shouldBe ConnectivityStatus.AVAILABLE }
    }

    private companion object {
        const val STATUS_TIMEOUT_MS = 10_000L
    }
}