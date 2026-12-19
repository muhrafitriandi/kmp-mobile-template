package com.yandey.kmplate.core.database.di

import com.yandey.kmplate.core.database.AppDatabase
import com.yandey.kmplate.core.database.articles.ArticleDao
import com.yandey.kmplate.core.database.backgroundtasks.TaskRunLogDao
import com.yandey.kmplate.core.database.backgroundtasks.TimerRunDao
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single

/** The one `AppDatabase` (built in androidMain / iosMain) and its DAOs, one provider per DAO. */
@Module
@ComponentScan("com.yandey.kmplate.core.database")
@Configuration
class CoreDatabaseModule {
    // sample:start articles
    /** The articles feature's DAO. */
    @Single
    fun articleDao(database: AppDatabase): ArticleDao = database.articleDao()
    // sample:end

    // sample:start backgroundtasks

    /** The background-tasks sample's DAO. */
    @Single
    fun taskRunLogDao(database: AppDatabase): TaskRunLogDao = database.taskRunLogDao()

    /** The background-tasks sample's timer DAO. */
    @Single
    fun timerRunDao(database: AppDatabase): TimerRunDao = database.timerRunDao()
    // sample:end
}