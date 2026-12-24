package com.yandey.kmplate.convention.android

import com.android.build.api.artifact.SingleArtifact
import com.android.build.api.variant.ApplicationVariant
import com.yandey.kmplate.convention.model.ProguardFiles
import com.yandey.kmplate.convention.model.ReadableClasses
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.kotlin.dsl.register
import java.util.Locale

/** Fails when a class of the app kept its name in a release build and [allowedClasses] doesn't say why. */
@CacheableTask
abstract class CheckReadableClassesTask : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val mapping: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val allowedClasses: RegularFileProperty

    @get:Input
    abstract val appPackage: Property<String>

    @get:OutputFile
    abstract val report: RegularFileProperty

    @TaskAction
    fun check() {
        val allowed = allowedClasses.get().asFile.readLines()
        val readable = mapping.get().asFile.useLines { ReadableClasses.find(it, appPackage.get(), allowed) }
        report.get().asFile.writeText(readable.joinToString("\n"))
        if (readable.isEmpty()) return
        throw GradleException(
            "${readable.size} class(es) keep their name in the release build:\n${readable.take(SHOWN).joinToString("\n") { "  $it" }}\n" +
                "Remove the rule that keeps them, or add them to ${allowedClasses.get().asFile.name} with the reason.",
        )
    }

    private companion object {
        const val SHOWN = 20
    }
}

/** Runs the check with every APK and AAB of the [variant], so no release leaves without it. */
internal fun Project.checkReadableClassesOf(variant: ApplicationVariant, appPackage: String) {
    val name = variant.name.replaceFirstChar { it.titlecase(Locale.ROOT) }
    val check = tasks.register<CheckReadableClassesTask>("check${name}ReadableClasses") {
        group = "verification"
        description = "Fails when a class of the app is still readable in ${variant.name}."
        mapping.set(variant.artifacts.get(SingleArtifact.OBFUSCATION_MAPPING_FILE))
        allowedClasses.set(layout.projectDirectory.file(ProguardFiles.READABLE_CLASSES))
        this.appPackage.set(appPackage)
        report.set(layout.buildDirectory.file("reports/readable-classes/${variant.name}.txt"))
    }
    val building = setOf("assemble$name", "bundle$name")
    tasks.matching { it.name in building }.configureEach { dependsOn(check) }
}