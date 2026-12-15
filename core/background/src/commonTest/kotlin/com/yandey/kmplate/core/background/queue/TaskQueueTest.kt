package com.yandey.kmplate.core.background.queue

import com.yandey.kmplate.core.background.ExistingTaskPolicy
import com.yandey.kmplate.core.background.TaskOutcome
import com.yandey.kmplate.core.background.TaskStatus
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class TaskQueueTest {
    private fun task(
        id: String,
        name: String = id,
        at: Long = 0,
        long: Boolean = false,
        network: Boolean = false,
        charging: Boolean = false,
        period: Long? = null,
    ) = QueuedTask(id, name, "test.type", "{}", earliestMillis = at, long = long, network = network, charging = charging, periodMillis = period)

    @Test
    fun keepLeavesThePendingTaskAndReplaceSwapsIt() {
        val queue = TaskQueue().enqueue(task("1", name = "a"), ExistingTaskPolicy.Keep)

        queue.enqueue(task("2", name = "a"), ExistingTaskPolicy.Keep).tasks.map { it.id } shouldContainExactly listOf("1")
        queue.enqueue(task("2", name = "a"), ExistingTaskPolicy.Replace).tasks.map { it.id } shouldContainExactly listOf("2")
    }

    @Test
    fun enqueueingAgainClearsTheLastOutcome() {
        val done = TaskQueue().enqueue(task("1", name = "a"), ExistingTaskPolicy.Keep).complete("1", TaskOutcome.Success, 0, 0)
        done.status("a") shouldBe TaskStatus.Succeeded

        done.enqueue(task("2", name = "a"), ExistingTaskPolicy.Keep).status("a") shouldBe TaskStatus.Pending
    }

    @Test
    fun aWindowClaimsDueTasksEarliestFirst() {
        val queue = TaskQueue(listOf(task("late", at = 20), task("early", at = 10), task("future", at = 99), task("long", at = 0, long = true)))

        val (claimedQueue, claimed) = queue.claim(Window.Refresh, nowMillis = 50)

        claimed.map { it.id } shouldContainExactly listOf("early", "late")
        claimedQueue.status("early") shouldBe TaskStatus.Running
        claimedQueue.status("future") shouldBe TaskStatus.Pending
        claimedQueue.claim(Window.Refresh, 50).second shouldBe emptyList()
    }

    @Test
    fun aProcessingWindowAlsoRunsShortTasks() {
        TaskQueue(listOf(task("short"), task("long", long = true))).claim(Window.Processing, 0).second.map { it.id } shouldContainExactly
            listOf("short", "long")
    }

    @Test
    fun aRetryWaitsWithTheNextAttempt() {
        val (queue, _) = TaskQueue(listOf(task("1"))).claim(Window.Refresh, 0)

        val retried = queue.complete("1", TaskOutcome.Retry("offline"), nowMillis = 100, retryDelayMillis = 30_000).tasks.single()

        retried.attempt shouldBe 2
        retried.earliestMillis shouldBe 30_100
        retried.running shouldBe false
    }

    @Test
    fun aOneTimeTaskLeavesTheQueueWithItsOutcome() {
        val queue = TaskQueue(listOf(task("1", name = "a"), task("2", name = "b")))

        queue.complete("1", TaskOutcome.Success, 0, 0).status("a") shouldBe TaskStatus.Succeeded
        queue.complete("2", TaskOutcome.Failure("broken"), 0, 0).status("b") shouldBe TaskStatus.Failed
        queue.complete("2", TaskOutcome.Failure("broken"), 0, 0).tasks.map { it.id } shouldContainExactly listOf("1")
    }

    @Test
    fun aPeriodicTaskIsDueAgainOnePeriodLaterWhateverTheOutcome() {
        val queue = TaskQueue(listOf(task("p", name = "p", period = 1_000)))

        queue.complete("p", TaskOutcome.Success, nowMillis = 5, retryDelayMillis = 0).tasks.single().earliestMillis shouldBe 1_005
        val failed = queue.complete("p", TaskOutcome.Failure("no"), nowMillis = 5, retryDelayMillis = 0)
        failed.tasks.single().earliestMillis shouldBe 1_005
        failed.finished["p"] shouldBe TaskStatus.Failed
        failed.status("p") shouldBe TaskStatus.Pending
    }

    @Test
    fun anOutcomeForAReplacedTaskIsIgnored() {
        val queue = TaskQueue(listOf(task("new", name = "a")))

        queue.complete("old", TaskOutcome.Success, 0, 0) shouldBe queue
    }

    @Test
    fun schedulingAPeriodicTaskAgainKeepsItsDueDateUnlessItChanged() {
        val queue = TaskQueue().schedulePeriodic(task("1", name = "p", at = 500, period = 1_000))

        queue.schedulePeriodic(task("2", name = "p", at = 0, period = 1_000)) shouldBe queue
        val changed = queue.schedulePeriodic(task("2", name = "p", at = 0, period = 2_000)).tasks.single()
        changed.id shouldBe "1"
        changed.earliestMillis shouldBe 500
        changed.periodMillis shouldBe 2_000
    }

    @Test
    fun cancelMarksOnlyQueuedTasks() {
        val queue = TaskQueue(listOf(task("1", name = "a"), task("2", name = "b")))

        queue.cancel("a").status("a") shouldBe TaskStatus.Cancelled
        queue.cancel("missing") shouldBe queue
        queue.cancelAll().let { all -> listOf(all.status("a"), all.status("b")) } shouldContainExactly listOf(TaskStatus.Cancelled, TaskStatus.Cancelled)
    }

    @Test
    fun releasePutsClaimedTasksBackWithTheSameAttempt() {
        val (claimed, _) = TaskQueue(listOf(task("1"), task("2"))).claim(Window.Refresh, 0)

        claimed.release(setOf("1")).let { listOf(it.status("1"), it.status("2")) } shouldContainExactly listOf(TaskStatus.Pending, TaskStatus.Running)
        claimed.release().tasks.none { it.running } shouldBe true
    }

    @Test
    fun eachWindowAsksForTheEarliestOfItsTasksAndTheUnionOfTheirNeeds() {
        val queue = TaskQueue(
            listOf(
                task("s", at = 40, network = true),
                task("l1", at = 30, long = true, network = true),
                task("l2", at = 20, long = true, charging = true),
            ),
        )

        queue.nextRequest(Window.Refresh) shouldBe WindowRequest(earliestMillis = 40, network = true, charging = false)
        queue.nextRequest(Window.Processing) shouldBe WindowRequest(earliestMillis = 20, network = true, charging = true)
        TaskQueue(listOf(task("s"))).nextRequest(Window.Processing) shouldBe null
        TaskQueue().nextRequest(Window.Refresh) shouldBe null
    }
}