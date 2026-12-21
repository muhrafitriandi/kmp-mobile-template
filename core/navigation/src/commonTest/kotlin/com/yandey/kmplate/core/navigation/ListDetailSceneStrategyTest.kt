package com.yandey.kmplate.core.navigation

import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategyScope
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlin.test.Test

class ListDetailSceneStrategyTest {
    private data class Route(val name: String) : NavRoute

    private val home = entry("home")
    private val list = entry("list", ListDetail.list { })
    private val detail = entry("detail", ListDetail.detail())
    private val otherDetail = entry("other detail", ListDetail.detail())

    private fun entry(name: String, metadata: Map<String, Any> = emptyMap()) = NavEntry<NavRoute>(Route(name), contentKey = name, metadata = metadata) { }

    private fun sceneFor(vararg entries: NavEntry<NavRoute>, twoPanes: Boolean = true): Scene<NavRoute>? =
        with(ListDetailSceneStrategy<NavRoute>(twoPanes) { }) { SceneStrategyScope<NavRoute>().calculateScene(entries.toList()) }

    @Test
    fun aWideWindow_showsTheListBesideTheDetailOnTopOfIt() {
        val scene = sceneFor(home, list, detail).shouldBeInstanceOf<ListDetailScene<NavRoute>>()

        scene.entries shouldBe listOf(list, detail)
        // Back closes the detail pane: the list is left, beside its placeholder.
        scene.previousEntries shouldBe listOf(home, list)
    }

    @Test
    fun aWideWindow_showsTheListBesideItsPlaceholder_whenNothingIsSelected() {
        val scene = sceneFor(home, list).shouldBeInstanceOf<ListDetailScene<NavRoute>>()

        scene.entries shouldBe listOf(list)
        scene.previousEntries shouldBe listOf(home)
    }

    @Test
    fun openingClosingOrSwitchingTheDetail_keepsTheSameScene_soNothingAnimatesIn() {
        val keys = listOf(sceneFor(list), sceneFor(list, detail), sceneFor(list, otherDetail)).map { checkNotNull(it).key }

        keys.distinct() shouldBe listOf("list")
    }

    @Test
    fun aNarrowWindow_leavesEveryEntryToOnePane() {
        sceneFor(list, detail, twoPanes = false).shouldBeNull()
        sceneFor(list, twoPanes = false).shouldBeNull()
    }

    @Test
    fun anythingElseOnTop_isOnePane_evenOnAWideWindow() {
        sceneFor(list, detail, home).shouldBeNull() // another screen over the detail
        sceneFor(home, detail).shouldBeNull() // a detail opened from somewhere other than its list
        sceneFor(home).shouldBeNull()
    }
}