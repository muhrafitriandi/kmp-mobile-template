package com.yandey.kmplate.core.presentation.image

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import coil3.ColorImage
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.Uri
import coil3.annotation.DelicateCoilApi
import coil3.decode.DataSource
import coil3.fetch.Fetcher
import coil3.fetch.ImageFetchResult
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlin.test.AfterTest
import kotlin.test.Test

/** A list of twenty rows, three on the screen, with a stand-in for the network. Device and simulator only. */
@OptIn(ExperimentalTestApi::class, DelicateCoilApi::class)
class PreloadImagesUiTest {
    private val requests = mutableListOf<String>()
    private val finished = mutableListOf<String>()

    /** The one picture that takes as long as a test wants. */
    private val slow = url(4)
    private val slowAnswer = CompletableDeferred<Unit>()
    private val state = LazyListState()
    private val urls = List(20) { url(it) }

    private fun url(row: Int) = "https://images.example.com/$row.png"

    @AfterTest
    fun tearDown() {
        SingletonImageLoader.reset()
        failedImages.clear()
    }

    @Test
    fun theNextRows_areLoadedOnce_beforeTheyAreOnTheScreen() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        slowAnswer.complete(Unit)
        show()
        waitUntil { requests.size == 3 + PRELOAD_ROWS }
        requests shouldContainExactlyInAnyOrder urls.take(3 + PRELOAD_ROWS)

        runOnIdle { state.requestScrollToItem(3) }
        waitUntil { url(10) in requests }

        // Rows 3 to 5 came from memory, and so did rows 0 to 2 for the preload after they left the screen.
        waitForIdle()
        requests.size shouldBe requests.toSet().size
    }

    @Test
    fun aFailedPicture_isNotLoadedEarlyAgain() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        failedImages.add(url(4), took = FailedImages.SLOW_FAILURE)
        show()

        waitUntil { url(7) in requests }
        requests shouldNotContain url(4)
    }

    @Test
    fun scrollingPastASlowPicture_doesNotStartItOver() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        show()
        waitUntil { slow in requests }
        runOnIdle { state.requestScrollToItem(4) }
        waitForIdle()
        runOnIdle { state.requestScrollToItem(7) }
        waitForIdle()

        slowAnswer.complete(Unit)
        waitUntil { slow in finished }
        val asked = requests.count { it == slow }

        runOnIdle { state.requestScrollToItem(4) }
        waitForIdle()
        requests.count { it == slow } shouldBe asked
    }

    private fun ComposeUiTest.show() {
        SingletonImageLoader.setUnsafe { context ->
            ImageLoader.Builder(context).components {
                add(
                    Fetcher.Factory<Uri> { data, _, _ ->
                        Fetcher {
                            requests += data.toString()
                            if (data.toString() == slow) slowAnswer.await()
                            finished += data.toString()
                            ImageFetchResult(ColorImage(), isSampled = false, dataSource = DataSource.NETWORK)
                        }
                    },
                )
            }.fetcherCoroutineContext(Dispatchers.Main).build()
        }
        setContent {
            AppTheme(dynamicColor = false) {
                PreloadImages(state, urls, DpSize(48.dp, 48.dp)) { it }
                LazyColumn(Modifier.height(300.dp), state) {
                    items(urls) { Box(Modifier.height(100.dp)) { RemoteImage(it, contentDescription = null, Modifier.size(48.dp)) } }
                }
            }
        }
    }
}