package com.yandey.kmplate.convention.android

import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import com.yandey.kmplate.convention.model.AppBuildType
import com.yandey.kmplate.convention.model.AppLaunch
import org.gradle.api.DefaultTask
import org.gradle.api.Project
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.TaskAction
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.register
import org.gradle.process.ExecOperations
import org.gradle.work.DisableCachingByDefault
import javax.inject.Inject

/** Starts an installed app's launcher activity on the connected device. Always runs: it has no outputs. */
@DisableCachingByDefault(because = "Starts an app on a device")
abstract class LaunchAppTask : DefaultTask() {
    @get:Input
    abstract val applicationId: Property<String>

    @get:Internal
    abstract val adb: RegularFileProperty

    @get:Inject
    abstract val execOperations: ExecOperations

    @TaskAction
    fun launch() {
        execOperations.exec {
            executable = adb.get().asFile.absolutePath
            args(AppLaunch.adbArguments(applicationId.get()))
        }
    }
}

/**
 * `runDebug`: `installDebug`, then launch. With `-Pbuildkonfig.flavor=<env>` this is how the shared `.run/` configurations
 * start DEV, QA or PROD without editing `gradle.properties`. Debug only: release has no install task until it's signed.
 */
internal fun Project.registerRunTasks() {
    val androidComponents = extensions.getByType<ApplicationAndroidComponentsExtension>()
    val adbExecutable = androidComponents.sdkComponents.adb
    androidComponents.onVariants(androidComponents.selector().withBuildType(AppBuildType.Debug.name)) { variant ->
        val variantName = variant.name.replaceFirstChar(Char::uppercase)
        tasks.register<LaunchAppTask>(AppLaunch.TASK_PREFIX + variantName) {
            group = AppLaunch.GROUP
            description = "Installs and launches the ${variant.name} build for the environment in -Pbuildkonfig.flavor."
            dependsOn(AppLaunch.INSTALL_TASK_PREFIX + variantName)
            applicationId.set(variant.applicationId)
            adb.set(adbExecutable)
        }
    }
}