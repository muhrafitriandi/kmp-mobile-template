package com.yandey.kmplate.feature.articles.data.di

import com.yandey.kmplate.core.background.PeriodicTask
import com.yandey.kmplate.core.background.TaskConstraints
import com.yandey.kmplate.feature.articles.data.background.ArticleTasks
import org.koin.core.annotation.Single

/** Declared, not scheduled from a call site: `BackgroundWork.start()` schedules it again at every launch. */
@Single
fun articlesRefreshTask(): PeriodicTask = PeriodicTask(ArticleTasks.Refresh, every = ArticleTasks.REFRESH_EVERY, constraints = TaskConstraints.Connected)