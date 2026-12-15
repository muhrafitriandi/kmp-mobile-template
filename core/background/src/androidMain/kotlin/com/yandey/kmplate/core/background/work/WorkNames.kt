package com.yandey.kmplate.core.background.work

import com.yandey.kmplate.core.background.TaskType
import com.yandey.kmplate.core.background.queue.uniqueName

/** WorkManager names, tags and input keys: what WorkManager persists for this app's tasks. */
internal object WorkNames {
    /** Every request of this app carries it, so `cancelAll` never touches another library's work. */
    const val APP_TAG = "kmplate.background"
    const val KEY_TYPE = "type"
    const val KEY_PAYLOAD = "payload"

    /** One pending task per type, or per type and key. */
    fun unique(type: TaskType, uniqueKey: String?): String = uniqueName(type, uniqueKey)
}