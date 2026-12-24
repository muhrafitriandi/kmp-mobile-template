package com.yandey.kmplate.core.database.articles

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey

/**
 * One cached article. What it says is encrypted in [content]; the other columns are what the queries and the cache
 * lifetime need. [position] keeps the server's order across pages; an article fetched on its own (a deep link to one that
 * isn't listed) has none, so the list doesn't show it. Times are epoch millis.
 *
 * @property id The server's id.
 * @property content The title, summary, image, site and link, encrypted together by the articles feature (`EncryptedValue`).
 * @property publishedAtMillis When it was published, in epoch millis.
 * @property position Its place in the server's order, or null when it was fetched on its own and isn't listed.
 * @property storedAtMillis When it was last stored from the server, in epoch millis (an article from the list: when the
 *   list was refreshed).
 */
@Entity(tableName = "cached_articles")
data class ArticleEntity(
    @PrimaryKey val id: Long,
    val content: String,
    @ColumnInfo(name = "published_at_millis") val publishedAtMillis: Long,
    val position: Int?,
    @ColumnInfo(name = "stored_at_millis") val storedAtMillis: Long,
)