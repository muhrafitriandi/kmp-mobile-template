package com.yandey.kmplate.core.database.publishers

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey

/**
 * One row of `publisher`. Replace the columns with yours before the first release: a column added later needs a version bump.
 *
 * @property id The row id, from the source that owns the data.
 * @property title What the row shows.
 * @property updatedAtMillis When the row was last written, in epoch millis.
 */
@Entity(tableName = "publisher")
data class PublisherEntity(
    @PrimaryKey val id: Long,
    val title: String,
    @ColumnInfo(name = "updated_at_millis") val updatedAtMillis: Long,
)