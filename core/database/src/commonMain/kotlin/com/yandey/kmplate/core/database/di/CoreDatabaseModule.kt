package com.yandey.kmplate.core.database.di
import com.yandey.kmplate.core.database.AppDatabase
import com.yandey.kmplate.core.database.DatabaseFactory
import com.yandey.kmplate.core.database.DatabaseFiles
import com.yandey.kmplate.core.database.articles.ArticleDao
import com.yandey.kmplate.core.database.backgroundtasks.TaskEventDao
import com.yandey.kmplate.core.database.backgroundtasks.TimerRunDao
import com.yandey.kmplate.core.database.publishers.PublisherDao
import com.yandey.kmplate.core.database.sync.PendingWriteDao
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single

/** The app's `AppDatabase`, opened by the platform's [DatabaseFactory], and its DAOs, one provider per DAO. */
@Module
@ComponentScan("com.yandey.kmplate.core.database")
@Configuration
class CoreDatabaseModule {
    /** The app's one database by default (ADR 0026). */
    @Single
    fun appDatabase(factory: DatabaseFactory): AppDatabase = factory.create(DatabaseFiles.APP_DATABASE)

    /** The outbox's queue, bound to `PendingWriteStore` by `RoomPendingWriteStore`. */
    @Single
    fun pendingWriteDao(database: AppDatabase): PendingWriteDao = database.pendingWriteDao()

    // sample:start articles

    /** The articles feature's DAO. */
    @Single
    fun articleDao(database: AppDatabase): ArticleDao = database.articleDao()
    // sample:end

    // sample:start backgroundtasks

    /** The background-tasks sample's DAO. */
    @Single
    fun taskEventDao(database: AppDatabase): TaskEventDao = database.taskEventDao()

    /** The background-tasks sample's timer DAO. */
    @Single
    fun timerRunDao(database: AppDatabase): TimerRunDao = database.timerRunDao()
    // sample:end

    // sample:start publishers

    /** The publishers sample's DAO. */
    @Single
    fun publisherDao(database: AppDatabase): PublisherDao = database.publisherDao()
    // sample:end
}