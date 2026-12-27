package com.yandey.kmplate.core.network.download

import co.touchlab.kermit.Logger
import co.touchlab.kermit.Severity
import co.touchlab.kermit.loggerConfigInit
import com.yandey.kmplate.core.common.file.LocalFile
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.getOrNull
import com.yandey.kmplate.core.common.storage.AppDirectories
import com.yandey.kmplate.core.network.createHttpClient
import com.yandey.kmplate.core.network.createMediaHttpClient
import com.yandey.kmplate.core.testing.coroutines.TestAppDispatchers
import com.yandey.kmplate.core.testing.network.NoTokens
import com.yandey.kmplate.core.testing.network.RecordingLogWriter
import com.yandey.kmplate.core.testing.network.testNetworkConfig
import com.yandey.kmplate.core.testing.time.TestClock
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldBeStrictlyIncreasing
import io.kotest.matchers.ints.shouldBeLessThan
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.request.HttpResponseData
import io.ktor.client.request.prepareGet
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.utils.io.ByteChannel
import io.ktor.utils.io.ByteReadChannel
import io.ktor.utils.io.writeFully
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.files.SystemTemporaryDirectory
import kotlinx.io.readByteArray
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test

private const val MB = 1024 * 1024

/** Real files through the app's real clients; only the server is replaced. */
class FileDownloadsTest {
    private val cache = Path(SystemTemporaryDirectory, "downloads_${Random.nextLong().toULong()}")
    private val log = RecordingLogWriter()
    private val logger = Logger(loggerConfigInit(log, minSeverity = Severity.Verbose))
    private val steps = mutableListOf<Float>()

    @AfterTest
    fun tearDown() = deleteTree(cache)

    private fun leftBehind() = Path(cache, "downloads").let { if (SystemFileSystem.exists(it)) SystemFileSystem.list(it).toList() else emptyList() }

    private fun TestScope.server(answer: suspend MockRequestHandleScope.() -> HttpResponseData) = MockEngine(
        MockEngineConfig().apply {
            dispatcher = StandardTestDispatcher(testScheduler)
            addHandler { answer() }
        },
    )

    private fun api(server: MockEngine, logLevel: LogLevel = LogLevel.NONE) = createHttpClient(server, testNetworkConfig(logLevel = logLevel), emptyList(), NoTokens, logger)

    private fun TestScope.downloads(media: MockEngine = server { respondError(HttpStatusCode.NotFound) }) = FileDownloadsImpl(
        AppDirectories(files = "$cache/files", cache = cache.toString()),
        TestClock(),
        lazy { createMediaHttpClient(media, testNetworkConfig(), logger) },
        TestAppDispatchers(StandardTestDispatcher(testScheduler)),
    )

    private suspend fun TestScope.download(client: HttpClient, maxSizeBytes: Long = 10L * MB): Result<LocalFile, DataError> =
        downloads().save("report.pdf", maxSizeBytes) { client.prepareGet("https://files.example.com/7") { fileDownload { steps += it } } }

    private fun pdf(size: Int) = headersOf(HttpHeaders.ContentType to listOf("application/pdf; charset=x"), HttpHeaders.ContentLength to listOf("$size"))

    @Test
    fun theAnswer_becomesAFile_withItsType() = runTest {
        val content = Random.nextBytes(3 * MB)

        val file = download(api(server { respond(content, headers = pdf(content.size)) })).getOrNull().shouldNotBeNull()

        file.name shouldBe "report.pdf"
        file.mimeType shouldBe "application/pdf"
        file.sizeBytes shouldBe content.size.toLong()
        SystemFileSystem.source(Path(file.path)).buffered().use { it.readByteArray() }.contentEquals(content) shouldBe true
    }

    @Test
    fun progress_rises_andEndsAtOne_withoutAStepForEveryPiece() = runTest {
        download(api(server { respond(ByteArray(3 * MB), headers = pdf(3 * MB)) }))

        steps.shouldBeStrictlyIncreasing()
        steps.last() shouldBe 1f
        steps.size shouldBeLessThan 102
    }

    @Test
    fun withoutALength_thereIsNoProgress_andTheFileStillArrives() = runTest {
        download(api(server { respond(ByteReadChannel(ByteArray(MB))) })).getOrNull()?.sizeBytes shouldBe MB.toLong()

        steps.shouldBeEmpty()
    }

    @Test
    fun aCancelledDownload_leavesNothing() = runTest {
        val body = ByteChannel()
        val downloading = launch { download(api(server { respond(body, headers = pdf(2 * MB)) })) }
        val sending = launch { body.writeFully(ByteArray(MB)) }
        runCurrent()
        leftBehind().size shouldBe 1

        downloading.cancel()
        downloading.join()
        sending.cancel()

        leftBehind().shouldBeEmpty()
    }

    @Test
    fun aConnectionLostHalfway_isATypedError_andLeavesNothing() = runTest {
        val body = ByteChannel()
        launch {
            body.writeFully(ByteArray(MB))
            body.flush()
            body.cancel(IOException("Connection reset"))
        }

        download(api(server { respond(body, headers = pdf(2 * MB)) }))
            .shouldBeInstanceOf<Result.Failure<DataError>>().error.shouldBeInstanceOf<DataError.Network>()

        leftBehind().shouldBeEmpty()
    }

    @Test
    fun aFileOverTheLimit_isRefused_andLeavesNothing() = runTest {
        download(api(server { respond(ByteArray(2 * MB), headers = pdf(2 * MB)) }), maxSizeBytes = 1L * MB) shouldBe Result.Failure(DataError.Network.PAYLOAD_TOO_LARGE)

        leftBehind().shouldBeEmpty()
    }

    @Test
    fun aMissingFile_isATypedError_withBothClients() = runTest {
        val missing = Result.Failure(DataError.Network.NOT_FOUND)

        download(api(server { respondError(HttpStatusCode.NotFound) })) shouldBe missing
        downloads().savePublicFile("https://publisher.example.com/a.jpg", "a.jpg", maxSizeBytes = 1L * MB) shouldBe missing

        leftBehind().shouldBeEmpty()
    }

    @Test
    fun aPublicFile_arrivesWithProgress_andItsHostLearnsNothingAboutTheUser() = runTest {
        val host = server { respond(ByteArray(MB), headers = headersOf(HttpHeaders.ContentType to listOf("image/jpeg"), HttpHeaders.ContentLength to listOf("$MB"))) }

        val file = downloads(host).savePublicFile("https://publisher.example.com/a.jpg", "a.jpg", maxSizeBytes = 1L * MB) { steps += it }

        file.getOrNull()?.mimeType shouldBe "image/jpeg"
        steps.last() shouldBe 1f
        host.requestHistory.single().headers[HttpHeaders.Authorization] shouldBe null
    }

    @Test
    fun theLog_neverHoldsTheFile() = runTest {
        val content = "secret-report".encodeToByteArray()

        download(api(server { respond(content, headers = pdf(content.size)) }, logLevel = LogLevel.ALL)).shouldBeInstanceOf<Result.Success<LocalFile>>()

        log.messages.filter { "secret-report" in it }.shouldBeEmpty()
    }

    @Test
    fun removingTheUsersData_removesTheDownloads() = runTest {
        download(api(server { respond(ByteArray(1)) }))

        downloads().clear() shouldBe Result.Success(Unit)

        leftBehind().shouldBeEmpty()
    }

    private fun deleteTree(path: Path) {
        if (SystemFileSystem.metadataOrNull(path)?.isDirectory == true) SystemFileSystem.list(path).forEach(::deleteTree)
        SystemFileSystem.delete(path, mustExist = false)
    }
}