package com.yandey.kmplate.core.database.articles

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import com.yandey.kmplate.core.database.RowEnd
import com.yandey.kmplate.core.database.RowsLiveUntil

/**
 * Where the article list continues: one row ([id] is always [SINGLE_ROW_ID]), written in the same transaction as the items it
 * describes. [nextOffset] is null once the end is reached; [refreshedAtMillis] is when page 1 was last loaded.
 *
 * @property id Always [SINGLE_ROW_ID].
 * @property nextOffset The offset of the next page, or null at the end.
 * @property refreshedAtMillis When page 1 was last loaded, in epoch millis.
 */
@RowsLiveUntil(RowEnd.REPLACED)
@Entity(tableName = "article_page_state")
data class ArticlePageStateEntity(
    @PrimaryKey val id: Int = SINGLE_ROW_ID,
    @ColumnInfo(name = "next_offset") val nextOffset: Int?,
    @ColumnInfo(name = "refreshed_at_millis") val refreshedAtMillis: Long,
) {
    /** The row id. */
    companion object {
        /** The id of the one row. */
        const val SINGLE_ROW_ID: Int = 0
    }
}