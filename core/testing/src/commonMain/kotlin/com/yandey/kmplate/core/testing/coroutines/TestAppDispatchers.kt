package com.yandey.kmplate.core.testing.coroutines

import com.yandey.kmplate.core.common.coroutines.AppDispatchers
import kotlinx.coroutines.CoroutineDispatcher

/**
 * Every dispatcher is the test's own, e.g. `TestAppDispatchers(StandardTestDispatcher(testScheduler))` inside `runTest`,
 * so production code that switches threads runs on the test scheduler and virtual time.
 */
class TestAppDispatchers(dispatcher: CoroutineDispatcher) : AppDispatchers {
    override val main: CoroutineDispatcher = dispatcher
    override val io: CoroutineDispatcher = dispatcher
    override val default: CoroutineDispatcher = dispatcher
}