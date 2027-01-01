package com.yandey.kmplate.core.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope

/**
 * Marks a feature's list and detail entries, so a wide window shows them side by side (compose-adaptive-layouts,
 * kmp-navigation). Both are still ordinary routes on the back stack: the detail on top of its list is the selection, so
 * it survives a layout change, process death (Android) and a deep link, and Back closes the detail pane before it leaves the list.
 *
 * ```kotlin
 * entry<ArticlesRoute.List>(metadata = ListDetail.list { EmptyState(title = "Select an article") }) { … }
 * entry<ArticlesRoute.Detail>(metadata = ListDetail.detail()) { route -> … }
 * ```
 */
object ListDetail {
    /** The list pane; [placeholder] fills the detail pane while nothing is selected. */
    fun list(placeholder: @Composable () -> Unit): Map<String, Any> = mapOf(LIST_KEY to ListPane(placeholder))

    /** A detail pane, shown beside the list entry right under it. Open one with [Navigator.goToInPlace]. */
    fun detail(): Map<String, Any> = mapOf(DETAIL_KEY to true)

    internal const val LIST_KEY = "kmplate.listDetail.list"
    internal const val DETAIL_KEY = "kmplate.listDetail.detail"
}

/** The list entry's metadata value: what the detail pane shows with nothing selected. */
internal class ListPane(val placeholder: @Composable () -> Unit)

/**
 * Shows a list entry and the detail entry on top of it side by side, or the list beside its placeholder when it is on top,
 * when [twoPanes] (a wide window). Anything else, and every entry on a narrow window, is left to the next strategy (one
 * pane). Nothing changes on the back stack when the window size changes: the same entries are only drawn differently.
 */
internal class ListDetailSceneStrategy<T : Any>(
    private val twoPanes: Boolean,
    private val separator: @Composable () -> Unit,
) : SceneStrategy<T> {
    override fun SceneStrategyScope<T>.calculateScene(entries: List<NavEntry<T>>): Scene<T>? {
        val top = entries.lastOrNull()?.takeIf { twoPanes } ?: return null
        val underTop = entries.getOrNull(entries.lastIndex - 1)
        return when {
            top.listPane != null -> ListDetailScene(list = top, detail = null, previousEntries = entries.dropLast(1), separator)
            top.isDetail && underTop?.listPane != null -> ListDetailScene(underTop, top, entries.dropLast(1), separator)
            else -> null
        }
    }
}

/**
 * The list and its detail (or the list's placeholder). Its [key] is the list entry, so selecting another detail, or closing
 * it, redraws the detail pane in place instead of animating a new scene in.
 */
internal class ListDetailScene<T : Any>(
    private val list: NavEntry<T>,
    private val detail: NavEntry<T>?,
    override val previousEntries: List<NavEntry<T>>,
    private val separator: @Composable () -> Unit,
) : Scene<T> {
    override val key: Any = list.contentKey
    override val entries: List<NavEntry<T>> = listOfNotNull(list, detail)
    override val content: @Composable () -> Unit = {
        Row(Modifier.fillMaxSize()) {
            Box(Modifier.weight(LIST_WEIGHT).fillMaxHeight()) { list.Content() }
            separator()
            Box(Modifier.weight(DETAIL_WEIGHT).fillMaxHeight()) {
                if (detail != null) detail.Content() else checkNotNull(list.listPane).placeholder()
            }
        }
    }

    // Equal when they show the same entries: NavDisplay compares scenes to decide whether anything changed.
    override fun equals(other: Any?): Boolean = other is ListDetailScene<*> && list == other.list && detail == other.detail && previousEntries == other.previousEntries

    override fun hashCode(): Int = 31 * (31 * list.hashCode() + detail.hashCode()) + previousEntries.hashCode()
}

private val NavEntry<*>.listPane: ListPane? get() = metadata[ListDetail.LIST_KEY] as? ListPane

private val NavEntry<*>.isDetail: Boolean get() = metadata[ListDetail.DETAIL_KEY] == true

private const val LIST_WEIGHT = 2f
private const val DETAIL_WEIGHT = 3f