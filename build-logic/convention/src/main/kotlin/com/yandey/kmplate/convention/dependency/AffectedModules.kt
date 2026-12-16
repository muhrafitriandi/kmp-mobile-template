package com.yandey.kmplate.convention.dependency

/**
 * One module as its `writeModuleTestInfo` task records it: its folder (relative to the root, `/`-separated), every
 * project it depends on in any configuration (tests included, unlike the module graph), and which of the selectable test
 * tasks it has.
 */
data class ModuleInfo(
    val path: String,
    val dir: String,
    val dependencies: Set<String>,
    val testTasks: Set<String>,
)

/**
 * Which modules a change can affect, so the PR runs of the device and simulator tests test only those. Pure: unit-tested
 * without Gradle.
 *
 * A changed file inside a module's folder affects that module and, transitively, every module that depends on it, in any
 * configuration (a change to `core:testing` reruns the tests that use it). A file outside every module either can't change
 * a test result ([ignores]: docs, skills, other workflows) or affects everything: build logic, the version catalog,
 * `gradle.properties`, the workflow itself, and any path this list doesn't know. Unknown means everything, never nothing.
 */
object AffectedModules {
    private const val KEY_DIR = "dir="
    private const val KEY_DEPENDENCY = "dependency="
    private const val KEY_TEST_TASK = "testTask="

    /** Paths outside every module that never change a test result. A trailing `/` is a folder. */
    val IGNORED_PATHS = listOf(
        ".claude/",
        ".run/",
        "docs/",
        // The Xcode project: the iOS job builds it every time anyway; the Kotlin tests don't read it.
        "iosApp/",
        // Workflow helpers and the generators: the scaffold jobs test those.
        "scripts/",
        ".editorconfig",
        ".gitattributes",
        ".gitignore",
        ".release-please-manifest.json",
        "CHANGELOG.md",
        "CLAUDE.md",
        "LICENSE",
        "README.md",
        "lefthook.yml",
        "release-please-config.json",
        "renovate.json",
    )

    /** Workflows whose change should run everything they run; any other file under `.github/` changes no test. */
    val WORKFLOWS_THAT_TEST = listOf(".github/workflows/ios.yml", ".github/workflows/android-device.yml")

    fun format(info: ModuleInfo): List<String> = listOf(info.path, KEY_DIR + info.dir) +
        info.dependencies.sorted().map { KEY_DEPENDENCY + it } +
        info.testTasks.sorted().map { KEY_TEST_TASK + it }

    fun parse(lines: List<String>): ModuleInfo {
        val content = lines.map(String::trim).filter(String::isNotEmpty)
        require(content.isNotEmpty()) { "Empty module info file." }
        fun values(key: String) = content.filter { it.startsWith(key) }.map { it.removePrefix(key) }
        return ModuleInfo(
            path = content.first(),
            dir = values(KEY_DIR).single(),
            dependencies = values(KEY_DEPENDENCY).toSet(),
            testTasks = values(KEY_TEST_TASK).toSet(),
        )
    }

    /** The modules [changedFiles] can affect, dependents included. A file the rules don't know selects every module. */
    fun affected(changedFiles: List<String>, modules: List<ModuleInfo>): Set<String> {
        val byDir = modules.filter { it.dir.isNotEmpty() }.sortedByDescending { it.dir.length }
        val seeds = mutableSetOf<String>()
        changedFiles.map { it.trim().replace('\\', '/') }.filter(String::isNotEmpty).forEach { file ->
            val owner = byDir.firstOrNull { file.startsWith(it.dir + "/") }
            when {
                owner != null -> seeds += owner.path
                isIgnored(file) -> Unit
                else -> return modules.map(ModuleInfo::path).toSet()
            }
        }
        return withDependents(seeds, modules)
    }

    /** The modules among [affected] that have [testTask], sorted: what a PR run hands to Gradle. */
    fun withTestTask(
        affected: Set<String>,
        modules: List<ModuleInfo>,
        testTask: String,
    ): List<String> = modules.filter { it.path in affected && testTask in it.testTasks }.map(ModuleInfo::path).sorted()

    private fun isIgnored(file: String): Boolean = when {
        file in WORKFLOWS_THAT_TEST -> false
        file.startsWith(".github/") -> true
        else -> IGNORED_PATHS.any { ignored -> if (ignored.endsWith("/")) file.startsWith(ignored) else file == ignored }
    }

    private fun withDependents(seeds: Set<String>, modules: List<ModuleInfo>): Set<String> {
        val dependents = modules.flatMap { module -> module.dependencies.map { it to module.path } }.groupBy({ it.first }, { it.second })
        val result = seeds.toMutableSet()
        val queue = ArrayDeque(seeds)
        while (queue.isNotEmpty()) {
            dependents[queue.removeFirst()].orEmpty().forEach { if (result.add(it)) queue.add(it) }
        }
        return result
    }
}