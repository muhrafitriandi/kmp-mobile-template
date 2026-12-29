package com.yandey.kmplate.di

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Keeps images out of [inspector]'s history, where a list of them buries the API calls. `AppImages` asks for its images with
 * `Accept: image/…`: Chucker's own filters know only hosts and paths, and an image can have any of both.
 */
internal class SkipImages(private val inspector: Interceptor) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val isImage = chain.request().header("Accept").orEmpty().startsWith("image/")
        return if (isImage) chain.proceed(chain.request()) else inspector.intercept(chain)
    }
}