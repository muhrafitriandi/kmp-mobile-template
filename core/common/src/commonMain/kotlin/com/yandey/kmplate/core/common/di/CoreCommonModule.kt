package com.yandey.kmplate.core.common.di

import com.yandey.kmplate.core.common.coroutines.AppDispatchers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module
import org.koin.core.annotation.Named
import org.koin.core.annotation.Single
import kotlin.time.Clock

@Module
@ComponentScan("com.yandey.kmplate.core.common")
@Configuration
class CoreCommonModule {
    /** Inject this, never `Clock.System`, so tests can control time (kmp-project-conventions golden rule 7). */
    @Single
    fun clock(): Clock = Clock.System

    /** Lives as long as the process: for work that must outlive a screen (StateFlow caches, connectivity). */
    @Single
    @Named(KoinQualifiers.APP_SCOPE)
    fun appScope(dispatchers: AppDispatchers): CoroutineScope = CoroutineScope(SupervisorJob() + dispatchers.default)
}

/** Qualifier names, so a definition and its injection point can't drift apart. */
object KoinQualifiers {
    const val APP_SCOPE = "app_scope"

    /** `DataStore<AppSettingsPreferences>` (feature:settings): Koin can't tell one `DataStore<T>` from another. */
    const val APP_SETTINGS_STORE = "app_settings_store"
}