package com.yandey.kmplate.di

import io.kotest.matchers.shouldBe
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import kotlin.test.Test

/** Real OkHttp: the last interceptor answers, so no request leaves the machine. */
class SkipImagesTest {
    private val inspected = mutableListOf<String>()
    private val client = OkHttpClient.Builder()
        .addInterceptor(
            SkipImages { chain ->
                inspected += chain.request().url.encodedPath
                chain.proceed(chain.request())
            },
        )
        .addInterceptor(Interceptor(::answer))
        .build()

    @Test
    fun onlyImages_areLeftOut_andEveryCallIsAnswered() {
        send("/photo/7", accept = "image/*,*/*;q=0.8")
        send("/articles", accept = "application/json")
        // A file download, also when it is a picture: it isn't loaded by AppImages.
        send("/report.png", accept = "*/*")
        send("/no-accept", accept = null)

        inspected shouldBe listOf("/articles", "/report.png", "/no-accept")
    }

    private fun send(path: String, accept: String?) {
        val request = Request.Builder().url("https://api.example.com$path").apply { accept?.let { header("Accept", it) } }.build()
        client.newCall(request).execute().use { it.body.string() shouldBe path }
    }

    private fun answer(chain: Interceptor.Chain): Response = Response.Builder()
        .request(chain.request())
        .protocol(Protocol.HTTP_1_1)
        .code(200)
        .message("OK")
        .body(chain.request().url.encodedPath.toResponseBody())
        .build()
}