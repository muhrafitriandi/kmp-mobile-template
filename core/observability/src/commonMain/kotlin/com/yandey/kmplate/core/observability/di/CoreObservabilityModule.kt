package com.yandey.kmplate.core.observability.di

import co.touchlab.kermit.Logger
import co.touchlab.kermit.Severity
import com.yandey.kmplate.core.common.environment.EnvironmentConfig
import com.yandey.kmplate.core.observability.CoreObservabilityEnvironment
import com.yandey.kmplate.core.observability.createAppLogger
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Single

/** The Koin module of `core:observability`: the logger, analytics and crash reporting. */
@Module
@ComponentScan("com.yandey.kmplate.core.observability")
@Configuration
class CoreObservabilityModule {
    /** Debug in dev, Info in qa, Warn in prod (`<ENV>_CORE_OBSERVABILITY_MIN_LOG_SEVERITY_STRING`): release builds don't log debug lines. */
    @Single
    fun logger(@Provided environment: EnvironmentConfig): Logger = createAppLogger(minSeverity = parseSeverity(CoreObservabilityEnvironment(environment).minLogSeverity))
}

internal fun parseSeverity(value: String): Severity = Severity.entries.firstOrNull { it.name == value }
    ?: error("Unknown MIN_LOG_SEVERITY \"$value\"; use one of ${Severity.entries.joinToString()}")