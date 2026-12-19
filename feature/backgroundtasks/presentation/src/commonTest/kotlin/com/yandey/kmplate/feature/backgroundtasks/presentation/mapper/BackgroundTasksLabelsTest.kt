package com.yandey.kmplate.feature.backgroundtasks.presentation.mapper

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.designsystem.component.StatusTone
import com.yandey.kmplate.core.presentation.error.toMessage
import com.yandey.kmplate.feature.backgroundtasks.domain.model.BackgroundTasksError
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTask
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTaskStatus
import com.yandey.kmplate.feature.backgroundtasks.domain.model.RunOutcome
import com.yandey.kmplate.feature.backgroundtasks.presentation.model.TimerPhase
import io.kotest.matchers.collections.shouldBeUnique
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class BackgroundTasksLabelsTest {
    @Test
    fun everyTaskHasItsOwnTitleAndBody() {
        DemoTask.entries.map { it.title }.shouldBeUnique()
        DemoTask.entries.map { it.body }.shouldBeUnique()
    }

    @Test
    fun everyStatusAndOutcomeHasItsOwnLabel() {
        DemoTaskStatus.entries.map { it.label }.shouldBeUnique()
        RunOutcome.entries.map { it.label }.shouldBeUnique()
        TimerPhase.entries.map { it.label }.shouldBeUnique()
    }

    @Test
    fun tonesFollowTheMeaning() {
        DemoTaskStatus.entries.associateWith { it.tone } shouldBe mapOf(
            DemoTaskStatus.Idle to StatusTone.Neutral,
            DemoTaskStatus.Pending to StatusTone.Warning,
            DemoTaskStatus.Running to StatusTone.Info,
            DemoTaskStatus.Succeeded to StatusTone.Success,
            DemoTaskStatus.Failed to StatusTone.Error,
            DemoTaskStatus.Cancelled to StatusTone.Neutral,
        )
        RunOutcome.entries.associateWith { it.tone } shouldBe mapOf(
            RunOutcome.Succeeded to StatusTone.Success,
            RunOutcome.Retried to StatusTone.Warning,
            RunOutcome.Failed to StatusTone.Error,
            RunOutcome.Cancelled to StatusTone.Neutral,
        )
        TimerPhase.entries.associateWith { it.tone } shouldBe mapOf(
            TimerPhase.Counting to StatusTone.Info,
            TimerPhase.Finished to StatusTone.Success,
            TimerPhase.Cancelled to StatusTone.Neutral,
            TimerPhase.Stopped to StatusTone.Warning,
        )
    }

    @Test
    fun everyRefusalHasItsOwnMessage_andADataErrorUsesTheSharedOne() {
        BackgroundTasksError.Refusal.entries.map { BackgroundTasksError.NotScheduled(it).toMessage() }.shouldBeUnique()
        BackgroundTasksError.Data(DataError.Local.DISK_FULL).toMessage() shouldBe DataError.Local.DISK_FULL.toMessage()
    }
}