package com.yandey.kmplate.core.background

/** Every handler by its type. Two handlers for one type are a bug, so building the registry fails at start-up. */
internal class TaskRegistry(handlers: List<BackgroundTaskHandler<*>>) {
    private val byType: Map<TaskType, BackgroundTaskHandler<*>> = handlers.groupBy { it.definition.type }.mapValues { (type, found) ->
        require(found.size == 1) {
            "Task $type has ${found.size} handlers (${found.joinToString { it::class.simpleName.orEmpty() }}): one type, one handler"
        }
        found.single()
    }

    /** The definitions that have a handler. */
    val definitions: List<TaskDefinition<*>> = byType.values.map { it.definition }

    operator fun get(type: TaskType): BackgroundTaskHandler<*>? = byType[type]
}