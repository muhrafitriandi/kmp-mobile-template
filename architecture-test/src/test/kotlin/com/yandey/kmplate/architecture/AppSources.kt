package com.yandey.kmplate.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.declaration.KoClassDeclaration
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration

/** The app's Kotlin sources (not build-logic, not generated code), as Konsist sees them. */
internal object AppSources {
    /** The app's root package: every module's package starts with it (PackageTest), and no module class scans it (KoinBindingsTest). */
    const val ROOT_PACKAGE = "com.yandey.kmplate"

    /** Same roots as `ArchitectureScope.SOURCE_GLOBS` in build-logic, which makes them test inputs. */
    private val moduleRoots = listOf("/androidApp/", "/composeApp/", "/core/", "/feature/", "/domain/", "/data/")
    private const val BUILD_DIRECTORY = "/build/"
    private val comments = Regex("""//[^\n]*|/\*[\s\S]*?\*/""")

    /** Main source sets only (`commonMain`, `androidMain`, `iosMain`): rules for shipped code. */
    val production: List<KoFileDeclaration> by lazy { Konsist.scopeFromProduction().files.filter(::isAppSource) }

    val productionClasses: List<KoClassDeclaration> by lazy { production.flatMap { it.classes(includeNested = true) } }

    /** Every source set, tests included. */
    val all: List<KoFileDeclaration> by lazy { Konsist.scopeFromProject().files.filter(::isAppSource) }

    /** The file's code with comments removed, so KDoc that names a forbidden API doesn't count as using it. */
    fun KoFileDeclaration.code(): String = text.withoutComments()

    /** The same for the text of a single declaration. */
    fun String.withoutComments(): String = replace(comments, "")

    /** Path from the repo root with `/` separators on every OS (`/core/network/src/…`); Konsist uses `\` on Windows. */
    val KoFileDeclaration.repoPath: String
        get() = projectPath.replace('\\', '/')

    private fun isAppSource(file: KoFileDeclaration): Boolean = moduleRoots.any { file.repoPath.startsWith(it) } && BUILD_DIRECTORY !in file.repoPath
}