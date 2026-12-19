package com.yandey.kmplate.feature.backgroundtasks.domain.model

/** The sample's tasks, one per thing background work can do. */
enum class DemoTask {
    /** One-time work: pending, running, succeeded. */
    Once,

    /** Unique work: tapped again, it is kept or replaced ([UniquePolicy]). */
    Unique,

    /** Waits for a network connection and starts 30 s later. */
    WhenOnline,

    /** Asks for a retry twice, then succeeds: backoff and attempt numbers. */
    Flaky,

    /** Fails for good: no retry. */
    Broken,

    /** Counts to a minute, a second at a time, and saves each second: what a running task does, and where it got to. */
    Timer,

    /** The declared periodic task: prunes week-old events once a day. */
    Cleanup,
}

/** What tapping [DemoTask.Unique] again does to the pending one. */
enum class UniquePolicy {
    /** Keep the pending one; the tap does nothing. */
    Keep,

    /** Cancel the pending one and schedule a new one. */
    Replace,
}