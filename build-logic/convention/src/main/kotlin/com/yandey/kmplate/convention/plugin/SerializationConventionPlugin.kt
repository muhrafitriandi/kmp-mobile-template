package com.yandey.kmplate.convention.plugin

import com.yandey.kmplate.convention.applyPlugins
import com.yandey.kmplate.convention.kotlinMultiplatform
import com.yandey.kmplate.convention.library
import com.yandey.kmplate.convention.libs
import com.yandey.kmplate.convention.model.CatalogAliases.Libraries
import com.yandey.kmplate.convention.model.CatalogAliases.Plugins
import org.gradle.api.Plugin
import org.gradle.api.Project

/** Opt-in: kotlinx.serialization compiler plugin + JSON, for modules with `@Serializable` types (DTOs, route keys, stores). */
class SerializationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        applyPlugins(Plugins.KOTLIN_SERIALIZATION)

        kotlinMultiplatform {
            sourceSets.commonMain.dependencies {
                implementation(libs.library(Libraries.KOTLINX_SERIALIZATION_JSON))
            }
        }
    }
}