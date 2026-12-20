package com.yandey.kmplate.feature.backgroundtasks.data.di

import com.yandey.kmplate.core.background.PeriodicTask
import com.yandey.kmplate.feature.backgroundtasks.data.background.DemoTasks
import org.koin.core.annotation.Single

/** The sample's periodic task, declared like any feature's (`BackgroundWork.start()` schedules it at launch). */
@Single
fun demoCleanupTask(): PeriodicTask = PeriodicTask(DemoTasks.Cleanup, every = DemoTasks.CLEANUP_EVERY)