package com.yandey.kmplate.core.background.work

import android.content.Context
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import com.yandey.kmplate.core.background.TaskRunner

/**
 * Creates [TaskWorker] with the runner from Koin. [runner] is read only when work runs, so scheduling never resolves
 * the handlers (a repository may both schedule work and be used by a handler). Other class names return `null`, so
 * WorkManager falls back to its default factory.
 */
internal class TaskWorkerFactory(private val runner: () -> TaskRunner) : WorkerFactory() {
    override fun createWorker(
        appContext: Context,
        workerClassName: String,
        workerParameters: WorkerParameters,
    ): ListenableWorker? = when (workerClassName) {
        TaskWorker::class.java.name -> TaskWorker(appContext, workerParameters, runner())
        else -> null
    }
}