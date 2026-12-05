package com.yandey.kmplate.di

import org.koin.core.annotation.Module

/** Release builds inspect nothing: no Chucker classes ship (ADR 0006). The debug source set has the real module. */
@Module
class NetworkInspectionModule