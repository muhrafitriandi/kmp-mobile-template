package com.yandey.kmplate.feature.publishers.data.repository

import com.yandey.kmplate.core.common.result.Result
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class PublisherRepositoryImplTest {
    @Test
    fun startsEmpty_andRefreshSucceeds() = runTest {
        val repository = PublisherRepositoryImpl()

        repository.observePublishers().first() shouldBe emptyList()
        repository.refresh() shouldBe Result.Success(Unit)
    }
}