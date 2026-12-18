package com.yandey.kmplate.feature.backgroundtasks.domain.model

/** Where a [DemoTask] is, in the sample's own words: the domain doesn't know `core:background`. */
enum class DemoTaskStatus { Idle, Pending, Running, Succeeded, Failed, Cancelled }