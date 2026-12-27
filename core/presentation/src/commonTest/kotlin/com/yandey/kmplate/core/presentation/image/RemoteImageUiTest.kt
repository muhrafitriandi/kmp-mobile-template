package com.yandey.kmplate.core.presentation.image

import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import coil3.ColorImage
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.Uri
import coil3.annotation.DelicateCoilApi
import coil3.decode.DataSource
import coil3.fetch.Fetcher
import coil3.fetch.ImageFetchResult
import com.yandey.kmplate.core.designsystem.component.ShimmerEffect
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlinx.coroutines.CompletableDeferred
import kotlin.math.abs
import kotlin.test.AfterTest
import kotlin.test.Test

private const val MOON = "https://images.example.com/moon.png"
private const val MARS = "https://images.example.com/mars.png"
private const val DESCRIPTION = "A planet"
private const val TAG = "image"

/** One color that doesn't move: a UI test stops an animation without an end, so the real highlight would never show. */
private object StillShimmer : ShimmerEffect {
    val color = Color.Yellow
    override val cycleMillis = 0

    override fun brush(
        progress: Float,
        size: Size,
        base: Color,
        highlight: Color,
    ): Brush = SolidColor(color)
}

/** What each state draws, with a stand-in for the network that answers when the test says so. Device and simulator only. */
@OptIn(ExperimentalTestApi::class, DelicateCoilApi::class)
class RemoteImageUiTest {
    /** Completed with a color, the picture arrives; with an exception, it fails. */
    private val downloads = mutableMapOf(MOON to CompletableDeferred<Color>(), MARS to CompletableDeferred<Color>())
    private var url by mutableStateOf<String?>(MOON)
    private var requests = 0
    private var onScreen by mutableStateOf(true)
    private var size by mutableStateOf(DpSize(48.dp, 48.dp))

    /** What the fallback is tinted with. */
    private var fallbackColor = Color.Unspecified

    @AfterTest
    fun tearDown() {
        SingletonImageLoader.reset()
        failedImages.clear()
    }

    @Test
    fun aQuickImage_showsNoShimmerBeforeIt() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        // Only this test moves the time: a slow emulator would otherwise be past the wait before the shimmer.
        mainClock.autoAdvance = false
        show()
        // The same color everywhere: no icon and no highlight that would flash before every picture.
        mainClock.advanceTimeBy(100)
        colors().single() shouldNotBe StillShimmer.color

        mainClock.autoAdvance = true
        downloads.getValue(MOON).complete(Color.Red)

        waitUntil { center() == Color.Red }
    }

    @Test
    fun aSlowImage_shimmers_untilItArrives() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        show()

        mainClock.advanceTimeBy(300)
        colors() shouldBe setOf(StillShimmer.color)

        downloads.getValue(MOON).complete(Color.Red)
        waitUntil { colors() == setOf(Color.Red) }
    }

    @Test
    fun aSlowImage_shimmersOnAtOnce_whenItComesBack() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        show()
        mainClock.advanceTimeBy(300)
        colors() shouldBe setOf(StillShimmer.color)
        onScreen = false
        waitForIdle()

        // Far less than the wait before a first shimmer.
        mainClock.autoAdvance = false
        onScreen = true
        repeat(3) { mainClock.advanceTimeByFrame() }

        colors() shouldBe setOf(StillShimmer.color)
    }

    @Test
    fun aPictureInAnotherSize_showsAtOnce_whileTheLargerOneLoads() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        show()
        downloads.getValue(MOON).complete(Color.Red)
        waitUntil { center() == Color.Red }

        onScreen = false
        waitForIdle()
        downloads[MOON] = CompletableDeferred()
        size = DpSize(320.dp, 180.dp)
        onScreen = true
        waitUntil { requests == 2 }

        center() shouldBe Color.Red

        downloads.getValue(MOON).complete(Color.Blue)
        waitUntil { center() == Color.Blue }
    }

    @Test
    fun aPictureThatFailedSlowly_isTriedAgainAfterAPause() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        failedImages.add(MOON, took = FailedImages.SLOW_FAILURE)
        show()

        mainClock.advanceTimeBy(30_000)
        center() shouldBe fallbackColor
        requests shouldBe 0

        mainClock.advanceTimeBy(31_000)
        downloads.getValue(MOON).complete(Color.Red)
        waitUntil { center() == Color.Red }
    }

    @Test
    fun aFailedImage_showsTheFallback_withTheSameDescription() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        show()
        downloads.getValue(MOON).completeExceptionally(IllegalStateException("offline"))

        waitUntil { center() == fallbackColor }
        onNodeWithContentDescription(DESCRIPTION).assertExists()
    }

    @Test
    fun aMissingImage_showsTheFallback_atOnce() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        url = " "
        show()

        center() shouldNotBe surface()
    }

    @Test
    fun anotherUrl_startsOver_afterAFailure() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        show()
        downloads.getValue(MOON).completeExceptionally(IllegalStateException("offline"))
        waitUntil { center() == fallbackColor }

        url = MARS
        downloads.getValue(MARS).complete(Color.Blue)

        waitUntil { center() == Color.Blue }
    }

    /** A row that scrolls out of the list and back in. */
    @Test
    fun aFailedImage_keepsItsFallback_whenItComesBack_untilThePictureArrives() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        show()
        downloads.getValue(MOON).completeExceptionally(IllegalStateException("offline"))
        waitUntil { center() == fallbackColor }

        onScreen = false
        waitForIdle()
        downloads[MOON] = CompletableDeferred()
        onScreen = true
        waitForIdle()

        // The next try is still running.
        center() shouldBe fallbackColor
        onNodeWithContentDescription(DESCRIPTION).assertExists()

        downloads.getValue(MOON).complete(Color.Red)
        waitUntil { center() == Color.Red }
        onNodeWithContentDescription(DESCRIPTION).assertExists()
    }

    @Test
    fun theFallback_growsWithThePicture() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        url = null
        show()

        listOf(DpSize(24.dp, 24.dp), DpSize(56.dp, 56.dp), DpSize(320.dp, 180.dp)).forEach { picture ->
            size = picture
            waitForIdle()
            val icon = onNodeWithContentDescription(DESCRIPTION).getUnclippedBoundsInRoot()
            abs((icon.height - picture.height * FALLBACK_FRACTION).value) shouldBeLessThan 1f
            abs((icon.width - picture.width * FALLBACK_FRACTION).value) shouldBeLessThan 1f
        }
    }

    private fun ComposeUiTest.show() {
        SingletonImageLoader.setUnsafe { context -> loader(context) }
        setContent {
            AppTheme(dynamicColor = false, shimmerEffect = StillShimmer) {
                fallbackColor = MaterialTheme.colorScheme.onSurfaceVariant
                // What a lazy list does for its rows.
                val rows = rememberSaveableStateHolder()
                if (onScreen) {
                    rows.SaveableStateProvider("row") {
                        RemoteImage(url, DESCRIPTION, Modifier.testTag(TAG).size(size), fallback = ColorPainter(Color.Green))
                    }
                }
            }
        }
        waitForIdle()
    }

    /** Where the picture or the fallback is. */
    private fun ComposeUiTest.center(): Color = pixels().let { it[it.width / 2, it.height / 2] }

    /** Every color in the picture's middle row. */
    private fun ComposeUiTest.colors(): Set<Color> = pixels().let { map -> (2 until map.width - 2).mapTo(mutableSetOf()) { map[it, map.height / 2] } }

    /** Beside the fallback, which is smaller than the picture. */
    private fun ComposeUiTest.surface(): Color = pixels().let { it[2, it.height / 2] }

    private fun ComposeUiTest.pixels(): PixelMap = onNodeWithTag(TAG).captureToImage().toPixelMap()

    private fun loader(context: PlatformContext) = ImageLoader.Builder(context)
        .components {
            add(
                Fetcher.Factory<Uri> { data, _, _ ->
                    Fetcher {
                        requests++
                        val color = downloads.getValue(data.toString()).await()
                        // Decoded for a small space, as a list's thumbnail is.
                        ImageFetchResult(ColorImage(color.toArgb(), width = 48, height = 48), isSampled = true, dataSource = DataSource.NETWORK)
                    }
                },
            )
        }
        .build()
}