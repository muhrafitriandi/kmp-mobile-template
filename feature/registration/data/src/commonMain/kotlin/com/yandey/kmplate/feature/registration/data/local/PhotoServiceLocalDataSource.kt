package com.yandey.kmplate.feature.registration.data.local

import com.yandey.kmplate.core.common.file.LocalFile
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.network.connectivity.ConnectivityObserver
import com.yandey.kmplate.core.network.connectivity.ConnectivityStatus
import kotlinx.coroutines.delay
import org.koin.core.annotation.Factory
import kotlin.time.Duration.Companion.milliseconds
import kotlin.uuid.Uuid

/**
 * Stands in for a backend's "upload photo" endpoint (the sample has no backend, ADR 0013): nothing leaves the device. It
 * takes a while, reports its progress, and fails when the network goes away half way. A real app replaces it with a remote
 * data source: `safeApiCall { client.post(ProfileResource.Photo()) { fileBody(photo, onProgress = onProgress) } }`.
 */
@Factory
internal class PhotoServiceLocalDataSource(private val connectivity: ConnectivityObserver) {
    /** "Sends" [photo]; returns the server's name for it. */
    suspend fun send(photo: LocalFile, onProgress: (Float) -> Unit): Result<String, DataError> {
        repeat(STEPS) { step ->
            onProgress(step.toFloat() / STEPS)
            delay(STEP_TIME)
            if (connectivity.status.value == ConnectivityStatus.UNAVAILABLE) return Result.Failure(DataError.Network.NO_INTERNET)
        }
        onProgress(1f)
        return Result.Success("${Uuid.random()}.${photo.mimeType.substringAfterLast('/')}")
    }

    private companion object {
        const val STEPS = 20
        val STEP_TIME = 100.milliseconds
    }
}