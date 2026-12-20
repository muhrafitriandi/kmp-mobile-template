package com.yandey.kmplate.convention.android

import com.yandey.kmplate.convention.model.ReleaseSigning
import org.gradle.api.GradleException
import org.gradle.api.Project
import java.util.Locale

/**
 * Stops [variantName]'s APK and AAB from being packaged with the debug key ([ReleaseSigning.debugKeyRefused]). It fails
 * when packaging runs, not while the build is configured, so a sync, `check` and the other variants keep working.
 */
internal fun Project.refuseDebugKeyFor(variantName: String) {
    val variant = variantName.replaceFirstChar { it.titlecase(Locale.ROOT) }
    val message = ReleaseSigning.debugKeyRefused(variantName)
    val verify = tasks.register(VERIFY_TASK.format(variant)) {
        group = "verification"
        description = "Fails: $variantName is never signed with the debug key."
        doLast { throw GradleException(message) }
    }
    val packaging = PACKAGING_TASKS.map { it.format(variant) }.toSet()
    tasks.matching { it.name in packaging }.configureEach { dependsOn(verify) }
}

private const val VERIFY_TASK = "verify%sUploadKey"

/** AGP's tasks that write the variant's APK and its AAB. */
private val PACKAGING_TASKS = listOf("package%s", "package%sBundle")