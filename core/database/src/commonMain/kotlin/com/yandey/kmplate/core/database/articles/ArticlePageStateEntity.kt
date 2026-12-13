package com.yandey.kmplate.core.database.articles

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey

/**
 * Where the article list continues: one row ([id] is always [SINGLE_ROW_ID]), written in the same transaction as the items it
 * describes. [nextOffset] is null once the end is reached; [refreshedAtMillis] is when page 1 was last loaded.
 */
@Entity(tableName = "article_page_state")
public data class ArticlePageStateEntity(
    @PrimaryKey val id: Int = SINGLE_ROW_ID,
    @ColumnInfo(name = "next_offset") val nextOffset: Int?,
    @ColumnInfo(name = "refreshed_at_millis") val refreshedAtMillis: Long,
) {
    public companion object {
        public const val SINGLE_ROW_ID: Int = 0
    }
}