package com.yandey.kmplate.core.designsystem.component

import io.kotest.matchers.shouldBe
import kotlin.test.Test

/** Pure state rules of the 8d components: stepper bounds, step states, file kinds. */
class ComponentStateTest {
    @Test
    fun stepper_movesByTheStep_andStopsAtItsBounds() {
        stepValue(5, 1, min = 0, max = 10) shouldBe 6
        stepValue(10, 1, min = 0, max = 10) shouldBe 10
        stepValue(0, -1, min = 0, max = 10) shouldBe 0
        stepValue(20, 0, min = 0, max = 10) shouldBe 10
    }

    @Test
    fun stepper_neverOverflows_andSurvivesBoundsTheWrongWayRound() {
        stepValue(Int.MAX_VALUE, 1, min = 0, max = Int.MAX_VALUE) shouldBe Int.MAX_VALUE
        stepValue(Int.MIN_VALUE, -1, min = Int.MIN_VALUE, max = 0) shouldBe Int.MIN_VALUE
        stepValue(5, 0, min = 3, max = 1) shouldBe 3
    }

    @Test
    fun steps_beforeTheCurrentOneAreDone_andAfterItUpcoming() {
        (0..2).map { stepState(it, current = 1) } shouldBe listOf(StepState.Done, StepState.Current, StepState.Upcoming)
    }

    @Test
    fun fileKind_comesFromTheLastExtension_ignoringCase() {
        fileKind("Report.PDF") shouldBe FileKind.Pdf
        fileKind("trip.photo.jpeg") shouldBe FileKind.Image
        fileKind("brief.docx") shouldBe FileKind.Document
        fileKind(".zip") shouldBe FileKind.Archive
        fileKind("README") shouldBe FileKind.Other
        fileKind("notes.txt") shouldBe FileKind.Other
    }
}