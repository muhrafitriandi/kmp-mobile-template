package com.yandey.kmplate.core.database.articles

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days

/** Reads for the UI are Flows; writes are suspend, and multi-step writes are one transaction (kmp-data-layer skill, "Room" section). */
@Dao
interface ArticleDao {
    /** Every listed article, in the server's order (not the ones fetched on their own). */
    @Query("SELECT * FROM articles WHERE position IS NOT NULL ORDER BY position")
    fun observeAll(): Flow<List<ArticleEntity>>

    /** The cached article [id], or null when it isn't cached. */
    @Query("SELECT * FROM articles WHERE id = :id")
    fun observeById(id: Long): Flow<ArticleEntity?>

    /** Where the list continues, or null before the first page is stored. */
    @Query("SELECT * FROM article_page_state WHERE id = ${ArticlePageStateEntity.SINGLE_ROW_ID}")
    fun observePageState(): Flow<ArticlePageStateEntity?>

    /** The current page state, read once. */
    @Query("SELECT * FROM article_page_state WHERE id = ${ArticlePageStateEntity.SINGLE_ROW_ID}")
    suspend fun pageState(): ArticlePageStateEntity?

    /** The cached article [id], read once; null when it isn't cached. */
    @Query("SELECT * FROM articles WHERE id = :id")
    suspend fun articleById(id: Long): ArticleEntity?

    /** Page 1 of a refresh: the list becomes exactly [articles]. Articles fetched on their own stay for [UNLISTED_FOR]. */
    @Transaction
    suspend fun replaceAll(articles: List<ArticleEntity>, state: ArticlePageStateEntity) {
        deleteListedAndOlderThan(state.refreshedAtMillis - UNLISTED_FOR.inWholeMilliseconds)
        upsert(articles)
        upsertPageState(state)
    }

    /** A further page: [articles] go after the cached ones (an article the server moved between pages is updated in place). */
    @Transaction
    suspend fun appendPage(articles: List<ArticleEntity>, state: ArticlePageStateEntity) {
        upsert(articles)
        upsertPageState(state)
    }

    /**
     * One article fetched on its own ([ArticleEntity.position] null): inserted, or updated in place. A listed article keeps
     * its place in the list. The others fetched on their own go after [UNLISTED_FOR], also when the list is never loaded again.
     */
    @Transaction
    suspend fun upsertOne(article: ArticleEntity) {
        deleteUnlistedOlderThan(article.storedAtMillis - UNLISTED_FOR.inWholeMilliseconds)
        upsert(listOf(article.copy(position = articleById(article.id)?.position)))
    }

    /** Empties the list, and deletes the articles fetched on their own that were stored before [millis]. Only [replaceAll] calls it. */
    @Query("DELETE FROM articles WHERE position IS NOT NULL OR stored_at_millis < :millis")
    suspend fun deleteListedAndOlderThan(millis: Long)

    /** Deletes the articles fetched on their own that were stored before [millis]. Only [upsertOne] calls it. */
    @Query("DELETE FROM articles WHERE position IS NULL AND stored_at_millis < :millis")
    suspend fun deleteUnlistedOlderThan(millis: Long)

    /** Inserts [articles], or updates the ones already cached. */
    @Upsert
    suspend fun upsert(articles: List<ArticleEntity>)

    /** Writes the one page-state row. */
    @Upsert
    suspend fun upsertPageState(state: ArticlePageStateEntity)

    /** The limit of [replaceAll] and [upsertOne]. */
    companion object {
        /** How long an article fetched on its own is kept. The list never replaces it, so nothing else would delete it. */
        val UNLISTED_FOR: Duration = 7.days
    }
}