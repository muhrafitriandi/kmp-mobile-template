package com.yandey.kmplate.core.network.upload

import co.touchlab.kermit.Logger
import co.touchlab.kermit.Severity
import co.touchlab.kermit.loggerConfigInit
import com.yandey.kmplate.core.common.file.LocalFile
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.network.TokenProvider
import com.yandey.kmplate.core.network.createHttpClient
import com.yandey.kmplate.core.network.safeApiCall
import com.yandey.kmplate.core.testing.network.NoTokens
import com.yandey.kmplate.core.testing.network.RecordingLogWriter
import com.yandey.kmplate.core.testing.network.respondJson
import com.yandey.kmplate.core.testing.network.testNetworkConfig
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldBeStrictlyIncreasing
import io.kotest.matchers.comparables.shouldBeLessThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import io.kotest.matchers.string.shouldStartWith
import io.kotest.matchers.types.shouldBeInstanceOf
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respondError
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.client.request.post
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import io.ktor.http.headersOf
import io.ktor.utils.io.readByteArray
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.files.SystemTemporaryDirectory
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test

private const val MB = 1024 * 1024
private const val CRLF = "\r\n"

/** A form with a real file in it, through the app's real client; only the server is replaced. */
class FileBodyTest {
    private val path = Path(SystemTemporaryDirectory, "file_body_${Random.nextLong().toULong()}")
    private val log = RecordingLogWriter()
    private val steps = mutableListOf<Float>()

    @AfterTest
    fun tearDown() = SystemFileSystem.delete(path, mustExist = false)

    private fun file(content: ByteArray, name: String = "ada.jpg"): LocalFile {
        SystemFileSystem.sink(path).buffered().use { it.write(content) }
        return LocalFile(path.toString(), name, "image/jpeg", content.size.toLong())
    }

    private fun TestScope.server(answer: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData) = MockEngine(
        MockEngineConfig().apply {
            dispatcher = StandardTestDispatcher(testScheduler)
            addHandler(answer)
        },
    )

    private suspend fun upload(
        server: MockEngine,
        file: LocalFile,
        fields: Map<String, String> = emptyMap(),
        tokens: TokenProvider = NoTokens,
        logLevel: LogLevel = LogLevel.NONE,
    ): EmptyResult<DataError.Remote> = safeApiCall {
        createHttpClient(server, testNetworkConfig(logLevel = logLevel), emptyList(), tokens, Logger(loggerConfigInit(log, minSeverity = Severity.Verbose)))
            .post("photo") { fileBody(file, "photo", fields) { steps += it } }
    }

    private fun MockRequestHandleScope.saved(): HttpResponseData = respondJson("""{"success":true}""")

    @Test
    fun theForm_holdsTheFieldsAndThenTheFile_withItsNameAndType() = runTest {
        lateinit var form: String
        val server = server { request ->
            form = request.body.toByteArray().decodeToString()
            saved()
        }

        upload(server, file("hello".encodeToByteArray()), fields = mapOf("caption" to "Ada")) shouldBe Result.Success(Unit)

        server.requestHistory.single().body.contentType.toString() shouldStartWith "multipart/form-data; boundary="
        form.substringBefore("filename") shouldContain "Ada"
        form shouldContain """filename="ada.jpg""""
        form shouldContain "Content-Type: image/jpeg"
        form.substringAfter("filename") shouldContain CRLF + CRLF + "hello" + CRLF
    }

    @Test
    fun aFileName_neverBreaksOutOfItsHeader() = runTest {
        lateinit var form: String
        val server = server { request ->
            form = request.body.toByteArray().decodeToString()
            saved()
        }

        upload(server, file(byteArrayOf(1), name = """a"; name="admin""" + CRLF + "X-Evil: 1.jpg"))

        form shouldNotContain CRLF + "X-Evil"
        form shouldContain """a\"; name"""
    }

    @Test
    fun progress_rises_andEndsAtOne_withoutAStepForEveryPiece() = runTest {
        val server = server { request ->
            request.body.toByteArray()
            saved()
        }

        upload(server, file(ByteArray(3 * MB)))

        steps.shouldBeStrictlyIncreasing()
        steps.last() shouldBe 1f
        steps.size shouldBeLessThan 102
    }

    @Test
    fun aLargeFile_isReadOnlyAsFastAsItIsSent_neverWholeIntoMemory() = runTest {
        val server = server { request ->
            // A slow network: one of fifty megabytes has left, a few are in buffers, and the rest waits on the disk.
            request.body.shouldBeInstanceOf<OutgoingContent.ReadChannelContent>().readFrom().readByteArray(MB)
            saved()
        }

        upload(server, file(ByteArray(50 * MB)))

        steps.last() shouldBeLessThan 0.2f
    }

    @Test
    fun aCancelledUpload_stopsSending_andIsNotAnError() = runTest {
        val started = CompletableDeferred<Unit>()
        val stopped = CompletableDeferred<Unit>()
        val server = server { request ->
            try {
                request.body.shouldBeInstanceOf<OutgoingContent.ReadChannelContent>().readFrom().readByteArray(MB)
                started.complete(Unit)
                awaitCancellation()
            } finally {
                stopped.complete(Unit)
            }
        }
        var result: EmptyResult<DataError.Remote>? = null
        val uploading = launch { result = upload(server, file(ByteArray(10 * MB)), logLevel = LogLevel.ALL) }
        started.await()

        uploading.cancel()
        stopped.await()
        uploading.join()

        result shouldBe null
        steps.last() shouldBeLessThan 1f
    }

    @Test
    fun aLostConnection_isATypedError_andTheFileIsNotSentTwice() = runTest {
        var requests = 0
        val server = server { request ->
            requests++
            request.body.shouldBeInstanceOf<OutgoingContent.ReadChannelContent>().readFrom().readByteArray(MB)
            throw IOException("Connection reset")
        }

        upload(server, file(ByteArray(2 * MB))).shouldBeInstanceOf<Result.Failure<DataError.Remote>>().error.shouldBeInstanceOf<DataError.Network>()

        requests shouldBe 1
    }

    @Test
    fun aFileTheServerFindsTooLarge_isATypedError() = runTest {
        val server = server { respondError(HttpStatusCode.PayloadTooLarge) }

        upload(server, file(byteArrayOf(1))) shouldBe Result.Failure(DataError.Network.PAYLOAD_TOO_LARGE)
    }

    @Test
    fun afterATokenRefresh_theWholeFileIsSentAgain() = runTest {
        val tokens = object : TokenProvider {
            override suspend fun current() = BearerTokens("old", null)

            override suspend fun refresh() = BearerTokens("new", null)
        }
        val forms = mutableListOf<String>()
        val server = server { request ->
            forms += request.body.toByteArray().decodeToString()
            if (forms.size == 1) respondError(HttpStatusCode.Unauthorized, headers = headersOf(HttpHeaders.WWWAuthenticate, "Bearer")) else saved()
        }

        upload(server, file("hello".encodeToByteArray()), tokens = tokens) shouldBe Result.Success(Unit)

        forms.map { "hello" in it } shouldBe listOf(true, true)
    }

    @Test
    fun theLog_neverHoldsTheFile() = runTest {
        val server = server { request ->
            request.body.toByteArray()
            saved()
        }

        upload(server, file("secret-picture".encodeToByteArray()), logLevel = LogLevel.ALL) shouldBe Result.Success(Unit)

        log.messages.filter { "secret-picture" in it }.shouldBeEmpty()
    }
}