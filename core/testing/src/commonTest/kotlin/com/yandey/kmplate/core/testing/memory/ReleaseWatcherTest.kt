package com.yandey.kmplate.core.testing.memory

import androidx.lifecycle.ViewModelStore
import com.yandey.kmplate.core.presentation.mvi.MviViewModel
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import kotlin.test.AfterTest
import kotlin.test.Test

class ReleaseWatcherTest {
    private val watcher = ReleaseWatcher()

    @AfterTest
    fun tearDown() = watcher.close()

    @Test
    fun aViewModelNobodyHolds_isReleased() {
        openAndLeaveAScreen()

        watcher.announced shouldContainExactly listOf("ScreenViewModel")
        stillHeldAfterAWhile().shouldBeEmpty()
    }

    /** What the leak tests are for: something that lives longer keeps the screen's callback. */
    @Test
    fun aViewModelWhoseCallbackASingletonKeeps_isNamed() {
        val singleton = mutableListOf<(Unit) -> Unit>()
        openAndLeaveAScreen { singleton += it::onEvent }

        stillHeldAfterAWhile() shouldContainExactly listOf("ScreenViewModel")

        singleton.clear()
        stillHeldAfterAWhile().shouldBeEmpty()
    }

    /** A function of its own, so no local variable of the test holds the ViewModel. */
    private fun openAndLeaveAScreen(use: (ScreenViewModel) -> Unit = {}) {
        val store = ViewModelStore()
        ScreenViewModel().also { store.put("screen", it) }.also(use)
        store.clear()
    }

    private fun stillHeldAfterAWhile(): List<String> {
        repeat(ATTEMPTS) { if (watcher.stillHeld().isEmpty()) return emptyList() }
        return watcher.stillHeld()
    }

    private class ScreenViewModel : MviViewModel<Unit, Unit, Nothing>(Unit) {
        override fun onEvent(event: Unit) = Unit
    }

    private companion object {
        const val ATTEMPTS = 10
    }
}