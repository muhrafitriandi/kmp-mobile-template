package com.yandey.kmplate.core.database.di

import com.yandey.kmplate.core.database.AppDatabase
import com.yandey.kmplate.core.database.articles.ArticleDao
import com.yandey.kmplate.core.database.backgroundtasks.TaskEventDao
import com.yandey.kmplate.core.database.backgroundtasks.TimerRunDao
import org.koin.core.annotation.Single

// The one `AppDatabase` is built in androidMain / iosMain; one provider per DAO.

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