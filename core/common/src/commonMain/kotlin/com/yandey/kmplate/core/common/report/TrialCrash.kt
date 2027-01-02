package com.yandey.kmplate.core.common.report

/** TRIAL ONLY (KMP-8401), removed before this is merged: failures that start in shared code. */
object TrialCrash {
    /** Never returns. */
    fun crash(): Nothing = try {
        readNumber("not a number")
    } catch (e: NumberFormatException) {
        throw IllegalStateException("Trial: uncaught in commonMain", e)
    }

    /** One caught error. */
    fun report() {
        UnexpectedFailures.report(IllegalStateException("Trial: caught in commonMain"))
    }

    private fun readNumber(text: String): Nothing = error("No number: ${text.toInt()}")
}