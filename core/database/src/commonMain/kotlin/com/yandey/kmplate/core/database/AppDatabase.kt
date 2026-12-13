package com.yandey.kmplate.core.database

import androidx.room3.AutoMigration
import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import com.yandey.kmplate.core.database.articles.ArticleDao
import com.yandey.kmplate.core.database.articles.ArticleEntity
import com.yandey.kmplate.core.database.articles.ArticlePageStateEntity

/**
 * The app's one database. Every schema change bumps [AppDatabase]'s version with an auto-migration (or a manual `Migration`
 * when Room can't infer it) and a migration test; schemas are exported to `core/database/schemas`.
 * v1: articles. v2: article_page_state. // sample:articles
 */
@Database(
    entities = [ArticleEntity::class, ArticlePageStateEntity::class], // sample:articles
    version = 2, // sample:articles
    autoMigrations = [AutoMigration(from = 1, to = 2)], // sample:articles
    // shell:articles entities = [PlaceholderEntity::class],
    // shell:articles version = 1,
)
@ConstructedBy(AppDatabaseConstructor::class)
public abstract class AppDatabase : RoomDatabase() {
    // sample:start articles
    /** The articles feature's DAO. */
    public abstract fun articleDao(): ArticleDao
    // sample:end
}

/** Room's generated constructor for [AppDatabase]; Room writes the `actual`s. */
@Suppress("KotlinNoActualForExpect")
public expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase> {
    /** Creates the database instance; Room generates the body. */
    override fun initialize(): AppDatabase
}