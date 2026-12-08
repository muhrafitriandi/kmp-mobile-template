package com.yandey.kmplate.convention.android

import com.yandey.kmplate.convention.libs
import com.yandey.kmplate.convention.model.AppVersion
import com.yandey.kmplate.convention.model.CatalogAliases.Versions
import com.yandey.kmplate.convention.version
import org.gradle.api.Project

/**
 * `./gradlew -q :androidApp:printAppVersion` prints `<versionName> <versionCode>`, so the release workflows give the iOS
 * build (`CURRENT_PROJECT_VERSION`) the same number as Android without repeating the formula.
 */
internal fun Project.registerPrintAppVersionTask() {
    val name = libs.version(Versions.VERSION_NAME)
    val line = "$name ${AppVersion.code(name)}"
    tasks.register(PRINT_APP_VERSION_TASK) {
        group = "help"
        description = "Prints the app's version name and the version code derived from it."
        doLast { println(line) }
    }
}

private const val PRINT_APP_VERSION_TASK = "printAppVersion"