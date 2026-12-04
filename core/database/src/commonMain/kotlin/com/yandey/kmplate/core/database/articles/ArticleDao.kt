package com.yandey.kmplate.core.database.articles

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

/** Reads for the UI are Flows; writes are suspend, and multi-step writes are one transaction (kmp-data-layer skill, "Room" section). */
@Dao
interface ArticleDao {
    @Query("SELECT * FROM articles ORDER BY position")
    fun observeAll(): Flow<List<ArticleEntity>>

    @Query("SELECT * FROM articles WHERE id = :id")
    fun observeById(id: Long): Flow<ArticleEntity?>

    @Query("SELECT * FROM article_page_state WHERE id = ${ArticlePageStateEntity.SINGLE_ROW_ID}")
    fun observePageState(): Flow<ArticlePageStateEntity?>

    @Query("SELECT * FROM article_page_state WHERE id = ${ArticlePageStateEntity.SINGLE_ROW_ID}")
    suspend fun pageState(): ArticlePageStateEntity?

    /** Page 1 of a refresh: the cache becomes exactly [articles]. */
    @Transaction
    suspend fun replaceAll(articles: List<ArticleEntity>, state: ArticlePageStateEntity) {
        deleteAll()
        upsert(articles)
        upsertPageState(state)
    }

    /** A further page: [articles] go after the cached ones (an article the server moved between pages is updated in place). */
    @Transaction
    suspend fun appendPage(articles: List<ArticleEntity>, state: ArticlePageStateEntity) {
        upsert(articles)
        upsertPageState(state)
    }

    @Query("DELETE FROM articles")
    suspend fun deleteAll()

    @Upsert
    suspend fun upsert(articles: List<ArticleEntity>)

    @Upsert
    suspend fun upsertPageState(state: ArticlePageStateEntity)
}