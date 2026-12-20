package com.yandey.kmplate.convention.plugin

import com.yandey.kmplate.convention.env.registerEnvironmentAccessor
import org.gradle.api.Plugin
import org.gradle.api.Project

/**
 * A module that reads env values (`<ENV>_<SCOPE>_<NAME>_<TYPE>` in env.properties): its keys are validated, and it gets a
 * generated `<Scope>Environment` class with one typed property per key, read from the app's `EnvironmentConfig` (ADR 0024).
 */
class EnvironmentConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = target.registerEnvironmentAccessor()
}