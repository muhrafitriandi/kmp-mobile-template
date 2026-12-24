package com.yandey.kmplate.core.database.articles

import androidx.room3.DeleteTable
import androidx.room3.migration.AutoMigrationSpec
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * v6 → v7: the readable `articles` table makes way for `cached_articles`, whose content is encrypted. The old rows are a
 * cache, so they are dropped, not encrypted. The page state goes with them: it would call the empty list fresh.
 */
@DeleteTable(tableName = "articles")
class ArticlesV6ToV7 : AutoMigrationSpec {
    override suspend fun onPostMigrate(connection: SQLiteConnection) {
        connection.execSQL("DELETE FROM article_page_state")
    }
}