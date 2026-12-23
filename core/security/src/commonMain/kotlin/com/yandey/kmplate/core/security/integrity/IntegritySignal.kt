package com.yandey.kmplate.core.security.integrity

/**
 * Something about the device or the app that makes it easier to attack. A signal is a hint, not a proof: many users have
 * developer options on for a harmless reason, and someone who controls the device can hide every one of them (ADR 0031).
 */
enum class IntegritySignal {
    /** Android's developer options are on. iOS has no way to tell. */
    DEVELOPER_OPTIONS,

    /** A computer can control the device over USB (Android). */
    USB_DEBUGGING,

    /** A debugger is attached to the app right now. */
    DEBUGGER,

    /** The app runs on an emulator or a simulator. */
    EMULATOR,

    /** The device is rooted or jailbroken: other apps can read this app's files. */
    ROOTED,

    /** A tool that changes a running app (Frida, Xposed, Substrate) is loaded into this one. */
    HOOKED,

    /** The app isn't signed with the expected certificate: someone changed it and built it again (Android). */
    REPACKAGED,
}