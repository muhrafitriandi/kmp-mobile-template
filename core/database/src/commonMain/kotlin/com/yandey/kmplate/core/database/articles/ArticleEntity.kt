package com.yandey.kmplate.core.database.articles

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import com.yandey.kmplate.core.database.RowEnd
import com.yandey.kmplate.core.database.RowsLiveUntil

/**
 * One cached article. [position] keeps the server's order across pages; an article fetched on its own (a deep link to one
 * that isn't listed) has none, so the list doesn't show it. Times are epoch millis.
 *
 * @property id The server's id.
 * @property title The headline.
 * @property summary The short summary, possibly empty.
 * @property imageUrl The cover image, or null.
 * @property siteName The publishing site.
 * @property url The full article on the publisher's site.
 * @property publishedAtMillis When it was published, in epoch millis, or null when that isn't known.
 * @property position Its place in the server's order, or null when it was fetched on its own and isn't listed.
 * @property storedAtMillis When it was last stored from the server, in epoch millis (an article from the list: when the
 *   list was refreshed); 0 for one stored before version 5, which is stale.
 */
@RowsLiveUntil(RowEnd.REPLACED, RowEnd.TOO_OLD)
@Entity(tableName = "articles")
data class ArticleEntity(
    @PrimaryKey val id: Long,
    val title: String,
    val summary: String,
    @ColumnInfo(name = "image_url") val imageUrl: String?,
    @ColumnInfo(name = "site_name") val siteName: String,
    val url: String,
    @ColumnInfo(name = "published_at_millis") val publishedAtMillis: Long?,
    val position: Int?,
    @ColumnInfo(name = "stored_at_millis", defaultValue = "0") val storedAtMillis: Long,
)