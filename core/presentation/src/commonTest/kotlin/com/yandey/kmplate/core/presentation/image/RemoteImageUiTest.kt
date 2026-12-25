package com.yandey.kmplate.core.presentation.image

import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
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
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlinx.coroutines.CompletableDeferred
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
    private val downloads = mapOf(MOON to CompletableDeferred<Color>(), MARS to CompletableDeferred<Color>())
    private var url by mutableStateOf<String?>(MOON)

    @AfterTest
    fun tearDown() = SingletonImageLoader.reset()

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

    private fun ComposeUiTest.show() {
        SingletonImageLoader.setUnsafe { context -> loader(context) }
        setContent {
            AppTheme(dynamicColor = false) { RemoteImage(url, DESCRIPTION, Modifier.testTag(TAG).size(48.dp), fallback = ColorPainter(Color.Green)) }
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