package com.yandey.kmplate.feature.registration.data.local

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import kotlinx.coroutines.delay
import org.koin.core.annotation.Factory
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * Stands in for a backend's "is this username taken?" endpoint (the sample has no backend, ADR 0013): a fixed list, answered
 * after [LOOKUP_DELAY] so the form's checking state is visible. Replace it with a remote data source in a real app.
 */
@Factory
internal class TakenUsernamesLocalDataSource {
    suspend fun isTaken(username: String): Result<Boolean, DataError.Local> {
        delay(LOOKUP_DELAY)
        return Result.Success(username in TAKEN)
    }

    companion object {
        val TAKEN: Set<String> = setOf("astronaut", "spacenews", "mission_control", "kmplate_team")
        val LOOKUP_DELAY: Duration = 600.milliseconds
    }
}