package com.yandey.kmplate.image

import coil3.ImageLoader
import coil3.PlatformContext
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.network.ktor3.KtorNetworkFetcherFactory
import coil3.request.crossfade
import coil3.serviceLoaderEnabled
import com.yandey.kmplate.core.common.storage.AppDirectories
import com.yandey.kmplate.core.network.MediaHttpClient
import okio.Path.Companion.toPath
import org.koin.core.annotation.Single

/**
 * How every image in the app is loaded (ADR 0037): through [MediaHttpClient], so with the app's timeouts, retries and log
 * and without the user's token, and kept in memory and on disk within fixed limits. `AppShell` hands it to Coil, and
 * `RemoteImage` (`core:presentation`) draws what it loads.
 */
@Single
class AppImages(
    private val directories: AppDirectories,
    private val http: Lazy<MediaHttpClient>,
) {
    /** Coil calls it once, for the first image. The client is made with the first download, off the main thread. */
    fun createLoader(context: PlatformContext): ImageLoader = ImageLoader.Builder(context)
        // Only what is added here: Coil would otherwise find its own network client on its own.
        .serviceLoaderEnabled(false)
        .components { add(KtorNetworkFetcherFactory(httpClient = { http.value.client })) }
        .memoryCache { MemoryCache.Builder().maxSizePercent(context, MEMORY_SHARE).build() }
        .diskCache { DiskCache.Builder().directory("${directories.cache}/$DISK_FOLDER".toPath()).maxSizeBytes(DISK_BYTES).build() }
        .crossfade(true)
        .build()

    companion object {
        /** Of the memory the system gives the app. Android and iOS both end an app that takes too much. */
        const val MEMORY_SHARE: Double = 0.2

        /** Some hundreds of pictures. The least recently used one goes first. */
        const val DISK_BYTES: Long = 100L * 1024 * 1024
        private const val DISK_FOLDER = "images"
    }
}