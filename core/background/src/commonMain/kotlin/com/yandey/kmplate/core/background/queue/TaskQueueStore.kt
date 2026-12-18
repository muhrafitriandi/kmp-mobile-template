package com.yandey.kmplate.core.background.queue

import com.yandey.kmplate.core.datastore.JsonDataStoreSerializer

/** The queue's file. An unreadable file resets to an empty queue: the periodic tasks come back at the next launch. */
internal object TaskQueueSerializer : JsonDataStoreSerializer<TaskQueue>(TaskQueue(), TaskQueue.serializer())

internal object TaskQueueFiles {
    const val QUEUE = "background_queue.json"
}