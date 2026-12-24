package com.yandey.kmplate.core.presentation.state

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.presentation.error.toMessage
import com.yandey.kmplate.core.presentation.text.UiText
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class LoadStateTest {
    @Test
    fun aValue_isContent_andNullOrAnEmptyValue_isEmpty() {
        loadStateOf("a") shouldBe LoadState.Content("a")
        loadStateOf<String>(null) shouldBe LoadState.Empty
        loadStateOf(emptyList<Int>(), isEmpty = { it.isEmpty() }) shouldBe LoadState.Empty
        loadStateOf(listOf(1), isEmpty = { it.isEmpty() }) shouldBe LoadState.Content(listOf(1))
    }

    @Test
    fun aResult_mapsSuccessToContentOrEmpty_andFailureToAnError() {
        val success: Result<List<Int>, DataError> = Result.Success(listOf(1))
        val emptySuccess: Result<List<Int>, DataError> = Result.Success(emptyList())
        val failure: Result<List<Int>, DataError> = Result.Failure(DataError.Network.NO_INTERNET)

        success.toLoadState({ it.isEmpty() }, DataError::toMessage) shouldBe LoadState.Content(listOf(1))
        emptySuccess.toLoadState({ it.isEmpty() }, DataError::toMessage) shouldBe LoadState.Empty
        // Without isEmpty, only null is empty: an empty list is content the screen chose to show as such.
        emptySuccess.toLoadState(toMessage = DataError::toMessage) shouldBe LoadState.Content(emptyList())
        failure.toLoadState(toMessage = DataError::toMessage) shouldBe LoadState.Error(DataError.Network.NO_INTERNET.toMessage())
    }

    @Test
    fun aFeatureError_usesItsOwnMapper() {
        val failure: Result<String?, DataError> = Result.Failure(DataError.Local.NOT_FOUND)

        failure.toLoadState { UiText.Dynamic("gone") } shouldBe LoadState.Error(UiText.Dynamic("gone"))
    }

    @Test
    fun anObservedFlow_isContentOrEmpty_andNeverEmitsLoading() = runTest {
        flowOf("a", null, "b").asLoadState().toList() shouldBe listOf(LoadState.Content("a"), LoadState.Empty, LoadState.Content("b"))
    }

    @Test
    fun contentOrNull_returnsTheValueOfContentOnly() {
        LoadState.Content(1).contentOrNull() shouldBe 1
        LoadState.Loading.contentOrNull().shouldBeNull()
        LoadState.Empty.contentOrNull().shouldBeNull()
        LoadState.Error(UiText.Dynamic("x")).contentOrNull().shouldBeNull()
    }

    @Test
    fun localRows_areContent_orWaitForARunningRefresh_orKeepItsError_orAreEmpty() {
        val error = LoadState.Error(UiText.Dynamic("offline"))

        LoadState.Loading.withLocalRows(listOf(1), refreshing = true) shouldBe LoadState.Content(listOf(1))
        error.withLocalRows(listOf(1), refreshing = false) shouldBe LoadState.Content(listOf(1))
        LoadState.Loading.withLocalRows(emptyList<Int>(), refreshing = true) shouldBe LoadState.Loading
        LoadState.Loading.withLocalRows(emptyList<Int>(), refreshing = false) shouldBe LoadState.Loading // its refresh hasn't started
        LoadState.Content(listOf(1)).withLocalRows(emptyList(), refreshing = true) shouldBe LoadState.Loading
        error.withLocalRows(emptyList<Int>(), refreshing = false) shouldBe error
        LoadState.Content(listOf(1)).withLocalRows(emptyList(), refreshing = false) shouldBe LoadState.Empty
    }

    @Test
    fun aLocalValue_isContent_andNoValue_keepsWhatIsShown_exceptContentThatIsGone() {
        val error = LoadState.Error(UiText.Dynamic("offline"))

        LoadState.Loading.withLocalValue("a") shouldBe LoadState.Content("a")
        error.withLocalValue("a") shouldBe LoadState.Content("a")
        LoadState.Loading.withLocalValue<String>(null) shouldBe LoadState.Loading
        error.withLocalValue(null) shouldBe error
        LoadState.Empty.withLocalValue<String>(null) shouldBe LoadState.Empty
        LoadState.Content("a").withLocalValue(null) shouldBe LoadState.Empty
    }

    @Test
    fun aRefresh_showsLoadingUnlessContentIsShown_andEndsInEmptyWhenNothingArrived() {
        val error = LoadState.Error(UiText.Dynamic("offline"))

        LoadState.Empty.withRefresh(busy = true) shouldBe LoadState.Loading
        error.withRefresh(busy = true) shouldBe LoadState.Loading
        LoadState.Content(1).withRefresh(busy = true) shouldBe LoadState.Content(1)
        LoadState.Loading.withRefresh(busy = false) shouldBe LoadState.Empty
        error.withRefresh(busy = false) shouldBe error
        LoadState.Content(1).withRefresh(busy = false) shouldBe LoadState.Content(1)
    }
}