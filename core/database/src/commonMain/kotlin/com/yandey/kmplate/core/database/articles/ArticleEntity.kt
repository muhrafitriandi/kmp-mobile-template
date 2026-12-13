package com.yandey.kmplate.core.database.articles

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey

/** One cached article. [position] keeps the server's order across pages; times are epoch millis. */
@Entity(tableName = "articles")
public data class ArticleEntity(
    @PrimaryKey val id: Long,
    val title: String,
    val summary: String,
    @ColumnInfo(name = "image_url") val imageUrl: String?,
    @ColumnInfo(name = "site_name") val siteName: String,
    val url: String,
    @ColumnInfo(name = "published_at_millis") val publishedAtMillis: Long,
    val position: Int,
)