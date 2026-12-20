package com.yandey.kmplate.architecture

import com.lemonappdev.konsist.api.declaration.KoClassDeclaration
import com.lemonappdev.konsist.api.declaration.KoFunctionDeclaration
import com.lemonappdev.konsist.api.declaration.KoParameterDeclaration
import com.lemonappdev.konsist.api.verify.assertFalse
import com.lemonappdev.konsist.api.verify.assertTrue
import com.yandey.kmplate.architecture.AppSources.code
import com.yandey.kmplate.architecture.AppSources.repoPath
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.shouldBe
import kotlin.test.Test

/**
 * How the Koin graph is declared (`kmp-di-koin`). One `AppModule` in `:composeApp` scans the app's root package; every
 * other module contributes annotated classes and, for what can't be annotated, top-level binding functions in its `di`
 * package. The compiler plugin registers such a function from `:composeApp` only when it is public, and it skips an
 * `internal` one or one inside a class without an error, and drops its `binds`: a list binding (`List<HeaderProvider>`)
 * then just misses it. These rules keep every declaration in a shape the scan registers; KoinGraphContractTest checks the
 * running graph.
 */
class KoinBindingsTest {
    @Test
    fun koinModules_areDeclaredByTheAppAlone() {
        // A module class elsewhere is a second place the graph comes from, and nothing would load it.
        AppSources.productionClasses.filter { it.isKoinModule() }
            .filterNot { it.repoPath().startsWith(COMPOSE_APP) || it.repoPath().startsWith(ANDROID_APP) }
            .map { "${it.repoPath()}: ${it.name}" }.shouldBeEmpty()
    }

    @Test
    fun theOneComponentScan_isTheAppModules_overTheRootPackage() {
        val scans = AppSources.productionClasses.flatMap { cls -> cls.annotations.filter { it.name == COMPONENT_SCAN }.map { cls.name to it.text } }

        scans shouldBe listOf(APP_MODULE to "@$COMPONENT_SCAN(\"${AppSources.ROOT_PACKAGE}\")")
    }

    @Test
    fun aBindingFunction_isTopLevel() {
        // Only a module class's own functions are registered, and :androidApp's variant modules are the only ones loaded by hand.
        bindingFunctions.filterNot { it.isTopLevel || it.isInAnAndroidAppModule() }.map { it.describe() }.shouldBeEmpty()
    }

    @Test
    fun aTopLevelBindingFunction_isPublic() {
        // `internal` isn't visible from :composeApp, where the scan registers it: the plugin skips it without an error. A
        // binding whose type is internal is an annotated internal class instead (`AppSettingsStore`, `IosTaskQueueScheduler`).
        topLevelBindingFunctions.filterNot { it.hasPublicOrDefaultModifier }.map { it.describe() }.shouldBeEmpty()
    }

    @Test
    fun aTopLevelBindingFunction_livesInTheDiPackageOfItsModule() {
        topLevelBindingFunctions.filterNot { it.packagee?.name.orEmpty().endsWith(DI_PACKAGE) }.map { it.describe() }.shouldBeEmpty()
    }

    @Test
    fun aBindingFunction_isCalledByKoinAlone() {
        // Public for the scan, not for callers: a call builds a second instance beside the graph's (a second clock, a second client).
        val bindings = topLevelBindingFunctions.map { "${it.packagee?.name}.${it.name}" }.toSet()

        AppSources.production.flatMap { file -> file.imports.map { it.name }.filter { it in bindings }.map { "${file.repoPath}: $it" } }.shouldBeEmpty()
    }

    @Test
    fun whatEachBindingFunctionProvides_isResolvedInTheRunningGraph() {
        // The compiler plugin checks parameters, not registration: KoinGraphContractTest resolves every binding on the
        // device and the simulator, so a binding the scan skipped fails there instead of at a user's launch.
        val contract = AppSources.all.single { it.name == GRAPH_CONTRACT }.code()

        topLevelBindingFunctions.mapNotNull { it.returnType?.text }.distinct()
            .filterNot { type -> "get<$type>()" in contract || "getAll<$type>()" in contract }.shouldBeEmpty()
    }

    @Test
    fun aBindingFunction_neverReturnsAGenericType() {
        // Koin keys a binding by its class without `<…>`: two of them would replace each other. Give it its own class.
        bindingFunctions.assertFalse { it.returnType?.text.orEmpty().contains('<') }
    }

    @Test
    fun aStore_isItsOwnClass_andInjectedAsIt() {
        val stores = AppSources.productionClasses.filter { it.isBinding() && it.parents().any { parent -> parent.name.startsWith(STORE_TYPE) } }
        stores.shouldNotBeEmpty() // sample:settings

        injectedParameters.assertFalse { STORE_INJECTION.containsMatchIn(it.type.text) }
    }

    @Test
    fun aCollectedType_isBoundByClassesAlone() {
        // Koin keys a binding function by its return type, so two functions returning `PeriodicTask` are one binding and
        // the second replaces the first; and the plugin drops `binds = […]` from a function of another module. Either way
        // a list (`List<HeaderProvider>`) silently comes up short. A class is its own key and binds its interfaces.
        val collected = injectedParameters.mapNotNull { LIST_ELEMENT.find(it.type.text)?.groupValues?.get(1) }.toSet()
        collected.shouldNotBeEmpty()

        topLevelBindingFunctions.filter { it.returnType?.text in collected }.map { it.describe() }.shouldBeEmpty()
    }

    @Test
    fun aBindingFunction_hasNoBinds_andItsOwnReturnType() {
        // `binds` on a function of another module is dropped by the plugin; a second function of the same type replaces the first.
        bindingFunctions.filter { function -> function.annotations.any { it.name in BINDINGS && BINDS in it.text } }.map { it.describe() }.shouldBeEmpty()
        // One per platform (`appDatabase` in androidMain and iosMain) is one binding per app. This covers :androidApp's
        // hand-loaded modules too: a second `Interceptor` there would replace Chucker's.
        bindingFunctions.groupBy { it.returnType?.text }
            .filterValues { group -> !group.isOneBindingPerApp() }
            .keys.shouldBeEmpty()
    }

    private val bindingFunctions: List<KoFunctionDeclaration> by lazy {
        AppSources.production.flatMap { it.functions(includeNested = true, includeLocal = false) }.filter { function -> BINDINGS.any { function.hasAnnotationWithName(it) } }
    }

    private val topLevelBindingFunctions: List<KoFunctionDeclaration> by lazy { bindingFunctions.filter { it.isTopLevel } }

    /** What Koin injects: the constructor parameters of annotated classes and the parameters of binding functions. */
    private val injectedParameters: List<KoParameterDeclaration> by lazy {
        AppSources.productionClasses.filter { it.isBinding() }.flatMap { it.primaryConstructor?.parameters.orEmpty() } + bindingFunctions.flatMap { it.parameters }
    }

    private fun KoClassDeclaration.isBinding(): Boolean = BINDINGS.any { hasAnnotationWithName(it) }

    private fun KoClassDeclaration.isKoinModule(): Boolean = MODULE_ANNOTATIONS.any { hasAnnotationWithName(it) }

    private fun KoClassDeclaration.repoPath(): String = containingFile.repoPath

    private fun KoFunctionDeclaration.isInAnAndroidAppModule(): Boolean {
        val owner = containingDeclaration as? KoClassDeclaration ?: return false
        return owner.hasAnnotationWithName(MODULE) && owner.repoPath().startsWith(ANDROID_APP)
    }

    /** One function, or one per platform and none in common code. */
    private fun List<KoFunctionDeclaration>.isOneBindingPerApp(): Boolean {
        val perSourceSet = groupingBy { it.sourceSet() }.eachCount()
        val onePerPlatform = perSourceSet.keys == PLATFORM_SOURCE_SETS && perSourceSet.values.all { it == 1 }
        return size == 1 || onePerPlatform
    }

    private fun KoFunctionDeclaration.sourceSet(): String = SOURCE_SET.find(containingFile.repoPath)?.groupValues?.get(1).orEmpty()

    private fun KoFunctionDeclaration.describe(): String = "${containingFile.repoPath}: $name"

    private companion object {
        val BINDINGS = listOf("Single", "Factory", "KoinViewModel")
        const val MODULE = "Module"
        const val COMPONENT_SCAN = "ComponentScan"
        val MODULE_ANNOTATIONS = listOf(MODULE, COMPONENT_SCAN, "Configuration")
        const val APP_MODULE = "AppModule"
        const val DI_PACKAGE = ".di"
        const val COMPOSE_APP = "/composeApp/"
        const val ANDROID_APP = "/androidApp/"
        const val STORE_TYPE = "KeyValueStore"
        val STORE_INJECTION = Regex("""\b$STORE_TYPE<""")
        val LIST_ELEMENT = Regex("""^List<(\w+)""")
        const val BINDS = "binds"
        val SOURCE_SET = Regex("""/src/(\w+)/""")
        val PLATFORM_SOURCE_SETS = setOf("androidMain", "iosMain")
        const val GRAPH_CONTRACT = "KoinGraphContractTest"
    }
}