package com.yandey.kmplate.image

import coil3.Extras
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.annotation.ExperimentalCoilApi
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.network.CacheStrategy
import coil3.network.CacheStrategy.WriteResult
import coil3.network.DeDupeConcurrentRequestStrategy
import coil3.network.NetworkHeaders
import coil3.network.NetworkRequest
import coil3.network.NetworkResponse
import coil3.network.httpHeaders
import coil3.network.ktor3.KtorNetworkFetcherFactory
import coil3.request.Options
import coil3.request.crossfade
import coil3.serviceLoaderEnabled
import com.yandey.kmplate.core.common.coroutines.AppDispatchers
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.storage.AppDirectories
import com.yandey.kmplate.core.common.storage.UserDataStore
import com.yandey.kmplate.core.network.MediaHttpClient
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import kotlinx.coroutines.withContext
import okio.IOException
import okio.Path.Companion.toPath
import org.koin.core.annotation.Single
import kotlin.concurrent.Volatile

/**
 * How every image in the app is loaded (ADR 0037): through [MediaHttpClient], so with the app's engine and log and
 * without the user's token, and kept in memory and on disk within fixed limits. `AppShell` hands it to Coil, and
 * `RemoteImage` (`core:presentation`) draws what it loads.
 */
@Single
@OptIn(ExperimentalCoilApi::class)
class AppImages(
    private val directories: AppDirectories,
    private val http: Lazy<MediaHttpClient>,
    private val dispatchers: AppDispatchers,
) : UserDataStore {
    /** Opened with the first image, or to empty it. */
    private val disk by lazy { DiskCache.Builder().directory("${directories.cache}/$DISK_FOLDER".toPath()).maxSizeBytes(DISK_BYTES).build() }

    /** Null until the first image. */
    @Volatile
    private var memory: MemoryCache? = null

    override val name = "pictures"

    override suspend fun clear(): EmptyResult<DataError.Local> {
        memory?.clear()
        return withContext(dispatchers.io) {
            try {
                disk.clear()
                Result.Success(Unit)
            } catch (_: IOException) {
                Result.Failure(DataError.Local.UNKNOWN)
            }
        }
    }

    /** Coil calls it once, for the first image. The client is made with the first download, off the main thread. */
    fun createLoader(context: PlatformContext): ImageLoader = ImageLoader.Builder(context)
        // Only what is added here: Coil would otherwise find its own network client on its own.
        .serviceLoaderEnabled(false)
        .components {
            add(
                KtorNetworkFetcherFactory(
                    httpClient = { http.value.client },
                    cacheStrategy = { KeepOnlyPictures },
                    // A row that comes onto the screen while its picture is preloaded waits for it, and loads no second copy.
                    concurrentRequestStrategy = { DeDupeConcurrentRequestStrategy() },
                ),
            )
        }
        .memoryCache { MemoryCache.Builder().maxSizePercent(context, MEMORY_SHARE).build().also { memory = it } }
        .diskCache { disk }
        .crossfade(true)
        .apply { extras[Extras.Key.httpHeaders] = NetworkHeaders.Builder().set(HttpHeaders.Accept, ACCEPT_IMAGES).build() }
        .build()

    companion object {
        /** Of the memory the system gives the app. Android and iOS both end an app that takes too much. */
        const val MEMORY_SHARE: Double = 0.2

        /** Some hundreds of pictures. The least recently used one goes first. */
        const val DISK_BYTES: Long = 100L * 1024 * 1024
        private const val DISK_FOLDER = "images"

        /** As browsers ask for one. Debug builds know an image by it and leave it out of Chucker (`SkipImages`). */
        private const val ACCEPT_IMAGES = "image/*,*/*;q=0.8"
    }
}

/** Coil also keeps a 404 or a 500, and a picture that was missing for a moment would stay missing. */
@OptIn(ExperimentalCoilApi::class)
private object KeepOnlyPictures : CacheStrategy by CacheStrategy.DEFAULT {
    override suspend fun write(
        cacheResponse: NetworkResponse?,
        networkRequest: NetworkRequest,
        networkResponse: NetworkResponse,
        options: Options,
    ): WriteResult = when {
        HttpStatusCode.fromValue(networkResponse.code).isSuccess() ->
            CacheStrategy.DEFAULT.write(cacheResponse, networkRequest, networkResponse, options)

        else -> WriteResult.DISABLED
    }
}