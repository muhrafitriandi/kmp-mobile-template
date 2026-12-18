package com.yandey.kmplate.core.background.di

import com.yandey.kmplate.core.background.queue.TaskQueue
import com.yandey.kmplate.core.background.queue.TaskQueueFiles
import com.yandey.kmplate.core.background.queue.TaskQueueScheduler
import com.yandey.kmplate.core.background.queue.TaskQueueSerializer
import com.yandey.kmplate.core.background.queue.WindowSubmitter
import com.yandey.kmplate.core.datastore.KeyValueStore
import com.yandey.kmplate.core.datastore.KeyValueStoreFactory
import org.koin.core.annotation.Named
import org.koin.core.annotation.Single
import kotlin.time.Clock
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** The iOS task queue's file. Named by its file: Koin keys a binding by class, without `<…>`. */
@Single
@Named(TaskQueueFiles.QUEUE)
internal fun taskQueueStore(factory: KeyValueStoreFactory): KeyValueStore<TaskQueue> = factory.create(TaskQueueFiles.QUEUE, TaskQueueSerializer)

@OptIn(ExperimentalUuidApi::class)
@Single
internal fun taskQueueScheduler(
    @Named(TaskQueueFiles.QUEUE) store: KeyValueStore<TaskQueue>,
    submitter: WindowSubmitter,
    clock: Clock,
): TaskQueueScheduler = TaskQueueScheduler(store, submitter, clock) { Uuid.random().toString() }