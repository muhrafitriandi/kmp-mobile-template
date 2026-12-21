package com.yandey.kmplate.core.navigation

import androidx.compose.runtime.saveable.SaverScope
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.Serializable
import kotlin.test.Test

class ScreenResultsTest {
    private data class Route(val id: String) : NavRoute

    @Serializable
    private data class Picked(val code: String)

    private val picked = ResultKey<Picked>("test.picked")
    private val other = ResultKey<String>("test.other")
    private val root = Route("root")
    private val picker = Route("picker")

    private val results = PendingResults()
    private val backStack = mutableListOf<NavRoute>(root, picker)
    private val navigator = BackStackNavigator(backStack, isRegistered = { true }, results = results)

    /** Everything [key] delivers to one reader while the test runs. */
    private fun <T> TestScope.read(key: ResultKey<T>): List<T> = mutableListOf<T>().also { got ->
        backgroundScope.launch { navigator.results(key).collect { got += it } }
        runCurrent()
    }

    @Test
    fun aResultSentBack_popsTheSender_andReachesTheScreenUnder_once() = runTest {
        navigator.goBack(picked, Picked("JP")) shouldBe true

        backStack shouldBe listOf<NavRoute>(root)
        navigator.results(picked).first() shouldBe Picked("JP")
        read(picked).shouldBeEmpty() // taken by the first reader
    }

    @Test
    fun aReaderThatIsAlreadyThere_getsEachResult_evenTheSameValueTwice() = runTest {
        val got = read(picked)

        navigator.goBack(picked, Picked("JP"))
        runCurrent()
        backStack += picker
        navigator.goBack(picked, Picked("JP"))
        runCurrent()

        got shouldBe listOf(Picked("JP"), Picked("JP"))
    }

    @Test
    fun aResult_reachesOnlyTheReaderOfItsKey() = runTest {
        val others = read(other)

        navigator.goBack(picked, Picked("JP"))
        runCurrent()

        others.shouldBeEmpty()
        read(picked) shouldBe listOf(Picked("JP"))
    }

    @Test
    fun atTheRoot_nothingIsPopped_andTheResultIsDropped() = runTest {
        backStack.removeAt(1)

        navigator.goBack(picked, Picked("JP")) shouldBe false

        backStack shouldBe listOf<NavRoute>(root)
        read(picked).shouldBeEmpty()
    }

    @Test
    fun replaceAll_andADeepLink_dropTheResultsNobodyRead() = runTest {
        navigator.goBack(picked, Picked("JP"))
        navigator.replaceAll(root)
        read(picked).shouldBeEmpty()

        backStack += picker
        navigator.goBack(picked, Picked("DE"))
        navigator.replaceStack(listOf(root, picker))
        read(picked).shouldBeEmpty()
    }

    @Test
    fun aResultNotReadYet_isSaved_andRestored() = runTest {
        navigator.goBack(picked, Picked("JP"))

        val saved = with(PendingResults.Saver) { SaverScope { true }.save(results) }
        val restored = checkNotNull(PendingResults.Saver.restore(checkNotNull(saved)))

        restored.of(picked).first() shouldBe Picked("JP")
    }
}