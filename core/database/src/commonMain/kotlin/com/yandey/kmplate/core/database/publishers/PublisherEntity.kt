package com.yandey.kmplate.core.database.publishers

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey

/**
 * One cached publisher. The API names them and gives no ids, so the name is the key.
 *
 * @property name The publisher's name.
 * @property storedAtMillis When the list was last loaded from the server, in epoch millis: the same for every row.
 */
@Entity(tableName = "publisher")
data class PublisherEntity(
    @PrimaryKey val name: String,
    @ColumnInfo(name = "stored_at_millis") val storedAtMillis: Long,
)