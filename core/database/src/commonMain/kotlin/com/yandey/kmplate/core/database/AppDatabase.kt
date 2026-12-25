package com.yandey.kmplate.core.database
import androidx.room3.AutoMigration
import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import com.yandey.kmplate.core.database.articles.ArticleDao
import com.yandey.kmplate.core.database.articles.ArticleEntity
import com.yandey.kmplate.core.database.articles.ArticlePageStateEntity
import com.yandey.kmplate.core.database.backgroundtasks.BackgroundTasksV3ToV4
import com.yandey.kmplate.core.database.backgroundtasks.TaskEventDao
import com.yandey.kmplate.core.database.backgroundtasks.TaskEventEntity
import com.yandey.kmplate.core.database.backgroundtasks.TimerRunDao
import com.yandey.kmplate.core.database.backgroundtasks.TimerRunEntity
import com.yandey.kmplate.core.database.publishers.PublisherDao
import com.yandey.kmplate.core.database.publishers.PublisherEntity
import com.yandey.kmplate.core.database.sync.PendingWriteDao
import com.yandey.kmplate.core.database.sync.PendingWriteEntity

/**
 * The app's one database. Every schema change bumps [AppDatabase]'s version with an auto-migration (or a manual `Migration`
 * when Room can't infer it) and a migration test; schemas are exported to `core/database/schemas`.
 * v1: articles. v2: article_page_state. v3: task_run_log, v4: task_event in its place and timer_run (the background-tasks sample). // sample:articles
 * v5: articles.stored_at_millis, and articles.position nullable (an article fetched on its own isn't listed). // sample:articles
 * v6: pending_writes (the outbox, ADR 0027). // sample:articles
 * v7: publisher (the publishers sample). // sample:articles
 * v8: articles.published_at_millis nullable (an unknown date isn't 1970). // sample:articles
 */
@Database(
    // sample:start articles backgroundtasks publishers
    entities = [ArticleEntity::class, ArticlePageStateEntity::class, TaskEventEntity::class, TimerRunEntity::class, PendingWriteEntity::class, PublisherEntity::class],
    version = 8,
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4, spec = BackgroundTasksV3ToV4::class),
        AutoMigration(from = 4, to = 5),
        AutoMigration(from = 5, to = 6),
        AutoMigration(from = 6, to = 7),
        AutoMigration(from = 7, to = 8),
    ],
    // sample:end
    // shell:articles entities = [PlaceholderEntity::class, PendingWriteEntity::class],
    // shell:articles version = 1,
)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class AppDatabase : RoomDatabase() {
    /** The outbox's queue (ADR 0027), used through `PendingWriteStore`. */
    abstract fun pendingWriteDao(): PendingWriteDao

    // sample:start articles

    /** The articles feature's DAO. */
    abstract fun articleDao(): ArticleDao
    // sample:end

    // sample:start backgroundtasks

    /** The background-tasks sample's event DAO. */
    abstract fun taskEventDao(): TaskEventDao

    /** The background-tasks sample's timer DAO. */
    abstract fun timerRunDao(): TimerRunDao
    // sample:end

    // sample:start publishers

    /** The publishers sample's DAO. */
    abstract fun publisherDao(): PublisherDao
    // sample:end
}

/** Room's generated constructor for [AppDatabase]; Room writes the `actual`s. */
@Suppress("KotlinNoActualForExpect")
expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase> {
    /** Creates the database instance; Room generates the body. */
    override fun initialize(): AppDatabase
}