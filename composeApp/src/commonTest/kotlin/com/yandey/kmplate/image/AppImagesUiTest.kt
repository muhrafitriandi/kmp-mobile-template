package com.yandey.kmplate.image

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import co.touchlab.kermit.Logger
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.compose.LocalPlatformContext
import coil3.decode.DataSource
import coil3.network.HttpException
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.ImageResult
import coil3.request.SuccessResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.network.createMediaHttpClient
import com.yandey.kmplate.core.testing.coroutines.TestAppDispatchers
import com.yandey.kmplate.core.testing.network.testNetworkConfig
import com.yandey.kmplate.core.testing.storage.testAppDirectories
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldStartWith
import io.kotest.matchers.types.shouldBeInstanceOf
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlin.io.encoding.Base64
import kotlin.test.Test
import kotlin.time.Duration.Companion.milliseconds

private const val URL = "https://images.example.com/moon.png"

/** One gray pixel. */
private val Png = Base64.decode("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAAAAAA6fptVAAAACklEQVR4nGNoAAAAggCBd81ytgAAAABJRU5ErkJggg==")

/** The app's real image setup on the platform's own decoder and files; only the network is replaced. */
@OptIn(ExperimentalTestApi::class)
class AppImagesUiTest {
    private val directories = testAppDirectories()

    @Test
    fun anImage_isDownloadedOnce_andThenComesFromTheDisk_alsoInTheNextProcess() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val server = MockEngine { respond(Png) }
        val context = platformContext()

        val first = loader(server, context).load(context)
        // Nothing in memory, as after a restart.
        val second = loader(server, context).load(context)

        first.shouldBeInstanceOf<SuccessResult>().dataSource shouldBe DataSource.NETWORK
        second.shouldBeInstanceOf<SuccessResult>().dataSource shouldBe DataSource.DISK
        server.requestHistory.size shouldBe 1
    }

    @Test
    fun removingTheUsersData_removesThePictures() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val server = MockEngine { respond(Png) }
        val context = platformContext()
        val images = images(server)
        val loader = images.createLoader(context)
        loader.load(context)

        images.clear() shouldBe Result.Success(Unit)

        loader.load(context).shouldBeInstanceOf<SuccessResult>().dataSource shouldBe DataSource.NETWORK
    }

    @Test
    fun aMissingImage_isAnError_andIsNotKept() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val server = MockEngine { respondError(HttpStatusCode.NotFound) }
        val context = platformContext()
        val loader = loader(server, context)

        val result = loader.load(context)
        loader.load(context)

        result.shouldBeInstanceOf<ErrorResult>().throwable.shouldBeInstanceOf<HttpException>()
        server.requestHistory.size shouldBe 2
    }

    @Test
    fun aPictureAskedForTwiceAtOnce_isDownloadedOnce() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val server = MockEngine {
            // Long enough for the second request to arrive.
            delay(300.milliseconds)
            respond(Png)
        }
        val context = platformContext()
        val loader = loader(server, context)

        val results = coroutineScope { List(2) { async { loader.load(context) } }.awaitAll() }

        results.forEach { it.shouldBeInstanceOf<SuccessResult>() }
        server.requestHistory.size shouldBe 1
    }

    @Test
    fun aRequest_saysThatItWantsAnImage() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val server = MockEngine { respond(Png) }
        val context = platformContext()

        loader(server, context).load(context)

        // What keeps images out of Chucker in debug builds (`SkipImages` in :androidApp).
        server.requestHistory.single().headers[HttpHeaders.Accept].orEmpty() shouldStartWith "image/"
    }

    private fun ComposeUiTest.platformContext(): PlatformContext {
        lateinit var context: PlatformContext
        setContent { context = LocalPlatformContext.current }
        waitForIdle()
        return context
    }

    /** What a new process has: the same [directories], and nothing in memory. */
    private fun loader(server: MockEngine, context: PlatformContext): ImageLoader = images(server).createLoader(context)

    private fun images(server: MockEngine) = AppImages(directories, lazy { createMediaHttpClient(server, testNetworkConfig(), Logger) }, TestAppDispatchers(Dispatchers.Default))

    private suspend fun ImageLoader.load(context: PlatformContext): ImageResult = execute(ImageRequest.Builder(context).data(URL).build())
}