package com.yandey.kmplate.architecture

import com.lemonappdev.konsist.api.declaration.KoClassDeclaration
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import com.lemonappdev.konsist.api.declaration.KoFunctionDeclaration
import com.lemonappdev.konsist.api.declaration.KoParameterDeclaration
import com.lemonappdev.konsist.api.verify.assertFalse
import com.yandey.kmplate.architecture.AppSources.code
import com.yandey.kmplate.architecture.AppSources.repoPath
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldNotBeEmpty
import kotlin.test.Test

/**
 * How the Koin graph is declared (`kmp-di-koin`, ADR 0025). Each Gradle module that binds something has one
 * `@Module @ComponentScan("<its package>") @Configuration` class in its `di` package. The compile-time check proves that
 * every parameter has a binding, but not that a package is scanned or that a list holds every member: these rules cover
 * what it can't see, and KoinGraphContractTest checks the running graph on the device and the simulator.
 */
class KoinBindingsTest {
    @Test
    fun aModuleClass_livesInTheDiPackage_andScansItsModulesPackage() {
        // A typo in the package string scans nothing, or another module's classes a second time; nothing else would notice.
        val wrong = scannedModules.filterNot { it.repoPath().startsWith(COMPOSE_APP) }.filterNot { module ->
            val own = module.packagee?.name.orEmpty()
            own.endsWith(DI_PACKAGE) && module.scannedPackages() == listOf(own.removeSuffix(DI_PACKAGE))
        }
        wrong.map { "${it.repoPath()}: ${it.name} scans ${it.scannedPackages()}" }.shouldBeEmpty()
    }

    @Test
    fun theAppsModules_scanOnlyTheAppsOwnPackages() {
        // :composeApp's root package holds every module's packages: a scan of it would register their classes a second time.
        val appModules = scannedModules.filter { it.repoPath().startsWith(COMPOSE_APP) }
        val scanned = appModules.flatMap { it.scannedPackages() }
        scanned.filter { it == AppSources.ROOT_PACKAGE || !it.startsWith(AppSources.ROOT_PACKAGE + ".") }.shouldBeEmpty()

        // ...and every package of :composeApp that declares a binding is scanned.
        AppSources.production.filter { it.repoPath.startsWith(COMPOSE_APP) && it.declaresABinding() }
            .map { it.packagee?.name.orEmpty() }.distinct()
            .filterNot { pkg -> scanned.any { pkg == it || pkg.startsWith("$it.") } }.shouldBeEmpty()
    }

    @Test
    fun everyModuleThatBindsSomething_hasAModuleClass() {
        // Without one its annotated classes are never registered; a member of a list would just be missing.
        val withModule = AppSources.productionClasses.filter { it.hasAnnotationWithName(MODULE) }.map { it.gradleModule() }.toSet()
        AppSources.production.filter { it.declaresABinding() }.map { it.gradleModule() }.distinct()
            .filterNot { it in withModule }.shouldBeEmpty()
    }

    @Test
    fun whatEachBindingFunctionProvides_isResolvedInTheRunningGraph() {
        // KoinGraphContractTest resolves every binding on the device and the simulator, so a binding that isn't registered
        // fails there instead of at a user's launch.
        val contract = AppSources.all.single { it.name == GRAPH_CONTRACT }.code()

        scannedBindingFunctions.mapNotNull { it.returnType?.text }.distinct()
            .filterNot { type -> "get<$type>()" in contract || "getAll<$type>()" in contract }.shouldBeEmpty()
    }

    @Test
    fun aBindingFunction_neverReturnsAGenericType() {
        // Koin keys a binding by its class without `<…>`: two of them would replace each other. Give it its own class.
        bindingFunctions.assertFalse { it.returnType?.text.orEmpty().contains('<') }
    }

    @Test
    fun aCollectedType_isBoundByClassesAlone() {
        // Koin keys a binding function by its return type, so two functions returning `PeriodicTask` are one binding and
        // the second replaces the first: a list (`List<PeriodicTask>`) silently comes up short. A class is its own key and
        // binds its interfaces. :androidApp's hand-loaded variant modules bind a library type (Chucker's `Interceptor`).
        val collected = injectedParameters.mapNotNull { LIST_ELEMENT.find(it.type.text)?.groupValues?.get(1) }.toSet()
        collected.shouldNotBeEmpty()

        scannedBindingFunctions.filter { it.returnType?.text in collected }.map { it.describe() }.shouldBeEmpty()
    }

    @Test
    fun noTwoBindingFunctions_returnTheSameType() {
        // One key per type and qualifier for the whole app; one function per platform (`appDatabase`) is one per app.
        bindingFunctions.groupBy { it.returnType?.text }.filterValues { !it.isOneBindingPerApp() }.keys.shouldBeEmpty()
    }

    @Test
    fun aStore_isItsOwnClass_andInjectedAsIt() {
        val stores = AppSources.productionClasses.filter { it.isBinding() && it.parents().any { parent -> parent.name.removePrefix(PRELOADED).startsWith(STORE_TYPE) } }
        stores.shouldNotBeEmpty() // sample:settings

        injectedParameters.assertFalse { STORE_INJECTION.containsMatchIn(it.type.text) }
    }

    @Test
    fun aPreloadedStore_isBoundAsAPreload() {
        // Koin binds a class to the interfaces it names, not to the ones they extend: without `binds`, LaunchGate's
        // List<Preload> would miss the file and the first frame would show its default.
        val preloaded = AppSources.productionClasses.filter { it.isBinding() && it.parents().any { parent -> parent.name.startsWith(PRELOADED + STORE_TYPE) } }
        preloaded.shouldNotBeEmpty() // sample:settings

        preloaded.filterNot { cls -> cls.annotations.any { it.name == SINGLE && PRELOAD_BINDING in it.text } }.map { it.name }.shouldBeEmpty()
    }

    @Test
    fun noBinding_isNamedByAString() {
        // A string qualifier is a key the compiler can't check: a typo, or the same name for two types, finds another
        // binding or none, and two generic stores under different names still look alike. Give the binding a type of its
        // own instead: a class (`AppSettingsStore`) or a wrapper (`ApplicationScope`).
        AppSources.production.filter { STRING_QUALIFIER.containsMatchIn(it.code()) }.map { it.repoPath }.shouldBeEmpty()
    }

    private val scannedModules: List<KoClassDeclaration> by lazy {
        AppSources.productionClasses.filter { cls -> cls.hasAnnotationWithName(MODULE) && cls.hasAnnotationWithName(COMPONENT_SCAN) }
    }

    private val bindingFunctions: List<KoFunctionDeclaration> by lazy {
        AppSources.production.flatMap { it.functions(includeNested = true, includeLocal = false) }.filter { function -> BINDINGS.any { function.hasAnnotationWithName(it) } }
    }

    /** All but :androidApp's variant modules, which `KmplateApplication` loads by hand. */
    private val scannedBindingFunctions: List<KoFunctionDeclaration> by lazy {
        bindingFunctions.filterNot { it.containingFile.repoPath.startsWith(ANDROID_APP) }
    }

    /** What Koin injects: the constructor parameters of annotated classes and the parameters of binding functions. */
    private val injectedParameters: List<KoParameterDeclaration> by lazy {
        AppSources.productionClasses.filter { it.isBinding() }.flatMap { it.primaryConstructor?.parameters.orEmpty() } + bindingFunctions.flatMap { it.parameters }
    }

    private fun KoClassDeclaration.scannedPackages(): List<String> =
        annotations.single { it.name == COMPONENT_SCAN }.text.let { STRING.findAll(it).map { match -> match.groupValues[1] }.toList() }

    private fun KoClassDeclaration.isBinding(): Boolean = BINDINGS.any { hasAnnotationWithName(it) }

    private fun KoFileDeclaration.declaresABinding(): Boolean =
        classes(includeNested = true).any { it.isBinding() } || functions(includeNested = true, includeLocal = false).any { fn -> BINDINGS.any { fn.hasAnnotationWithName(it) } }

    private fun KoFileDeclaration.gradleModule(): String = repoPath.substringBefore(SRC)

    private fun KoClassDeclaration.gradleModule(): String = containingFile.gradleModule()

    private fun KoClassDeclaration.repoPath(): String = containingFile.repoPath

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
        const val DI_PACKAGE = ".di"
        const val SRC = "/src/"
        const val COMPOSE_APP = "/composeApp/"
        const val ANDROID_APP = "/androidApp/"
        const val STORE_TYPE = "KeyValueStore"
        const val PRELOADED = "Preloaded"
        const val SINGLE = "Single"
        const val PRELOAD_BINDING = "Preload::class"
        val STORE_INJECTION = Regex("""\b($PRELOADED)?$STORE_TYPE<""")
        val STRING_QUALIFIER = Regex("""@Named\b|\bnamed\s*\(""")
        val LIST_ELEMENT = Regex("""^List<(\w+)""")
        val STRING = Regex(""""([^"]+)"""")
        val SOURCE_SET = Regex("""/src/(\w+)/""")
        val PLATFORM_SOURCE_SETS = setOf("androidMain", "iosMain")
        const val GRAPH_CONTRACT = "KoinGraphContractTest"
    }
}