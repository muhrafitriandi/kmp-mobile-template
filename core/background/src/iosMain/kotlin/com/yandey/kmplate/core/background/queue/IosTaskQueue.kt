package com.yandey.kmplate.core.background.queue

import com.yandey.kmplate.core.datastore.KeyValueStore
import com.yandey.kmplate.core.datastore.KeyValueStoreFactory
import org.koin.core.annotation.Single
import kotlin.time.Clock
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** The iOS task queue's file: its own class, so Koin tells it from every other store without a name. Created once. */
@Single
internal class TaskQueueStore(factory: KeyValueStoreFactory) : KeyValueStore<TaskQueue> by factory.createPersistent(TaskQueueFiles.QUEUE, TaskQueueSerializer)

/** The iOS [TaskQueueScheduler]: the persisted queue, `BGTaskScheduler`'s windows and random task ids. */
@OptIn(ExperimentalUuidApi::class)
@Single(binds = [TaskQueueScheduler::class])
internal class IosTaskQueueScheduler(
    store: TaskQueueStore,
    submitter: WindowSubmitter,
    clock: Clock,
) : TaskQueueScheduler(store, submitter, clock, newId = { Uuid.random().toString() })