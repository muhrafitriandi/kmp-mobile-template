package com.yandey.kmplate.feature.articles.data.local

import com.yandey.kmplate.core.database.articles.ArticleDao
import com.yandey.kmplate.core.database.articles.ArticleEntity
import com.yandey.kmplate.core.database.articles.ArticlePageStateEntity
import com.yandey.kmplate.core.database.safeDbCall
import org.koin.core.annotation.Factory

@Factory
internal class ArticleLocalDataSourceImpl(private val dao: ArticleDao) : ArticleLocalDataSource {
    override fun observeArticles() = dao.observeAll()

    override fun observeArticle(id: Long) = dao.observeById(id)

    override fun observePageState() = dao.observePageState()

    override suspend fun pageState() = safeDbCall { dao.pageState() }

    override suspend fun replaceAll(articles: List<ArticleEntity>, state: ArticlePageStateEntity) = safeDbCall { dao.replaceAll(articles, state) }

    override suspend fun appendPage(articles: List<ArticleEntity>, state: ArticlePageStateEntity) = safeDbCall { dao.appendPage(articles, state) }

    override suspend fun storedAtMillis(id: Long) = safeDbCall { dao.articleById(id)?.storedAtMillis }

    override suspend fun saveArticle(article: ArticleEntity) = safeDbCall { dao.upsertOne(article) }
}