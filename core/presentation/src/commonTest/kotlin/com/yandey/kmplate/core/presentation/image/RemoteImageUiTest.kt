package com.yandey.kmplate.core.presentation.image

import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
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

/** What each state draws, with a stand-in for the network that answers when the test says so. Device and simulator only. */
@OptIn(ExperimentalTestApi::class, DelicateCoilApi::class)
class RemoteImageUiTest {
    /** Completed with a color, the picture arrives; with an exception, it fails. */
    private val downloads = mutableMapOf(MOON to CompletableDeferred<Color>(), MARS to CompletableDeferred<Color>())
    private var url by mutableStateOf<String?>(MOON)
    private var onScreen by mutableStateOf(true)
    private var size by mutableStateOf(DpSize(48.dp, 48.dp))

    /** What the fallback is tinted with. */
    private var fallbackColor = Color.Unspecified

    @AfterTest
    fun tearDown() {
        SingletonImageLoader.reset()
        FailedImages.clear()
    }

    @Test
    fun aSlowImage_showsAPlainSurface_untilItArrives() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        show()
        val whileLoading = center()
        // The same color everywhere: no icon that would flash before every picture.
        whileLoading shouldBe surface()

        downloads.getValue(MOON).complete(Color.Red)

        waitUntil { center() == Color.Red }
    }

    @Test
    fun aFailedImage_showsTheFallback_withTheSameDescription() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        show()
        val whileLoading = center()

        downloads.getValue(MOON).completeExceptionally(IllegalStateException("offline"))

        waitUntil { center() != whileLoading }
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
        val whileLoading = center()
        downloads.getValue(MOON).completeExceptionally(IllegalStateException("offline"))
        waitUntil { center() != whileLoading }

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
            AppTheme(dynamicColor = false) {
                fallbackColor = MaterialTheme.colorScheme.onSurfaceVariant
                if (onScreen) RemoteImage(url, DESCRIPTION, Modifier.testTag(TAG).size(size), fallback = ColorPainter(Color.Green))
            }
        }
        waitForIdle()
    }

    /** Where the picture or the fallback is. */
    private fun ComposeUiTest.center(): Color = pixels().let { it[it.width / 2, it.height / 2] }

    /** Beside the fallback, which is smaller than the picture. */
    private fun ComposeUiTest.surface(): Color = pixels().let { it[2, it.height / 2] }

    private fun ComposeUiTest.pixels(): PixelMap = onNodeWithTag(TAG).captureToImage().toPixelMap()

    private fun loader(context: PlatformContext) = ImageLoader.Builder(context)
        .components {
            add(
                Fetcher.Factory<Uri> { data, _, _ ->
                    Fetcher {
                        val color = downloads.getValue(data.toString()).await()
                        ImageFetchResult(ColorImage(color.toArgb()), isSampled = false, dataSource = DataSource.NETWORK)
                    }
                },
            )
        }
        .build()
}