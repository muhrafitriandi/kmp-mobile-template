package com.yandey.kmplate.core.database.articles

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

/** Reads for the UI are Flows; writes are suspend, and multi-step writes are one transaction (kmp-data-layer skill, "Room" section). */
@Dao
public interface ArticleDao {
    /** Every cached article, in the server's order. */
    @Query("SELECT * FROM articles ORDER BY position")
    public fun observeAll(): Flow<List<ArticleEntity>>

    /** The cached article [id], or null when it isn't cached. */
    @Query("SELECT * FROM articles WHERE id = :id")
    public fun observeById(id: Long): Flow<ArticleEntity?>

    /** Where the list continues, or null before the first page is stored. */
    @Query("SELECT * FROM article_page_state WHERE id = ${ArticlePageStateEntity.SINGLE_ROW_ID}")
    public fun observePageState(): Flow<ArticlePageStateEntity?>

    /** The current page state, read once. */
    @Query("SELECT * FROM article_page_state WHERE id = ${ArticlePageStateEntity.SINGLE_ROW_ID}")
    public suspend fun pageState(): ArticlePageStateEntity?

    /** Page 1 of a refresh: the cache becomes exactly [articles]. */
    @Transaction
    public suspend fun replaceAll(articles: List<ArticleEntity>, state: ArticlePageStateEntity) {
        deleteAll()
        upsert(articles)
        upsertPageState(state)
    }

    /** A further page: [articles] go after the cached ones (an article the server moved between pages is updated in place). */
    @Transaction
    public suspend fun appendPage(articles: List<ArticleEntity>, state: ArticlePageStateEntity) {
        upsert(articles)
        upsertPageState(state)
    }

    /** Empties the article cache. Only [replaceAll] calls it. */
    @Query("DELETE FROM articles")
    public suspend fun deleteAll()

    /** Inserts [articles], or updates the ones already cached. */
    @Upsert
    public suspend fun upsert(articles: List<ArticleEntity>)

    /** Writes the one page-state row. */
    @Upsert
    public suspend fun upsertPageState(state: ArticlePageStateEntity)
}