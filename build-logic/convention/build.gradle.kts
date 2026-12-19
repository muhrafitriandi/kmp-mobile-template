import org.gradle.api.provider.Provider
import org.gradle.plugin.use.PluginDependency
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    `kotlin-dsl`
    alias(libs.plugins.ktlint)
}

group = "com.yandey.kmplate.buildlogic"

val jvmTarget: String = libs.versions.project.jvm.target.get()

java {
    toolchain.languageVersion = JavaLanguageVersion.of(jvmTarget)
}

kotlin {
    compilerOptions.jvmTarget = JvmTarget.fromTarget(jvmTarget)
}

dependencies {
    compileOnly(libs.android.gradle.plugin)
    compileOnly(libs.kotlin.gradle.plugin)
    compileOnly(libs.compose.compiler.gradle.plugin)
    compileOnly(libs.compose.multiplatform.gradle.plugin)
    compileOnly(libs.ksp.gradle.plugin)
    compileOnly(libs.room.gradle.plugin)
    compileOnly(libs.koin.compiler.gradle.plugin)
    compileOnly(libs.buildkonfig.gradle.plugin)
    compileOnly(libs.ktlint.gradle.plugin)
    compileOnly(libs.detekt.gradle.plugin)
    compileOnly(libs.kover.gradle.plugin)
    compileOnly(libs.dokka.gradle.plugin)
    compileOnly(libs.test.retry.gradle.plugin)
    compileOnly(libs.androidx.baselineprofile.gradle.plugin)

    testImplementation(libs.kotlin.test)
}

tasks.test {
    useJUnitPlatform()
}

/** Registers a convention plugin under the id declared in the version catalog (single source of truth). */
fun NamedDomainObjectContainer<PluginDeclaration>.convention(alias: Provider<PluginDependency>, pluginClass: String) {
    val pluginId = alias.get().pluginId
    register(pluginId) {
        id = pluginId
        implementationClass = "com.yandey.kmplate.convention.plugin.$pluginClass"
    }
}

gradlePlugin {
    plugins {
        with(libs.plugins.convention) {
            convention(kmp.library, "KmpLibraryConventionPlugin")
            convention(cmp.library, "CmpLibraryConventionPlugin")
            convention(cmp.feature, "CmpFeatureConventionPlugin")
            convention(cmp.application, "CmpApplicationConventionPlugin")
            convention(android.application.asProvider(), "AndroidApplicationConventionPlugin")
            convention(android.application.compose, "AndroidApplicationComposeConventionPlugin")
            convention(serialization, "SerializationConventionPlugin")
            convention(android.device.test, "AndroidDeviceTestConventionPlugin")
            convention(compose.ui.test, "ComposeUiTestConventionPlugin")
            convention(room, "RoomConventionPlugin")
            convention(koin, "KoinConventionPlugin")
            convention(buildkonfig, "BuildKonfigConventionPlugin")
            convention(environment, "EnvironmentConventionPlugin")
            convention(ktlint, "KtlintConventionPlugin")
            convention(detekt, "DetektConventionPlugin")
            convention(konsist, "KonsistConventionPlugin")
            convention(coverage, "CoverageConventionPlugin")
            convention(spec.parity, "SpecParityConventionPlugin")
            convention(documentation, "DocumentationConventionPlugin")
            convention(baselineprofile, "BaselineProfileConventionPlugin")
        }
    }
}

tasks.validatePlugins {
    enableStricterValidation = true
    failOnWarning = true
}