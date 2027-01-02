package com.yandey.kmplate.feature.registration.data.background

import com.yandey.kmplate.core.background.BackgroundTaskHandler
import com.yandey.kmplate.core.background.NoPayload
import com.yandey.kmplate.core.background.PeriodicTask
import com.yandey.kmplate.core.background.RetryPolicy
import com.yandey.kmplate.core.background.TaskConstraints
import com.yandey.kmplate.core.background.TaskContext
import com.yandey.kmplate.core.background.TaskDefinition
import com.yandey.kmplate.core.background.TaskOutcome
import com.yandey.kmplate.core.background.TaskType
import com.yandey.kmplate.core.background.toTaskOutcome
import com.yandey.kmplate.core.common.sync.Outbox
import com.yandey.kmplate.core.common.sync.PendingWriteStore
import com.yandey.kmplate.feature.registration.data.sync.PROFILE_WRITES
import com.yandey.kmplate.feature.registration.data.sync.ProfileWriteSender
import kotlinx.serialization.serializer
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Single
import kotlin.time.Duration.Companion.hours

/** The registration's background work. Persisted by type: never rename one after release. */
internal object RegistrationTasks {
    /**
     * Sends the profiles saved offline, once the network is back (ADR 0027). Scheduled by each offline save; a failure a retry
     * can fix is retried with backoff, for about half a day.
     */
    val SendPendingProfiles: TaskDefinition<NoPayload> = TaskDefinition(
        type = TaskType("registration.send-pending-profiles"),
        payload = serializer<NoPayload>(),
        retry = RetryPolicy(maxAttempts = 12),
    )

    /**
     * Sends what is still queued after that, for example once the user is logged in again (ADR 0050). A type of its own: a
     * periodic task and a one-time task of the same type replace each other.
     */
    val SendLeftoverProfiles: TaskDefinition<NoPayload> = TaskDefinition(TaskType("registration.send-leftover-profiles"), serializer<NoPayload>())

    /** About every hour: a lower bound on both platforms, never a promise. */
    val SEND_LEFTOVERS_EVERY = 1.hours
}

/** Runs [RegistrationTasks.SendPendingProfiles]: the outbox sends every queued profile, oldest first. */
@Factory
internal class SendPendingProfilesHandler(
    private val store: PendingWriteStore,
    private val sender: ProfileWriteSender,
) : BackgroundTaskHandler<NoPayload> {
    override val definition = RegistrationTasks.SendPendingProfiles

    override suspend fun run(payload: NoPayload, context: TaskContext): TaskOutcome = Outbox(PROFILE_WRITES, store).sendPending(sender).toTaskOutcome()
}

/** Runs [RegistrationTasks.SendLeftoverProfiles]: the same as [SendPendingProfilesHandler], and nothing when the queue is empty. */
@Factory
internal class SendLeftoverProfilesHandler(
    private val store: PendingWriteStore,
    private val sender: ProfileWriteSender,
) : BackgroundTaskHandler<NoPayload> {
    override val definition = RegistrationTasks.SendLeftoverProfiles

    override suspend fun run(payload: NoPayload, context: TaskContext): TaskOutcome = Outbox(PROFILE_WRITES, store).sendPending(sender).toTaskOutcome()
}

/** Declared, not scheduled from a call site: `BackgroundWork.start()` schedules it again at every launch. */
@Single
internal class SendLeftoverProfilesTask :
    PeriodicTask by PeriodicTask(RegistrationTasks.SendLeftoverProfiles, every = RegistrationTasks.SEND_LEFTOVERS_EVERY, constraints = TaskConstraints.Connected)