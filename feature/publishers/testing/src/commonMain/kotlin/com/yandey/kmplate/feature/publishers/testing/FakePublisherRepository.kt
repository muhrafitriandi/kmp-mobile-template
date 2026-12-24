package com.yandey.kmplate.feature.publishers.testing

import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.feature.publishers.domain.model.Publisher
import com.yandey.kmplate.feature.publishers.domain.model.PublishersError
import com.yandey.kmplate.feature.publishers.domain.repository.PublisherRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectIndexed
import kotlinx.coroutines.flow.flow

/**
 * In-memory [PublisherRepository]. Set [publishers] to drive observers and [nextResult] to fail commands. [gate] (when set)
 * holds every command until completed, so a test can look at the in-between state. Records every command in [calls].
 */
class FakePublisherRepository(initial: List<Publisher> = emptyList()) : PublisherRepository {
    val publishers = MutableStateFlow(initial)
    var nextResult: EmptyResult<PublishersError> = Result.Success(Unit)
    var gate: CompletableDeferred<Unit>? = null

    /** When set, every read of [publishers] waits until it is completed: the local source answers after a fast refresh. */
    var readGate: CompletableDeferred<Unit>? = null

    /** When set, a running observer hears of a change only once it is completed, as with Room; a new one reads at once. */
    var changeGate: CompletableDeferred<Unit>? = null
    val calls = mutableListOf<String>()

    override fun observePublishers(): Flow<List<Publisher>> = flow {
        readGate?.await()
        publishers.collectIndexed { index, rows ->
            if (index > 0) changeGate?.await()
            emit(rows)
        }
    }

    override suspend fun refreshIfStale() = command(REFRESH_IF_STALE)

    override suspend fun refresh() = command(REFRESH)

    private suspend fun command(name: String): EmptyResult<PublishersError> {
        calls += name
        gate?.await()
        return nextResult
    }

    companion object {
        const val REFRESH = "refresh"
        const val REFRESH_IF_STALE = "refreshIfStale"
    }
}