package com.yandey.kmplate.di

import com.yandey.kmplate.core.common.coroutines.ApplicationScope
import com.yandey.kmplate.core.common.report.TrialCrash
import kotlinx.coroutines.launch
import org.koin.mp.KoinPlatform

/** TRIAL ONLY (KMP-8401): fails the way [kind] says, without a tap, for the simulator in CI. */
fun startTrial(kind: String) {
    when (kind) {
        "crash" -> TrialCrash.crash()
        "coroutine" -> KoinPlatform.getKoin().get<ApplicationScope>().launch { TrialCrash.crash() }
        "error" -> TrialCrash.report()
    }
}