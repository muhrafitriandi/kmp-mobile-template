package com.yandey.kmplate.di

import com.yandey.kmplate.core.background.BackgroundWork
import com.yandey.kmplate.core.common.coroutines.ApplicationScope
import com.yandey.kmplate.core.common.environment.EnvironmentConfig
import com.yandey.kmplate.core.common.report.CrashReporter
import com.yandey.kmplate.core.common.report.UnexpectedFailures
import com.yandey.kmplate.core.datastore.TemporaryFiles
import com.yandey.kmplate.core.observability.RemoteCrashReporting
import com.yandey.kmplate.core.observability.UncaughtExceptionReporter
import com.yandey.kmplate.core.platform.language.LanguageSetting
import com.yandey.kmplate.startup.LaunchGate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.core.Koin
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.module
import org.koin.plugin.module.dsl.startKoin

/**
 * Starts Koin with [environment], the values of the environment this build was made for (ADR 0024). Call it exactly
 * once per process: `Application.onCreate` on Android, with its flavor's `buildEnvironment`, and `iOSApp.init` on iOS
 * (Swift: `InitKoin_iosKt.doInitKoin()`). Never from a composable or `MainViewController`, which can run more than once.
 * [remoteCrashReporter] is the platform's crash reporting service; without one, reports are only logged. Then every uncaught
 * exception is logged, every failure an error boundary didn't expect goes to `CrashReporter` ([UnexpectedFailures], ADR
 * 0029), and background work starts
 * (WorkManager on Android, the BGTaskScheduler windows on iOS). Temporary files that are over are deleted (ADR 0044).
 */
fun initKoin(
    environment: EnvironmentConfig,
    remoteCrashReporter: CrashReporter? = null,
    config: KoinAppDeclaration? = null,
) {
    val koin = startKoinGraph(environment, remoteCrashReporter, config)
    koin.get<LanguageSetting>() // follows the app's activities from the first one on, and reads the user's language (ADR 0039)
    val launchGate = koin.get<LaunchGate>() // starts reading what the first frame needs, while the platform still opens its window (ADR 0023)
    koin.get<BackgroundWork>().start()
    koin.get<ApplicationScope>().launch {
        launchGate.isOpen.first { it } // the first frame doesn't wait for a cleanup
        koin.get<TemporaryFiles>().deleteExpired()
    }
}

/** The graph and the crash reporting without background work, which leaves the process: app UI tests start this one. */
internal fun startKoinGraph(
    environment: EnvironmentConfig,
    remoteCrashReporter: CrashReporter? = null,
    config: KoinAppDeclaration? = null,
): Koin = startKoin<KmplateApp> {
    // Only the platform's app knows these two, so what reads them takes them as @Provided.
    modules(
        module {
            single { environment }
            single { RemoteCrashReporting(remoteCrashReporter) }
        },
    )
    config?.invoke(this)
}.koin.also {
    it.get<UncaughtExceptionReporter>().install()
    UnexpectedFailures.sendTo(it.get<CrashReporter>())
}