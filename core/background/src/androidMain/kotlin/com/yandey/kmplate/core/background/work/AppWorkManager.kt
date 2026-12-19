package com.yandey.kmplate.core.background.work

import android.content.Context
import androidx.work.Configuration
import androidx.work.WorkManager
import com.yandey.kmplate.core.background.TaskRunner
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Single

/**
 * The app's WorkManager, initialized on demand with [TaskWorkerFactory] (the manifest removes the automatic
 * initializer). Initialized at launch by `BackgroundWork.start()`, so work the system wakes the process for finds it,
 * and by the first schedule call otherwise.
 */
@Single
internal class AppWorkManager(
    @Provided context: Context,
    runner: Lazy<TaskRunner>,
) {
    private val appContext = context.applicationContext
    private val factory = TaskWorkerFactory { runner.value }

    /** The initialized instance. */
    val instance: WorkManager by lazy {
        synchronized(LOCK) {
            if (!WorkManager.isInitialized()) {
                WorkManager.initialize(appContext, Configuration.Builder().setWorkerFactory(factory).build())
            }
        }
        WorkManager.getInstance(appContext)
    }

    private companion object {
        val LOCK = Any()
    }
}