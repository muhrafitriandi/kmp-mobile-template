package com.yandey.kmplate.feature.articles.data.background

import com.yandey.kmplate.core.background.NoPayload
import com.yandey.kmplate.core.background.TaskConstraints
import com.yandey.kmplate.core.background.TaskContext
import com.yandey.kmplate.core.background.TaskOutcome
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.feature.articles.data.di.articlesRefreshTask
import com.yandey.kmplate.feature.articles.domain.model.ArticlesError
import com.yandey.kmplate.feature.articles.testing.FakeArticleRepository
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.hours

class ArticleRefreshHandlerTest {
    private val repository = FakeArticleRepository()
    private val handler = ArticleRefreshHandler(repository)
    private val context = TaskContext(attempt = 1, runId = "run")

    @Test
    fun itRefreshesOnlyWhenStale() = runTest {
        handler.run(NoPayload, context) shouldBe TaskOutcome.Success

        repository.calls shouldContainExactly listOf(FakeArticleRepository.REFRESH_IF_STALE)
    }

    @Test
    fun noConnectionIsRetried() = runTest {
        repository.nextResult = Result.Failure(ArticlesError.Data(DataError.Network.NO_INTERNET))

        handler.run(NoPayload, context) shouldBe TaskOutcome.Retry("network NO_INTERNET")
    }

    @Test
    fun anApiErrorIsNotRetried() = runTest {
        repository.nextResult = Result.Failure(ArticlesError.Data(DataError.Api(code = "NOT_FOUND")))

        handler.run(NoPayload, context) shouldBe TaskOutcome.Failure("api NOT_FOUND")
    }

    @Test
    fun theDeclarationNeedsANetworkAndRunsAboutEverySixHours() {
        val task = articlesRefreshTask()

        task.definition shouldBe ArticleTasks.Refresh
        task.every shouldBe 6.hours
        task.constraints shouldBe TaskConstraints.Connected
        handler.definition.type.value shouldBe "articles.refresh"
    }
}