package com.yandey.kmplate.core.common.di

import com.yandey.kmplate.core.common.coroutines.AppDispatchers
import com.yandey.kmplate.core.common.coroutines.ApplicationScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single
import kotlin.time.Clock

/** The Koin module of `core:common`: the dispatchers, the clock and the [ApplicationScope]. */
@Module
@ComponentScan("com.yandey.kmplate.core.common")
@Configuration
class CoreCommonModule {
    /** Inject this, never `Clock.System`, so tests can control time (kmp-project-conventions golden rule 7). */
    @Single
    fun clock(): Clock = Clock.System

    /** Lives as long as the process: for work that must outlive a screen (StateFlow caches, connectivity). */
    @Single
    fun applicationScope(dispatchers: AppDispatchers): ApplicationScope = ApplicationScope(CoroutineScope(SupervisorJob() + dispatchers.default))
}