package com.yandey.kmplate.feature.articles.data.repository

import com.yandey.kmplate.core.common.file.LocalFile
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.database.articles.ArticleEntity
import com.yandey.kmplate.core.database.articles.ArticlePageStateEntity
import com.yandey.kmplate.feature.articles.data.local.ArticleLocalDataSource
import com.yandey.kmplate.feature.articles.data.remote.ArticleRemoteDataSource
import com.yandey.kmplate.feature.articles.data.remote.model.response.ArticleDto
import com.yandey.kmplate.feature.articles.data.remote.model.response.ArticlePageResponse
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlin.time.Instant

/**
 * Serves [total] articles in pages (with a search, those whose title contains it), and each of them (and any id up to
 * [lastId]) on its own, like the real API; [failWith] makes every call fail; [gate] holds calls until completed.
 */
internal class FakeArticleRemoteDataSource(
    private val total: Int = 45,
    private val lastId: Long = 100,
) : ArticleRemoteDataSource {
    val requestedOffsets = mutableListOf<Int>()
    val requestedSearches = mutableListOf<String?>()
    val requestedIds = mutableListOf<Long>()
    var failWith: DataError.Remote? = null
    var gate: CompletableDeferred<Unit>? = null
    var running = 0
    var maxRunning = 0

    override suspend fun fetchPage(
        offset: Int,
        limit: Int,
        search: String?,
    ): Result<ArticlePageResponse, DataError.Remote> {
        requestedOffsets += offset
        requestedSearches += search
        maxRunning = maxOf(maxRunning, ++running)
        try {
            gate?.await()
        } finally {
            running--
        }
        failWith?.let { return Result.Failure(it) }
        val matching = (1L..total).map(::dto).filter { search == null || it.title.contains(search, ignoreCase = true) }
        val next = if (offset + limit < matching.size) "https://api.test.local/v4/articles/?offset=${offset + limit}" else null
        return Result.Success(ArticlePageResponse(next = next, results = matching.drop(offset).take(limit)))
    }

    override suspend fun fetchArticle(id: Long): Result<ArticleDto, DataError.Remote> {
        requestedIds += id
        gate?.await()
        failWith?.let { return Result.Failure(it) }
        return if (id in 1..lastId) Result.Success(dto(id)) else Result.Failure(DataError.Network.NOT_FOUND)
    }

    override suspend fun downloadPicture(url: String, onProgress: (Float) -> Unit): Result<LocalFile, DataError> {
        onProgress(1f)
        return failWith?.let { Result.Failure(it) } ?: Result.Success(LocalFile("/downloads/1", url.substringAfterLast('/'), "image/jpeg", sizeBytes = 1))
    }
}

internal fun dto(id: Long, title: String = "Article $id") = ArticleDto(
    id = id,
    title = title,
    summary = "Summary $id",
    imageUrl = null,
    newsSite = "NASA",
    url = "https://example.com/$id",
    publishedAt = Instant.parse("2026-12-03T10:15:00Z"),
)

/** Room's behavior without Room: a replace drops the listed articles, an append upserts by id, one saved article keeps its place. */
internal class FakeArticleLocalDataSource : ArticleLocalDataSource {
    val articles = MutableStateFlow<List<ArticleEntity>>(emptyList())
    val state = MutableStateFlow<ArticlePageStateEntity?>(null)
    var failWith: DataError.Local? = null

    override fun observeArticles(): Flow<List<ArticleEntity>> = articles.map { rows -> rows.filter { it.position != null }.sortedBy { it.position } }

    override fun observeArticle(id: Long): Flow<ArticleEntity?> = articles.map { rows -> rows.firstOrNull { it.id == id } }

    override fun observePageState(): Flow<ArticlePageStateEntity?> = state

    override suspend fun pageState(): Result<ArticlePageStateEntity?, DataError.Local> = failWith?.let { Result.Failure(it) } ?: Result.Success(state.value)

    override suspend fun replaceAll(articles: List<ArticleEntity>, state: ArticlePageStateEntity): EmptyResult<DataError.Local> = write {
        this.articles.value = this.articles.value.filter { it.position == null && it.id !in articles.map(ArticleEntity::id) } + articles
        this.state.value = state
    }

    override suspend fun appendPage(articles: List<ArticleEntity>, state: ArticlePageStateEntity): EmptyResult<DataError.Local> = write {
        val ids = articles.map { it.id }.toSet()
        this.articles.value = this.articles.value.filterNot { it.id in ids } + articles
        this.state.value = state
    }

    override suspend fun storedAtMillis(id: Long): Result<Long?, DataError.Local> =
        failWith?.let { Result.Failure(it) } ?: Result.Success(articles.value.firstOrNull { it.id == id }?.storedAtMillis)

    override suspend fun saveArticle(article: ArticleEntity): EmptyResult<DataError.Local> = write {
        val stored = articles.value.firstOrNull { it.id == article.id }
        articles.value = articles.value.filterNot { it.id == article.id } + article.copy(position = stored?.position)
    }

    private fun write(block: () -> Unit): EmptyResult<DataError.Local> = failWith?.let { Result.Failure(it) } ?: Result.Success(block())
}