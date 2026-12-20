package com.yandey.kmplate.feature.registration.data.background

import com.yandey.kmplate.core.background.BackgroundTaskHandler
import com.yandey.kmplate.core.background.NoPayload
import com.yandey.kmplate.core.background.RetryPolicy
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