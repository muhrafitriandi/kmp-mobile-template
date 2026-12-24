package com.yandey.kmplate.feature.publishers.domain.usecase

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.feature.publishers.domain.model.PublishersError
import com.yandey.kmplate.feature.publishers.testing.FakePublisherRepository
import com.yandey.kmplate.feature.publishers.testing.aPublisher
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class PublisherUseCasesTest {
    private val repository = FakePublisherRepository(listOf(aPublisher(id = 1)))

    @Test
    fun observe_readsTheRepository() = runTest {
        ObservePublishersUseCase(repository)().first() shouldBe listOf(aPublisher(id = 1))
    }

    @Test
    fun refresh_returnsTheRepositorysResult() = runTest {
        val failure = Result.Failure(PublishersError.Data(DataError.Network.NO_INTERNET))
        repository.nextResult = failure

        RefreshPublishersUseCase(repository)() shouldBe failure
        repository.calls shouldBe listOf(FakePublisherRepository.REFRESH)
    }
}