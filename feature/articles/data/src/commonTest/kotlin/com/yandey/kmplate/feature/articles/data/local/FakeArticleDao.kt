package com.yandey.kmplate.feature.articles.data.local

import com.yandey.kmplate.core.database.articles.ArticleDao
import com.yandey.kmplate.core.database.articles.ArticleEntity
import com.yandey.kmplate.core.database.articles.ArticlePageStateEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** The rows as Room would store them, so a test can look at the cells. The multi-step writes are the real ones. */
internal class FakeArticleDao : ArticleDao {
    val rows = MutableStateFlow<List<ArticleEntity>>(emptyList())
    private val state = MutableStateFlow<ArticlePageStateEntity?>(null)

    override fun observeAll(): Flow<List<ArticleEntity>> = rows.map { all -> all.filter { it.position != null }.sortedBy { it.position } }

    override fun observeById(id: Long): Flow<ArticleEntity?> = rows.map { all -> all.firstOrNull { it.id == id } }

    override fun observePageState(): Flow<ArticlePageStateEntity?> = state

    override suspend fun pageState(): ArticlePageStateEntity? = state.value

    override suspend fun articleById(id: Long): ArticleEntity? = rows.value.firstOrNull { it.id == id }

    override suspend fun deleteListed() {
        rows.value = rows.value.filter { it.position == null }
    }

    override suspend fun upsert(articles: List<ArticleEntity>) {
        val ids = articles.map { it.id }.toSet()
        rows.value = rows.value.filterNot { it.id in ids } + articles
    }

    override suspend fun upsertPageState(state: ArticlePageStateEntity) {
        this.state.value = state
    }
}