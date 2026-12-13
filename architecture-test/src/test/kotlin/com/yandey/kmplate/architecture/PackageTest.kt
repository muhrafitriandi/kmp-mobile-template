package com.yandey.kmplate.architecture

import com.lemonappdev.konsist.api.verify.assertTrue
import com.yandey.kmplate.architecture.AppSources.repoPath
import kotlin.test.Test

/** `kmp-project-conventions` skill, "Naming" section: packages mirror the module path. */
class PackageTest {
    @Test
    fun everyFile_isInThePackageOfItsModule() {
        AppSources.all.assertTrue { file ->
            val expected = expectedPackage(file.repoPath)
            val actual = file.packagee?.name.orEmpty()
            actual == expected || actual.startsWith("$expected.")
        }
    }

    /** `/core/network/src/…` → `com.yandey.kmplate.core.network`, `/core/designsystem-catalog/…` → `…core.designsystem.catalog`; the app modules use the root package. */
    private fun expectedPackage(projectPath: String): String {
        val modulePath = projectPath.removePrefix("/").substringBefore("/src/")
        return if (modulePath in APP_MODULES) BASE_PACKAGE else BASE_PACKAGE + "." + modulePath.replace("/", ".").replace("-", ".")
    }

    private companion object {
        const val BASE_PACKAGE = "com.yandey.kmplate"
        val APP_MODULES = setOf("composeApp", "androidApp")
    }
}