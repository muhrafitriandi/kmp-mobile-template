package com.yandey.kmplate.core.common.memory

import io.kotest.matchers.collections.shouldContainExactly
import kotlin.test.AfterTest
import kotlin.test.Test

class LeakWatchTest {
    private val watched = mutableListOf<Any>()

    @AfterTest
    fun tearDown() = LeakWatch.sendTo(null)

    @Test
    fun anObject_reachesTheWatcher_onlyWhileOneIsConnected() {
        LeakWatch.expectReleased("before")
        LeakWatch.sendTo(watched::add)
        LeakWatch.expectReleased("during")
        LeakWatch.sendTo(null)
        LeakWatch.expectReleased("after")

        watched shouldContainExactly listOf("during")
    }
}