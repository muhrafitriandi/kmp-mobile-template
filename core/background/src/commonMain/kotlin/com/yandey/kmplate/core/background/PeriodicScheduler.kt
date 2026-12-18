package com.yandey.kmplate.core.background

import com.yandey.kmplate.core.common.result.EmptyResult

/**
 * Schedules a declared [PeriodicTask]. Internal on purpose: periodic work is declared as a Koin binding and scheduled by
 * `BackgroundWork.start()` at every launch, never from a call site. Scheduling again keeps the running one and applies
 * a changed interval.
 */
internal interface PeriodicScheduler {
    suspend fun schedule(task: PeriodicTask): EmptyResult<ScheduleError>
}