package com.yandey.kmplate.core.background

import kotlin.jvm.JvmInline

/**
 * The stable name of one kind of background work, e.g. `articles.refresh`. It is persisted by the platform (WorkManager,
 * the iOS queue), so it never changes once released: lowercase letters and digits, in parts joined by `.` or `-`.
 *
 * @property value The name.
 */
@JvmInline
value class TaskType(val value: String) {
    init {
        require(value.length <= MAX_LENGTH && PATTERN.matches(value)) {
            "TaskType \"$value\" must be lowercase letters and digits joined by '.' or '-', at most $MAX_LENGTH characters"
        }
    }

    override fun toString(): String = value

    private companion object {
        const val MAX_LENGTH = 64
        val PATTERN = Regex("[a-z0-9]+([.-][a-z0-9]+)*")
    }
}