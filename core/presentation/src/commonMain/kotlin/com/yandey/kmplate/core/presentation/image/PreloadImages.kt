package com.yandey.kmplate.core.presentation.image

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.DpSize
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.compose.LocalPlatformContext
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.size.Precision
import coil3.size.Scale
import coil3.size.Size
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.time.TimeSource

/** On each side of the screen. Enough to be ready when the user scrolls on, and little enough not to waste their data. */
internal const val PRELOAD_ROWS: Int = 5

/**
 * Loads the pictures of the next rows of a list before they come onto the screen, so [RemoteImage] has them ready, and
 * keeps loading those of the last rows that left it, so scrolling past doesn't start a download over. Place it next to
 * the list that has the same [state], whose first rows are [items]. [size] is the size a row gives its picture, and
 * [url] the picture's address.
 */
@Composable
fun <T> PreloadImages(
    state: LazyListState,
    items: List<T>,
    size: DpSize,
    url: (T) -> String?,
) {
    val context = LocalPlatformContext.current
    val pixels = with(LocalDensity.current) { Size(size.width.toPx().roundToInt(), size.height.toPx().roundToInt()) }
    val currentItems by rememberUpdatedState(items)
    val currentUrl by rememberUpdatedState(url)
    LaunchedEffect(state, context, pixels) {
        val preloads = Preloads(this, SingletonImageLoader.get(context), context, pixels)
        snapshotFlow {
            val rows = state.layoutInfo.visibleItemsInfo
            val visible = if (rows.isEmpty()) IntRange.EMPTY else rows.first().index..rows.last().index
            PreloadWindow.of(visible) { row -> currentItems.getOrNull(row)?.let(currentUrl) }
        }.distinctUntilChanged().collect(preloads::moveTo)
    }
}

/** The pictures on the screen, which their rows load, and those of the rows [near] it, the next ones first. */
internal data class PreloadWindow(
    val visible: Set<String>,
    val near: Set<String>,
) {
    companion object {
        /** Asks [urlOf] only for the rows in the window: this runs for every frame of a scroll. */
        fun of(visible: IntRange, urlOf: (row: Int) -> String?): PreloadWindow {
            fun at(rows: IntRange) = rows.mapNotNullTo(LinkedHashSet()) { row -> urlOf(row)?.takeUnless { it.isBlank() } }
            if (visible.isEmpty()) return PreloadWindow(emptySet(), emptySet())
            val onScreen = at(visible)
            val next = at(visible.last + 1..visible.last + PRELOAD_ROWS)
            val previous = at(visible.first - PRELOAD_ROWS..<visible.first)
            return PreloadWindow(onScreen, next + previous - onScreen)
        }
    }
}

/** The downloads that run for rows near the screen. Only used on the main thread. */
private class Preloads(
    private val scope: CoroutineScope,
    private val loader: ImageLoader,
    private val context: PlatformContext,
    private val size: Size,
) {
    private val jobs = mutableMapOf<String, Job>()

    /** Starts what is new. Stops what the list moved away from, but not what came onto the screen: its row waits for it. */
    fun moveTo(window: PreloadWindow) {
        val left = jobs.keys - window.visible - window.near
        left.forEach { jobs.remove(it)?.cancel() }
        (window.near - jobs.keys).filterNot { it in failedImages }.forEach { url -> jobs[url] = scope.launch { load(url) } }
    }

    private suspend fun load(url: String) {
        val started = TimeSource.Monotonic.markNow()
        // Asks as the row's own request does, so each finds in memory what the other loaded.
        val request = ImageRequest.Builder(context).data(url).size(size).scale(Scale.FILL).precision(Precision.INEXACT).build()
        if (loader.execute(request) is ErrorResult) failedImages.add(url, took = started.elapsedNow())
    }
}