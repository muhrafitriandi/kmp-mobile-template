package com.yandey.kmplate.startup

import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module

/** The `LaunchGate` that holds the first frame until the preloads are read (ADR 0023). */
@Module
@ComponentScan
@Configuration
class StartupModule