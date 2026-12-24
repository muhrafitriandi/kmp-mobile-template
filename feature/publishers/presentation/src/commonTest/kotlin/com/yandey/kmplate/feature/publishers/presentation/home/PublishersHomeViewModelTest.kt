package com.yandey.kmplate.feature.publishers.presentation.home

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.presentation.error.toMessage
import com.yandey.kmplate.core.presentation.message.UserMessage
import com.yandey.kmplate.core.presentation.message.UserMessageController
import com.yandey.kmplate.core.presentation.state.LoadState
import com.yandey.kmplate.core.presentation.state.contentOrNull
import com.yandey.kmplate.core.testing.viewmodel.runViewModelTest
import com.yandey.kmplate.feature.publishers.domain.model.PublishersError
import com.yandey.kmplate.feature.publishers.domain.usecase.ObservePublishersUseCase
import com.yandey.kmplate.feature.publishers.domain.usecase.RefreshPublishersUseCase
import com.yandey.kmplate.feature.publishers.testing.FakePublisherRepository
import com.yandey.kmplate.feature.publishers.testing.aPublisher
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlin.test.Test

class PublishersHomeViewModelTest {
    private val repository = FakePublisherRepository()
    private val messages = UserMessageController()
    private val noInternet = PublishersError.Data(DataError.Network.NO_INTERNET)

    private fun viewModel() = PublishersHomeViewModel(ObservePublishersUseCase(repository), RefreshPublishersUseCase(repository), messages)

    @Test
    fun opening_showsTheLocalRows_andRefreshes() = runViewModelTest {
        repository.publishers.value = listOf(aPublisher(id = 1, title = "First"))

        val vm = viewModel()

        vm.state.value.publishers.contentOrNull()?.map { it.title } shouldBe listOf("First")
        repository.calls shouldBe listOf(FakePublisherRepository.REFRESH)
    }

    @Test
    fun onlyAPull_showsTheIndicator_notTheRefreshOnOpening() = runViewModelTest {
        repository.publishers.value = listOf(aPublisher(id = 1))
        repository.gate = CompletableDeferred()
        val vm = viewModel()

        vm.state.value.isRefreshing shouldBe true
        vm.state.value.isPullRefreshing shouldBe false

        vm.onEvent(PublishersHomeUiEvent.Refresh)
        vm.state.value.isPullRefreshing shouldBe true
        repository.gate?.complete(Unit)

        vm.state.value.isPullRefreshing shouldBe false
    }

    @Test
    fun nothingListed_isEmpty_onceTheRefreshEnds() = runViewModelTest {
        viewModel().state.value.publishers shouldBe LoadState.Empty
    }

    @Test
    fun aRefreshThatEndsBeforeTheLocalRead_staysLoading_untilTheRowsArrive() = runViewModelTest {
        repository.publishers.value = listOf(aPublisher(id = 1))
        repository.readGate = CompletableDeferred()
        val vm = viewModel()

        vm.state.value.publishers shouldBe LoadState.Loading
        repository.readGate?.complete(Unit)

        vm.state.value.publishers.contentOrNull()?.size shouldBe 1
    }

    @Test
    fun theFirstDownload_isShownWhenTheRefreshEnds_neverEmpty() = runViewModelTest {
        repository.gate = CompletableDeferred()
        repository.changeGate = CompletableDeferred() // Room hasn't told its running observers of the write yet
        val vm = viewModel()

        repository.publishers.value = listOf(aPublisher(id = 1))
        repository.gate?.complete(Unit)

        vm.state.value.publishers.contentOrNull()?.size shouldBe 1
    }

    @Test
    fun aFailedRefresh_withNothingListed_fillsTheScreen() = runViewModelTest {
        repository.nextResult = Result.Failure(noInternet)

        viewModel().state.value.publishers shouldBe LoadState.Error(DataError.Network.NO_INTERNET.toMessage())
    }

    @Test
    fun aFailedRefresh_overRows_isAMessage_andTheRowsStay() = runViewModelTest {
        repository.publishers.value = listOf(aPublisher(id = 1))
        val vm = viewModel()
        repository.nextResult = Result.Failure(noInternet)

        vm.onEvent(PublishersHomeUiEvent.Refresh)

        vm.state.value.publishers.contentOrNull()?.size shouldBe 1
        messages.current.first() shouldBe UserMessage(DataError.Network.NO_INTERNET.toMessage())
    }
}