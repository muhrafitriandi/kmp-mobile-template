package com.yandey.kmplate.startup

import org.koin.mp.KoinPlatform

/**
 * For the Android splash screen (ADR 0023): true once the [LaunchGate] is open, so the first frame has every preloaded
 * value. Asking for it starts the preloads. `:androidApp` gets a plain condition and never sees the gate's types.
 */
fun launchGateOpen(): () -> Boolean {
    val gate = KoinPlatform.getKoin().get<LaunchGate>()
    return { gate.isOpen.value }
}