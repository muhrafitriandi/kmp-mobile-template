package com.yandey.kmplate.architecture

import com.lemonappdev.konsist.api.declaration.KoPropertyDeclaration
import com.lemonappdev.konsist.api.verify.assertFalse
import com.yandey.kmplate.architecture.AppSources.code
import com.yandey.kmplate.architecture.AppSources.repoPath
import kotlin.test.Test

/** Code that compiles and still breaks at runtime: each rule names one bug it keeps out of the shipped code (Phase 47). */
class BugRulesTest {
    @Test
    fun viewModels_neverExposeMutableState() {
        // A screen that can write a ViewModel's state skips its events: only the ViewModel changes it (kmp-presentation-mvi).
        AppSources.productionClasses
            .filter { it.name.endsWith(VIEW_MODEL) }
            .flatMap { it.properties(includeNested = false) }
            .filterNot { it.hasPrivateModifier }
            .assertFalse { it.isVar || it.isMutableHolder() }
    }

    @Test
    fun noNotNullAssertions_inShippedCode() {
        // `!!` turns a null into a crash. Check for null, use a local `val` the compiler smart-casts, or `requireNotNull`
        // with a message when null is a bug.
        AppSources.production.assertFalse { NOT_NULL_ASSERTION in it.code() }
    }

    @Test
    fun roomDatabases_areBuiltOnlyByTheDatabaseFactory() {
        // A database built elsewhere misses the bundled driver and the IO dispatcher, and a second builder of the same
        // file opens it twice (kmp-data-layer, ADR 0026). Tests build theirs with core:testing's builders.
        AppSources.production
            .filterNot { it.name.startsWith(DATABASE_FACTORY) || it.name == DATABASE_BUILDER || it.repoPath.startsWith(CORE_TESTING) }
            .assertFalse { file -> ROOM_BUILDS.any { it in file.code() } }
    }

    @Test
    fun anyException_isCaughtOnlyAtTheErrorBoundaries() {
        // A generic catch elsewhere hides a bug from the crash reporter. A boundary reports what it didn't expect
        // (kmp-error-handling, ADR 0029); a new one is added here with its test.
        AppSources.production
            .filterNot { it.name in ERROR_BOUNDARIES }
            .assertFalse { GENERIC_CATCH.containsMatchIn(it.code()) }
    }

    // `MutableStateFlow`, `MutableList`, `Channel`… by declared type, or by the call that creates it (`mutableStateOf(…)`).
    private fun KoPropertyDeclaration.isMutableHolder(): Boolean = MUTABLE_HOLDER.matches(type?.text ?: value.orEmpty())

    private companion object {
        const val VIEW_MODEL = "ViewModel"

        /**
         * A mutable type (`MutableList<String>`), or a call that creates one (`kotlinx.coroutines.flow.MutableStateFlow(0)`,
         * `mutableStateOf(…)`), after an optional package. `mutableState.asStateFlow()` is a read-only view: no match.
         */
        val MUTABLE_HOLDER = Regex("""([a-z]\w*\.)*(Mutable\w*|mutable\w*|Channel|ArrayList|HashMap|HashSet)(?=[<(?]|$)[\s\S]*""")

        /** `SingleFlight` hands the failure to its waiting callers and rethrows it; the others report it. */
        val ERROR_BOUNDARIES = setOf("SafeApiCall", "SecureStoreImpl", "DataCipherImpl", "DeviceIntegrityImpl", "TaskRunner", "BackgroundSchedulerImpl", "SingleFlight")
        val GENERIC_CATCH = Regex("""catch\s*\(\s*\w+\s*:\s*(kotlin\.|java\.lang\.)?(Exception|Throwable|RuntimeException)\s*\)""")
        const val NOT_NULL_ASSERTION = "!!"
        const val DATABASE_FACTORY = "DatabaseFactory"
        const val DATABASE_BUILDER = "DatabaseBuilder"
        const val CORE_TESTING = "/core/testing/"
        val ROOM_BUILDS = listOf("Room.databaseBuilder", "Room.inMemoryDatabaseBuilder", ".buildDatabase(")
    }
}