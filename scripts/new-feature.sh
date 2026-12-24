#!/usr/bin/env bash
# Generates a feature in the reference shape: feature/<name>/{domain,data,presentation,testing}, wired into the app.
# Usage: scripts/new-feature.sh <name> [--model <Model>] [--remote <path>] [--with-form] [--with-background-task]
#   <name>          one lowercase word, the feature and its class prefix: orders -> OrdersRoute, OrdersError
#   --model Order   the domain model (default: <name> without its plural "s", e.g. orders -> Order)
#   --remote v1/orders/  also writes the feature's first typed request, data/remote/resource/<Name>.kt (ADR 0016)
#   --with-form     also adds a "create" screen with a validated form (scripts/new-screen.sh <name> create --with-form)
#   --with-background-task  also adds a periodic background sync of the repository to data/background (kmp-background-work)
# Run it from any directory, on a clean git tree. On an app without features (after remove-samples.sh) the feature becomes
# the start route in place of the empty shell screen. Then build it out (docs/NEW_PROJECT.md, kmp-project-conventions).
set -euo pipefail

usage() { sed -n '2,10p' "$0" | sed 's/^# \{0,1\}//'; exit 1; }
root="$(cd "$(dirname "$0")/.." && pwd)"
# shellcheck source=lib/scaffold.sh
. "$root/scripts/lib/scaffold.sh"

[ $# -ge 1 ] || usage
name="$1"
shift
[[ "$name" =~ ^[a-z][a-z0-9]*$ ]] || fail "<name> must be one lowercase word (letters and digits), e.g. orders"
model="" remote_path="" with_form=0 with_background=0
while [ $# -gt 0 ]; do
  case "$1" in
    --model) [ $# -ge 2 ] || usage; model="$2"; shift 2 ;;
    --remote) [ $# -ge 2 ] || usage; remote_path="$2"; shift 2 ;;
    --with-form) with_form=1; shift ;;
    --with-background-task) with_background=1; shift ;;
    *) usage ;;
  esac
done
if [ -n "$remote_path" ]; then
  # Relative to the environment's base URL: a leading / or a host would bypass its base path (kmp-network).
  [[ "$remote_path" =~ ^[A-Za-z0-9][A-Za-z0-9._~/-]*$ ]] || fail "--remote takes a relative path such as v1/orders/ (no leading /, host, query or {parameter})"
fi

cd "$root"
[ ! -e "feature/$name" ] || fail "feature/$name already exists"
read_base_package

Name="$(pascal "$name")"
if [ -z "$model" ]; then
  case "$Name" in
    *ies) model="${Name%ies}y" ;;
    *ss) model="${Name}Item" ;;
    *s) model="${Name%s}" ;;
    *) model="${Name}Item" ;;
  esac
fi
[[ "$model" =~ ^[A-Z][A-Za-z0-9]*$ ]] || fail "--model must be a class name such as Order"
[ "$model" != "$Name" ] || fail "the model can't be named like the feature ($Name): pass another --model"
modelVar="$(printf '%s' "${model:0:1}" | tr '[:upper:]' '[:lower:]')${model:1}" # Order -> order
an="a"
case "$model" in [AEIOU]*) an="an" ;; esac # anOrder(), aTrip()
pkg="$base.feature.$name"
dir() { printf 'feature/%s/%s/src/%s/kotlin/%s' "$name" "$1" "$2" "$(printf '%s' "$pkg.$1" | tr . /)"; }
route_file="$route_dir/${Name}Route.kt"
[ ! -e "$route_file" ] || fail "$route_file already exists"
app="$(find composeApp/src/commonMain -name App.kt | head -n 1)"
[ -n "$app" ] || fail "composeApp has no App.kt"
shell=0
if grep -qE "^[[:space:]]*startRoute = ShellRoute\.Home," "$app"; then shell=1; fi # not the template's // shell: marker

echo "Generating feature '$name' ($pkg, model $model)"

# --- Route group (core:navigation) -------------------------------------------------------------------------------------
write "$route_file" <<EOF
package $nav.route

import $nav.NavRoute
import kotlinx.serialization.Serializable

/** The $name feature's destinations. Routes carry ids, never domain models (kmp-navigation). */
@Serializable // on the group too: subclassesOfSealed needs the sealed serializer
sealed interface ${Name}Route : NavRoute {
    /** The $name home screen. */
    @Serializable
    data object Home : ${Name}Route
}
EOF
serializers="$(dirname "$nav_route")/RouteSerializers.kt"
add_import "$serializers" "$nav.route.${Name}Route"
insert_after_last "$serializers" "subclassesOfSealed<" "        subclassesOfSealed<${Name}Route>()"
serializers_test="$(find core/navigation/src/commonTest -name RouteSerializersTest.kt | head -n 1)"
add_import "$serializers_test" "$nav.route.${Name}Route"
insert_after "$serializers_test" "val routes: List<NavRoute> = listOf(" "            ${Name}Route.Home,"

# --- domain ------------------------------------------------------------------------------------------------------------
D="$(dir domain commonMain)"
write "feature/$name/domain/build.gradle.kts" <<EOF
plugins {
    alias(libs.plugins.convention.kmp.library)
    alias(libs.plugins.convention.koin)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.core.common)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
            implementation(projects.feature.$name.testing)
        }
    }
}
EOF
write "$D/di/${Name}DomainModule.kt" <<EOF
package $pkg.domain.di

import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module

@Module
@ComponentScan("$pkg.domain")
@Configuration
class ${Name}DomainModule
EOF
write "$D/model/${model}.kt" <<EOF
package $pkg.domain.model

/** One $modelVar as the app understands it: no DTO or database types here (kmp-clean-architecture). */
data class ${model}(
    val id: Long,
    val title: String,
)
EOF
write "$D/model/${Name}Error.kt" <<EOF
package $pkg.domain.model

import $base.core.common.result.DataError
import $base.core.common.result.Error
import $base.core.common.validation.ValidationError

/** What can go wrong in the $name feature (kmp-error-handling). Add its business errors here as the API defines them. */
sealed interface ${Name}Error : Error {
    /** A use case's own check rejected an input: the screen let through something the rules don't accept. */
    data class InvalidInput(val error: ValidationError) : ${Name}Error

    data class Data(val error: DataError) : ${Name}Error
}
EOF
write "$D/repository/${model}Repository.kt" <<EOF
package $pkg.domain.repository

import $base.core.common.result.EmptyResult
import $pkg.domain.model.${model}
import $pkg.domain.model.${Name}Error
import kotlinx.coroutines.flow.Flow

/** Offline-first (kmp-data-layer): observing reads the local copy and never fails; commands talk to the server. */
interface ${model}Repository {
    fun observe${Name}(): Flow<List<${model}>>

    /** Loads the $name again and replaces the local copy. */
    suspend fun refresh(): EmptyResult<${Name}Error>
}
EOF
write "$D/usecase/Observe${Name}UseCase.kt" <<EOF
package $pkg.domain.usecase

import $pkg.domain.model.${model}
import $pkg.domain.repository.${model}Repository
import kotlinx.coroutines.flow.Flow
import org.koin.core.annotation.Factory

@Factory
class Observe${Name}UseCase(private val repository: ${model}Repository) {
    operator fun invoke(): Flow<List<${model}>> = repository.observe${Name}()
}
EOF
write "$D/usecase/Refresh${Name}UseCase.kt" <<EOF
package $pkg.domain.usecase

import $base.core.common.result.EmptyResult
import $pkg.domain.model.${Name}Error
import $pkg.domain.repository.${model}Repository
import org.koin.core.annotation.Factory

@Factory
class Refresh${Name}UseCase(private val repository: ${model}Repository) {
    suspend operator fun invoke(): EmptyResult<${Name}Error> = repository.refresh()
}
EOF
write "$(dir domain commonTest)/usecase/${model}UseCasesTest.kt" <<EOF
package $pkg.domain.usecase

import $base.core.common.result.DataError
import $base.core.common.result.Result
import $pkg.domain.model.${Name}Error
import $pkg.testing.Fake${model}Repository
import $pkg.testing.${an}${model}
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class ${model}UseCasesTest {
    private val repository = Fake${model}Repository(listOf(${an}${model}(id = 1)))

    @Test
    fun observe_readsTheRepository() = runTest {
        Observe${Name}UseCase(repository)().first() shouldBe listOf(${an}${model}(id = 1))
    }

    @Test
    fun refresh_returnsTheRepositorysResult() = runTest {
        val failure = Result.Failure(${Name}Error.Data(DataError.Network.NO_INTERNET))
        repository.nextResult = failure

        Refresh${Name}UseCase(repository)() shouldBe failure
        repository.calls shouldBe listOf(Fake${model}Repository.REFRESH)
    }
}
EOF

# --- data --------------------------------------------------------------------------------------------------------------
if [ -n "$remote_path" ]; then
  data_plugins="    alias(libs.plugins.convention.kmp.library)
    alias(libs.plugins.convention.serialization)
    alias(libs.plugins.convention.koin)"
  data_dependencies="            implementation(projects.feature.$name.domain)
            implementation(projects.core.network)
            // Add what else the repository reads: projects.core.database, projects.core.datastore."
else
  data_plugins="    alias(libs.plugins.convention.kmp.library)
    alias(libs.plugins.convention.koin)"
  data_dependencies="            implementation(projects.feature.$name.domain)
            // Add what the repository reads: projects.core.network, projects.core.database, projects.core.datastore."
fi
if [ "$with_background" = 1 ]; then
  # A payload is @Serializable (kmp-background-work), so the data module gets the serialization plugin.
  case "$data_plugins" in *convention.serialization*) ;; *)
    data_plugins="    alias(libs.plugins.convention.kmp.library)
    alias(libs.plugins.convention.serialization)
    alias(libs.plugins.convention.koin)" ;;
  esac
  data_dependencies="$data_dependencies
            // The background sync (data/background).
            implementation(projects.core.background)"
fi
write "feature/$name/data/build.gradle.kts" <<EOF
plugins {
$data_plugins
}

kotlin {
    sourceSets {
        commonMain.dependencies {
$data_dependencies
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
            implementation(projects.feature.$name.testing)
        }
    }
}
EOF
write "$(dir data commonMain)/di/${Name}DataModule.kt" <<EOF
package $pkg.data.di

import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module

@Module
@ComponentScan("$pkg.data")
@Configuration
class ${Name}DataModule
EOF
write "$(dir data commonMain)/repository/${model}RepositoryImpl.kt" <<EOF
package $pkg.data.repository

import $base.core.common.result.EmptyResult
import $base.core.common.result.Result
import $pkg.domain.model.${model}
import $pkg.domain.model.${Name}Error
import $pkg.domain.repository.${model}Repository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.koin.core.annotation.Single

/**
 * Keeps the $name in memory, so the feature runs end to end from the first build. Replace the list with Room as the
 * single source of truth and [refresh] with a remote data source (safeApiCall), as kmp-data-layer describes.
 */
@Single
internal class ${model}RepositoryImpl : ${model}Repository {
    private val ${name} = MutableStateFlow<List<${model}>>(emptyList())

    override fun observe${Name}(): Flow<List<${model}>> = ${name}

    override suspend fun refresh(): EmptyResult<${Name}Error> = Result.Success(Unit)
}
EOF
write "$(dir data commonTest)/repository/${model}RepositoryImplTest.kt" <<EOF
package $pkg.data.repository

import $base.core.common.result.Result
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class ${model}RepositoryImplTest {
    @Test
    fun startsEmpty_andRefreshSucceeds() = runTest {
        val repository = ${model}RepositoryImpl()

        repository.observe${Name}().first() shouldBe emptyList()
        repository.refresh() shouldBe Result.Success(Unit)
    }
}
EOF
if [ -n "$remote_path" ]; then
  write "$(dir data commonMain)/remote/resource/${Name}.kt" <<EOF
package $pkg.data.remote.resource

import io.ktor.resources.Resource
import kotlinx.serialization.Serializable

/**
 * \`$remote_path\`, relative to the environment's base URL (ADR 0016). Query parameters are constructor properties,
 * \`null\` by default so they are left out; sub-paths are nested resources (kmp-network, "Resources").
 */
@Serializable
@Resource("$remote_path")
internal class ${Name}
EOF
  write "$(dir data commonTest)/remote/resource/${Name}Test.kt" <<EOF
package $pkg.data.remote.resource

import $base.core.testing.network.href
import io.kotest.matchers.shouldBe
import kotlin.test.Test

/** Pins the URL of every resource (ADR 0016). */
class ${Name}Test {
    @Test
    fun path_isTheOneTheApiServes() {
        href(${Name}()) shouldBe "$remote_path"
    }
}
EOF
fi

# --- testing (test-only) -----------------------------------------------------------------------------------------------
write "feature/$name/testing/build.gradle.kts" <<EOF
plugins {
    alias(libs.plugins.convention.kmp.library)
}

// Test-only module: only test source sets may depend on it (kmp-module-structure).
kotlin {
    sourceSets.commonMain.dependencies {
        api(projects.feature.$name.domain)
    }
}
EOF
TT="$(dir testing commonMain)"
write "$TT/${model}Builders.kt" <<EOF
package $pkg.testing

import $pkg.domain.model.${model}

/** A $modelVar for tests: name only what the test is about. */
fun ${an}${model}(
    id: Long = 1,
    title: String = "${model} \$id",
): ${model} = ${model}(id = id, title = title)
EOF
write "$TT/Fake${model}Repository.kt" <<EOF
package $pkg.testing

import $base.core.common.result.EmptyResult
import $base.core.common.result.Result
import $pkg.domain.model.${model}
import $pkg.domain.model.${Name}Error
import $pkg.domain.repository.${model}Repository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectIndexed
import kotlinx.coroutines.flow.flow

/**
 * In-memory [${model}Repository]. Set [${name}] to drive observers and [nextResult] to fail commands. [gate] (when set)
 * holds every command until completed, so a test can look at the in-between state. Records every command in [calls].
 */
class Fake${model}Repository(initial: List<${model}> = emptyList()) : ${model}Repository {
    val ${name} = MutableStateFlow(initial)
    var nextResult: EmptyResult<${Name}Error> = Result.Success(Unit)
    var gate: CompletableDeferred<Unit>? = null

    /** When set, every read of [${name}] waits until it is completed: the local source answers after a fast refresh. */
    var readGate: CompletableDeferred<Unit>? = null

    /** When set, a running observer hears of a change only once it is completed, as with Room; a new one reads at once. */
    var changeGate: CompletableDeferred<Unit>? = null
    val calls = mutableListOf<String>()

    override fun observe${Name}(): Flow<List<${model}>> = flow {
        readGate?.await()
        ${name}.collectIndexed { index, rows ->
            if (index > 0) changeGate?.await()
            emit(rows)
        }
    }

    override suspend fun refresh() = command(REFRESH)

    private suspend fun command(name: String): EmptyResult<${Name}Error> {
        calls += name
        gate?.await()
        return nextResult
    }

    companion object {
        const val REFRESH = "refresh"
    }
}
EOF

if [ "$with_background" = 1 ]; then
  write "$(dir data commonMain)/background/${Name}Tasks.kt" <<EOF
package $pkg.data.background

import $base.core.background.NoPayload
import $base.core.background.PeriodicTask
import $base.core.background.TaskConstraints
import $base.core.background.TaskDefinition
import $base.core.background.TaskType
import kotlinx.serialization.serializer
import org.koin.core.annotation.Single
import kotlin.time.Duration.Companion.hours

/** The $name feature's background work. Persisted by type: never rename one after release (kmp-background-work). */
internal object ${Name}Tasks {
    /** Loads the $name again, so they are fresh when the user comes back. */
    val Sync: TaskDefinition<NoPayload> = TaskDefinition(TaskType("$name.sync"), serializer<NoPayload>())

    /** About every 12 hours: a lower bound on both platforms, never a promise. */
    val SYNC_EVERY = 12.hours
}

/**
 * Declared, not scheduled from a call site: \`BackgroundWork.start()\` schedules it again at every launch. A class of its
 * own: every \`PeriodicTask\` is collected as a list (kmp-di-koin). For work that runs once (an upload), delete this and
 * enqueue a OneTimeTask through BackgroundScheduler from the repository.
 */
@Single
internal class ${Name}SyncTask : PeriodicTask by PeriodicTask(${Name}Tasks.Sync, every = ${Name}Tasks.SYNC_EVERY, constraints = TaskConstraints.Connected)
EOF
  write "$(dir data commonMain)/background/${Name}SyncHandler.kt" <<EOF
package $pkg.data.background

import $base.core.background.BackgroundTaskHandler
import $base.core.background.NoPayload
import $base.core.background.TaskContext
import $base.core.background.TaskOutcome
import $base.core.background.toTaskOutcome
import $base.core.common.result.fold
import $pkg.domain.model.${Name}Error
import $pkg.domain.repository.${model}Repository
import org.koin.core.annotation.Factory

/**
 * Runs [${Name}Tasks.Sync] through the repository, so a background run and the screen share one code path. It may run more
 * than once: keep the work idempotent. A network failure is retried; anything else is not.
 */
@Factory
internal class ${Name}SyncHandler(private val repository: ${model}Repository) : BackgroundTaskHandler<NoPayload> {
    override val definition = ${Name}Tasks.Sync

    override suspend fun run(payload: NoPayload, context: TaskContext): TaskOutcome = repository.refresh().fold(
        onSuccess = { TaskOutcome.Success },
        onFailure = { error ->
            when (error) {
                is ${Name}Error.Data -> error.error.toTaskOutcome()
                is ${Name}Error.InvalidInput -> TaskOutcome.Failure("invalid input")
            }
        },
    )
}
EOF
  write "$(dir data commonTest)/background/${Name}SyncHandlerTest.kt" <<EOF
package $pkg.data.background

import $base.core.background.NoPayload
import $base.core.background.TaskConstraints
import $base.core.background.TaskContext
import $base.core.background.TaskOutcome
import $base.core.common.result.DataError
import $base.core.common.result.Result
import $pkg.domain.model.${Name}Error
import $pkg.testing.Fake${model}Repository
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.hours

class ${Name}SyncHandlerTest {
    private val repository = Fake${model}Repository()
    private val handler = ${Name}SyncHandler(repository)
    private val context = TaskContext(attempt = 1, runId = "run")

    @Test
    fun itRefreshesTheRepository() = runTest {
        handler.run(NoPayload, context) shouldBe TaskOutcome.Success

        repository.calls shouldContainExactly listOf(Fake${model}Repository.REFRESH)
    }

    @Test
    fun noConnectionIsRetried() = runTest {
        repository.nextResult = Result.Failure(${Name}Error.Data(DataError.Network.NO_INTERNET))

        handler.run(NoPayload, context) shouldBe TaskOutcome.Retry("network NO_INTERNET")
    }

    @Test
    fun anApiErrorIsNotRetried() = runTest {
        repository.nextResult = Result.Failure(${Name}Error.Data(DataError.Api(code = "NOT_FOUND")))

        handler.run(NoPayload, context) shouldBe TaskOutcome.Failure("api NOT_FOUND")
    }

    @Test
    fun theDeclarationNeedsANetworkAndRunsAboutEveryTwelveHours() {
        val task = ${Name}SyncTask()

        task.definition shouldBe ${Name}Tasks.Sync
        task.every shouldBe 12.hours
        task.constraints shouldBe TaskConstraints.Connected
        handler.definition.type.value shouldBe "$name.sync"
    }
}
EOF
fi

# --- presentation ------------------------------------------------------------------------------------------------------
P="$(dir presentation commonMain)"
T="$(dir presentation commonTest)"
screen="$pkg.presentation.home"
res="$pkg.presentation.generated.resources"
write "feature/$name/presentation/build.gradle.kts" <<EOF
plugins {
    alias(libs.plugins.convention.cmp.feature)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.feature.$name.domain)
            implementation(libs.compose.components.resources)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
            implementation(projects.feature.$name.testing)
        }
    }
}
EOF
add_strings "feature/$name/presentation/src/commonMain/composeResources" new-feature.sh <<EOF
    <string name="${name}_home_title">$Name</string>
    <string name="${name}_home_empty_title">Nothing here yet</string>
    <string name="${name}_home_empty_body">New entries show up here.</string>
    <string name="${name}_home_error_body">Pull down or tap Retry.</string>
EOF
if [ "$with_form" = 1 ]; then
  add_strings "feature/$name/presentation/src/commonMain/composeResources" new-feature.sh <<EOF
    <string name="${name}_home_add">Add</string>
EOF
fi
write "$P/di/${Name}PresentationModule.kt" <<EOF
package $pkg.presentation.di

import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module

@Module
@ComponentScan("$pkg.presentation")
@Configuration
class ${Name}PresentationModule
EOF
if [ "$with_form" = 1 ]; then
  home_entry="${Name}HomeEntry(navigator)"
  entries_suppress=""
else
  home_entry="${Name}HomeEntry()"
  # new-screen.sh removes this line once a screen navigates.
  entries_suppress='@Suppress("UnusedParameter") // the first screen does not navigate yet: new-screen.sh adds screens that do
'
fi
write "$P/navigation/${Name}Entries.kt" <<EOF
package $pkg.presentation.navigation

import androidx.navigation3.runtime.EntryProviderScope
import $nav.NavRoute
import $nav.Navigator
import $nav.route.${Name}Route
import $screen.${Name}HomeEntry

/** The feature's screens; \`App()\` calls this once inside its \`NavigationHost\`. */
${entries_suppress}fun EntryProviderScope<NavRoute>.${name}Entries(navigator: Navigator) {
    entry<${Name}Route.Home> { ${home_entry} }
}
EOF
write "$P/model/${model}UiModel.kt" <<EOF
package $pkg.presentation.model

/** What a row shows, already formatted: the screen does no mapping (kmp-presentation-mvi). */
internal data class ${model}UiModel(
    val id: Long,
    val title: String,
)
EOF
write "$P/mapper/${model}UiMapper.kt" <<EOF
package $pkg.presentation.mapper

import $pkg.domain.model.${model}
import $pkg.presentation.model.${model}UiModel

internal fun ${model}.toUiModel(): ${model}UiModel = ${model}UiModel(id = id, title = title)
EOF
write "$P/mapper/${Name}ErrorMapper.kt" <<EOF
package $pkg.presentation.mapper

import $base.core.presentation.error.toMessage
import $base.core.presentation.form.toUiText
import $base.core.presentation.text.UiText
import $pkg.domain.model.${Name}Error

internal fun ${Name}Error.toMessage(): UiText = when (this) {
    is ${Name}Error.InvalidInput -> error.toUiText()
    is ${Name}Error.Data -> error.toMessage()
}
EOF

if [ "$with_form" = 1 ]; then
  add_event="

    data object Add : ${Name}HomeUiEvent"
  effects="internal sealed interface ${Name}HomeUiEffect {
    data object OpenCreate : ${Name}HomeUiEffect
}"
  add_branch="
        ${Name}HomeUiEvent.Add -> sendEffect(${Name}HomeUiEffect.OpenCreate)"
else
  add_event=""
  effects="/** None yet: one per navigation or one-off action, sent with sendEffect (kmp-presentation-mvi). */
internal sealed interface ${Name}HomeUiEffect"
  add_branch=""
fi
write "$P/home/${Name}HomeContract.kt" <<EOF
package $screen

import $base.core.presentation.state.LoadState
import $base.core.presentation.state.withLocalRows
import $base.core.presentation.state.withRefresh
import $pkg.presentation.model.${model}UiModel

/** The list is the main content (ADR 0011); a refresh is a flag over it, never a state of its own. */
internal data class ${Name}HomeUiState(
    val ${name}: LoadState<List<${model}UiModel>> = LoadState.Loading,
    /** A refresh runs, the user's or the screen's own. Over rows nothing shows it: see [isPullRefreshing]. */
    val isRefreshing: Boolean = false,
    /** The user pulled the list down, and that refresh still runs: the only one with an indicator. */
    val isPullRefreshing: Boolean = false,
) {
    /** The local source hasn't answered and nothing downloads: there is nothing to draw yet, for a moment. */
    val isReadingCache: Boolean get() = ${name} == LoadState.Loading && !isRefreshing
}

/** The local list arrived: rows replace whatever was shown; no rows leave the decision to the refresh. */
internal fun ${Name}HomeUiState.with${Name}(rows: List<${model}UiModel>): ${Name}HomeUiState =
    copy(${name} = ${name}.withLocalRows(rows, refreshing = isRefreshing))

/** A refresh starts (shimmer unless rows are shown) or ends after the local list was read (nothing arrived: empty). */
internal fun ${Name}HomeUiState.refreshing(busy: Boolean): ${Name}HomeUiState = copy(
    isRefreshing = busy,
    isPullRefreshing = isPullRefreshing && busy,
    ${name} = ${name}.withRefresh(busy),
)

/** The user asked for a refresh: over rows the pull indicator shows until it ends; without any, the skeleton does. */
internal fun ${Name}HomeUiState.refreshRequested(): ${Name}HomeUiState = copy(isPullRefreshing = ${name} is LoadState.Content)

internal sealed interface ${Name}HomeUiEvent {
    /** The user pulled the list down or tapped Retry. */
    data object Refresh : ${Name}HomeUiEvent${add_event}
}

$effects
EOF
write "$P/home/${Name}HomeViewModel.kt" <<EOF
package $screen

import $base.core.presentation.message.UserMessageController
import $base.core.presentation.mvi.MviViewModel
import $base.core.presentation.state.LoadState
import $pkg.domain.usecase.Observe${Name}UseCase
import $pkg.domain.usecase.Refresh${Name}UseCase
import $pkg.presentation.mapper.toMessage
import $pkg.presentation.mapper.toUiModel
import org.koin.core.annotation.KoinViewModel

/**
 * Shows the local list right away and refreshes it on open and on pull. A failure with nothing listed fills the screen;
 * with rows listed it is a message and the rows stay.
 */
@KoinViewModel
internal class ${Name}HomeViewModel(
    observe${Name}: Observe${Name}UseCase,
    private val refresh${Name}: Refresh${Name}UseCase,
    private val messages: UserMessageController,
) : MviViewModel<${Name}HomeUiState, ${Name}HomeUiEvent, ${Name}HomeUiEffect>(${Name}HomeUiState()) {
    private val localRows = collectIntoState(observe${Name}()) { rows -> with${Name}(rows.map { it.toUiModel() }) }

    init {
        refresh()
    }

    override fun onEvent(event: ${Name}HomeUiEvent) = when (event) {
        ${Name}HomeUiEvent.Refresh -> {
            updateState { refreshRequested() }
            refresh()
        }${add_branch}
    }

    // A second Refresh while one runs is ignored; the flag only shows progress.
    private fun refresh() {
        launchRefresh(Work.REFRESH, localRows, busy = { refreshing(it) }, refresh = { refresh${Name}() }) { error ->
            if (state.value.${name} is LoadState.Content) {
                messages.post(error.toMessage())
            } else {
                updateState { copy(${name} = LoadState.Error(error.toMessage())) }
            }
        }
    }

    private enum class Work { REFRESH }
}
EOF
if [ "$with_form" = 1 ]; then
  write "$P/home/${Name}HomeEntry.kt" <<EOF
package $screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import $nav.Navigator
import $nav.route.${Name}Route
import $base.core.presentation.launch.HoldLaunchScreen
import $base.core.presentation.mvi.ObserveEffects
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun ${Name}HomeEntry(navigator: Navigator) {
    val viewModel = koinViewModel<${Name}HomeViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()

    ObserveEffects(viewModel.effects) { effect ->
        when (effect) {
            ${Name}HomeUiEffect.OpenCreate -> navigator.goTo(${Name}Route.Create)
        }
    }

    // If it is part of the launch: the splash stays until the local rows, or the skeleton of a first download, are there.
    HoldLaunchScreen(koinInject(), whileWaiting = state.isReadingCache)

    ${Name}HomeScreen(state = state, onEvent = viewModel::onEvent)
}
EOF
else
  write "$P/home/${Name}HomeEntry.kt" <<EOF
package $screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import $base.core.presentation.launch.HoldLaunchScreen
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/** Takes the \`Navigator\` (and handles \`viewModel.effects\` with ObserveEffects) once the screen navigates. */
@Composable
internal fun ${Name}HomeEntry() {
    val viewModel = koinViewModel<${Name}HomeViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()

    // If it is part of the launch: the splash stays until the local rows, or the skeleton of a first download, are there.
    HoldLaunchScreen(koinInject(), whileWaiting = state.isReadingCache)

    ${Name}HomeScreen(state = state, onEvent = viewModel::onEvent)
}
EOF
fi
if [ "$with_form" = 1 ]; then
  fab="
        floatingButton = {
            FloatingButton(
                icon = AppIcons.Add,
                contentDescription = stringResource(Res.string.${name}_home_add),
                onClick = { onEvent(${Name}HomeUiEvent.Add) },
            )
        },"
  fab_imports="import $base.core.designsystem.component.FloatingButton
import $base.core.designsystem.icon.AppIcons
import $res.${name}_home_add
"
else
  fab=""
  fab_imports=""
fi
write "$P/home/${Name}HomeScreen.kt" <<EOF
package $screen

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import $base.core.designsystem.component.ListRow
import $base.core.designsystem.component.PullToRefresh
import $base.core.designsystem.component.ShimmerState
import $base.core.designsystem.component.TopBar
import $base.core.designsystem.layout.ScreenScaffold
import $base.core.designsystem.layout.Skeleton
import $base.core.designsystem.preview.AppPreviewWrapper
import $base.core.designsystem.preview.PreviewRtl
import $base.core.presentation.state.LoadState
import $base.core.presentation.state.StatefulContent
import $pkg.presentation.model.${model}UiModel
import $res.Res
${fab_imports}import $res.${name}_home_empty_body
import $res.${name}_home_empty_title
import $res.${name}_home_error_body
import $res.${name}_home_title
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ${Name}HomeScreen(state: ${Name}HomeUiState, onEvent: (${Name}HomeUiEvent) -> Unit) {
    ScreenScaffold(
        topBar = { TopBar(title = stringResource(Res.string.${name}_home_title)) },${fab}
    ) { contentPadding ->
        PullToRefresh(
            isRefreshing = state.isPullRefreshing,
            onRefresh = { onEvent(${Name}HomeUiEvent.Refresh) },
            modifier = Modifier.fillMaxSize(),
        ) {
            StatefulContent(
                state = state.${name},
                emptyTitle = stringResource(Res.string.${name}_home_empty_title),
                emptyBody = stringResource(Res.string.${name}_home_empty_body),
                errorBody = stringResource(Res.string.${name}_home_error_body),
                onRetry = { onEvent(${Name}HomeUiEvent.Refresh) },
                modifier = Modifier.fillMaxSize(),
                // Only while rows load from the server: before local ones it would show for one frame that doesn't move.
                loading = { ${Name}Skeleton() },
                showLoading = !state.isReadingCache,
            ) { rows ->
                LazyColumn(Modifier.fillMaxSize(), contentPadding = contentPadding) {
                    items(rows, key = { it.id }) { row -> ${model}Row(row) }
                }
            }
        }
    }
}

/** The loading list: [${model}Row]s in their placeholder mode, where the loaded rows will be; lazy like them, so they draw fast. */
@Composable
private fun ${Name}Skeleton() {
    Skeleton { shimmer -> LazyColumn(userScrollEnabled = false) { items(SKELETON_ROWS) { ${model}Row(placeholderRow, shimmer) } } }
}

/** One row; with [shimmer], its placeholder (the skeleton is the real row, so it lines up). */
@Composable
private fun ${model}Row(row: ${model}UiModel, shimmer: ShimmerState? = null) {
    ListRow(headline = row.title, showDivider = true, shimmer = shimmer)
}

private const val SKELETON_ROWS = 8

// The skeleton's sample row: drawn as shimmer lines, never shown or read.
private val placeholderRow = ${model}UiModel(0, "A row's title")

private val previewRows = listOf(${model}UiModel(1, "First"), ${model}UiModel(2, "Second"))

@PreviewFontScale
@PreviewLightDark
@PreviewRtl
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun ${Name}HomeContentPreview() {
    ${Name}HomeScreen(${Name}HomeUiState(${name} = LoadState.Content(previewRows)), onEvent = {})
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun ${Name}HomeEmptyPreview() {
    ${Name}HomeScreen(${Name}HomeUiState(${name} = LoadState.Empty), onEvent = {})
}
EOF
if [ "$with_form" = 1 ]; then
  add_test="

    @Test
    fun add_opensTheCreateScreen() = runViewModelTest {
        val vm = viewModel()

        vm.test {
            vm.onEvent(${Name}HomeUiEvent.Add)
            effects.awaitItem() shouldBe ${Name}HomeUiEffect.OpenCreate
        }
    }"
  add_test_imports="import $base.core.testing.viewmodel.test
"
else
  add_test=""
  add_test_imports=""
fi
write "$T/home/${Name}HomeViewModelTest.kt" <<EOF
package $screen

import $base.core.common.result.DataError
import $base.core.common.result.Result
import $base.core.presentation.error.toMessage
import $base.core.presentation.message.UserMessage
import $base.core.presentation.message.UserMessageController
import $base.core.presentation.state.LoadState
import $base.core.presentation.state.contentOrNull
import $base.core.testing.viewmodel.runViewModelTest
${add_test_imports}import $pkg.domain.model.${Name}Error
import $pkg.domain.usecase.Observe${Name}UseCase
import $pkg.domain.usecase.Refresh${Name}UseCase
import $pkg.testing.Fake${model}Repository
import $pkg.testing.${an}${model}
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlin.test.Test

class ${Name}HomeViewModelTest {
    private val repository = Fake${model}Repository()
    private val messages = UserMessageController()
    private val noInternet = ${Name}Error.Data(DataError.Network.NO_INTERNET)

    private fun viewModel() = ${Name}HomeViewModel(Observe${Name}UseCase(repository), Refresh${Name}UseCase(repository), messages)

    @Test
    fun opening_showsTheLocalRows_andRefreshes() = runViewModelTest {
        repository.${name}.value = listOf(${an}${model}(id = 1, title = "First"))

        val vm = viewModel()

        vm.state.value.${name}.contentOrNull()?.map { it.title } shouldBe listOf("First")
        repository.calls shouldBe listOf(Fake${model}Repository.REFRESH)
    }

    @Test
    fun onlyAPull_showsTheIndicator_notTheRefreshOnOpening() = runViewModelTest {
        repository.${name}.value = listOf(${an}${model}(id = 1))
        repository.gate = CompletableDeferred()
        val vm = viewModel()

        vm.state.value.isRefreshing shouldBe true
        vm.state.value.isPullRefreshing shouldBe false

        vm.onEvent(${Name}HomeUiEvent.Refresh)
        vm.state.value.isPullRefreshing shouldBe true
        repository.gate?.complete(Unit)

        vm.state.value.isPullRefreshing shouldBe false
    }

    @Test
    fun nothingListed_isEmpty_onceTheRefreshEnds() = runViewModelTest {
        viewModel().state.value.${name} shouldBe LoadState.Empty
    }

    @Test
    fun aRefreshThatEndsBeforeTheLocalRead_staysLoading_untilTheRowsArrive() = runViewModelTest {
        repository.${name}.value = listOf(${an}${model}(id = 1))
        repository.readGate = CompletableDeferred()
        val vm = viewModel()

        vm.state.value.${name} shouldBe LoadState.Loading
        repository.readGate?.complete(Unit)

        vm.state.value.${name}.contentOrNull()?.size shouldBe 1
    }

    @Test
    fun theFirstDownload_isShownWhenTheRefreshEnds_neverEmpty() = runViewModelTest {
        repository.gate = CompletableDeferred()
        repository.changeGate = CompletableDeferred() // Room hasn't told its running observers of the write yet
        val vm = viewModel()

        repository.${name}.value = listOf(${an}${model}(id = 1))
        repository.gate?.complete(Unit)

        vm.state.value.${name}.contentOrNull()?.size shouldBe 1
    }

    @Test
    fun aFailedRefresh_withNothingListed_fillsTheScreen() = runViewModelTest {
        repository.nextResult = Result.Failure(noInternet)

        viewModel().state.value.${name} shouldBe LoadState.Error(DataError.Network.NO_INTERNET.toMessage())
    }

    @Test
    fun aFailedRefresh_overRows_isAMessage_andTheRowsStay() = runViewModelTest {
        repository.${name}.value = listOf(${an}${model}(id = 1))
        val vm = viewModel()
        repository.nextResult = Result.Failure(noInternet)

        vm.onEvent(${Name}HomeUiEvent.Refresh)

        vm.state.value.${name}.contentOrNull()?.size shouldBe 1
        messages.current.first() shouldBe UserMessage(DataError.Network.NO_INTERNET.toMessage())
    }${add_test}
}
EOF
if [ "$with_form" = 1 ]; then
  ui_add_test="

    @Test
    fun add_sendsAdd() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val events = mutableListOf<${Name}HomeUiEvent>()
        setContent { AppTheme(dynamicColor = false) { ${Name}HomeScreen(${Name}HomeUiState(${name} = LoadState.Empty), onEvent = { events += it }) } }

        onNodeWithContentDescription(getString(Res.string.${name}_home_add)).performClick()

        events shouldBe listOf(${Name}HomeUiEvent.Add)
    }"
  ui_add_imports="import androidx.compose.ui.test.onNodeWithContentDescription
"
  ui_add_res="import $res.${name}_home_add
"
else
  ui_add_test=""
  ui_add_imports=""
  ui_add_res=""
fi
write "$T/home/${Name}HomeUiTest.kt" <<EOF
package $screen

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
${ui_add_imports}import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import $base.core.designsystem.theme.AppTheme
import $base.core.presentation.state.LoadState
import $base.core.presentation.text.UiText
import $base.core.testing.ui.enablePlatformAccessibilityChecks
import $pkg.presentation.model.${model}UiModel
import $res.Res
${ui_add_res}import $res.${name}_home_empty_title
import io.kotest.matchers.shouldBe
import org.jetbrains.compose.resources.getString
import kotlin.test.Test

/** On a device and the iOS simulator (\`*UiTest\` never runs on the host JVM). */
@OptIn(ExperimentalTestApi::class)
class ${Name}HomeUiTest {
    @Test
    fun theRows_areListed() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val rows = listOf(${model}UiModel(1, "First"), ${model}UiModel(2, "Second"))
        setContent { AppTheme(dynamicColor = false) { ${Name}HomeScreen(${Name}HomeUiState(${name} = LoadState.Content(rows)), onEvent = {}) } }

        onNodeWithText("First").assertIsDisplayed()
        onNodeWithText("Second").assertIsDisplayed()
    }

    @Test
    fun nothingListed_saysSo() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setContent { AppTheme(dynamicColor = false) { ${Name}HomeScreen(${Name}HomeUiState(${name} = LoadState.Empty), onEvent = {}) } }

        onNodeWithText(getString(Res.string.${name}_home_empty_title)).assertIsDisplayed()
    }

    @Test
    fun anError_offersRetry_whichRefreshes() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val events = mutableListOf<${Name}HomeUiEvent>()
        val error = LoadState.Error(UiText.Dynamic("No connection"))
        setContent { AppTheme(dynamicColor = false) { ${Name}HomeScreen(${Name}HomeUiState(${name} = error), onEvent = { events += it }) } }

        onNodeWithText("No connection").assertIsDisplayed()
        onNodeWithText("Retry").performClick() // StatefulContent's button; the test devices run in English

        events shouldBe listOf(${Name}HomeUiEvent.Refresh)
    }${ui_add_test}
}
EOF

# --- Wiring: settings, :composeApp, coverage ---------------------------------------------------------------------------
for layer in domain data testing presentation; do
  insert_after_last_or settings.gradle.kts 'include(":feature:' 'include(":' "include(\":feature:$name:$layer\")"
done
# After the last feature line in commonMain (each feature's lines end with its presentation), or the design system.
if grep -q "implementation(projects.feature.[a-z0-9]*.presentation)" composeApp/build.gradle.kts; then
  insert_after_last composeApp/build.gradle.kts ".presentation)" "            implementation(projects.feature.$name.domain)"
else
  insert_after composeApp/build.gradle.kts "implementation(projects.core.designsystem)" "            implementation(projects.feature.$name.domain)"
fi
insert_after composeApp/build.gradle.kts "projects.feature.$name.domain)" "            implementation(projects.feature.$name.data)"
insert_after composeApp/build.gradle.kts "projects.feature.$name.data)" "            implementation(projects.feature.$name.presentation)"
add_import "$app" "$pkg.presentation.navigation.${name}Entries"
if [ "$shell" = 1 ]; then
  # The first feature replaces the empty shell (remove-samples.sh): it becomes the start route, and the shell screen goes.
  NAME="$Name" FEATURE="$name" perl -0pi -e 's/startRoute = ShellRoute\.Home,/startRoute = $ENV{NAME}Route.Home,/; s/^(\s*)shellEntries\(\)$/$1$ENV{FEATURE}Entries(navigator = it)/m; s/^import [\w.]+\.route\.ShellRoute\n//m' "$app"
  add_import "$app" "$nav.route.${Name}Route"
  perl -0pi -e 's/^\s*subclassesOfSealed<ShellRoute>\(\)\n//m; s/^import [\w.]+\.route\.ShellRoute\n//m' "$serializers"
  perl -0pi -e 's/^\s*ShellRoute\.Home,\n//m; s/^import [\w.]+\.route\.ShellRoute\n//m' "$serializers_test"
  rm -f "$route_dir/ShellRoute.kt" "$(dirname "$app")/ShellHome.kt"
  # The shell screen's strings go with it.
  perl -ni -e 'print unless /<string name="shell_/' composeApp/src/commonMain/composeResources/values*/strings.xml
  if git grep -q -w ShellRoute -- '*.kt'; then fail "ShellRoute is still used: $(git grep -l -w ShellRoute -- '*.kt' | tr '\n' ' ')"; fi
else
  insert_after_last "$app" "Entries(navigator = it)" "    ${name}Entries(navigator = it)"
fi
if [ "$with_background" = 1 ]; then
  # The runtime graph test names every declared periodic task: a skipped declaration only makes the list shorter.
  graph_test="$(find composeApp/src/commonTest -name KoinGraphContractTest.kt | head -n 1)"
  [ -n "$graph_test" ] || fail "no KoinGraphContractTest.kt in composeApp/src/commonTest"
  insert_after "$graph_test" "only a shorter list: name each one." "        periodic.map { it.value } shouldContain \"$name.sync\""
  add_import "$graph_test" "io.kotest.matchers.collections.shouldContain"
fi
for layer in domain data presentation; do
  insert_after_last_or coverage/build.gradle.kts "kover(projects.feature." "kover(projects." "    kover(projects.feature.$name.$layer)"
done

if [ "$with_form" = 1 ]; then
  SCAFFOLD_NO_FORMAT=1 bash "$root/scripts/new-screen.sh" "$name" create --with-form
fi

format_sources

background_note=""
[ "$with_background" = 1 ] && background_note="
Its background sync is data/background/${Name}Tasks.kt: a periodic task scheduled at every launch (kmp-background-work)."
started=""
[ "$shell" = 1 ] && started="
It is the start route now, in place of the empty shell screen."
cat <<EOF

Generated feature/$name ($model) and wired it into settings.gradle.kts, :composeApp (App.kt), core:navigation and :coverage.$started${remote_path:+
Its first request is data/remote/resource/${Name}.kt (GET $remote_path): call client.get(${Name}()) in a remote data source.}$background_note
Next:
  - Run ./gradlew check
  - Shape ${model} after the API, then replace the in-memory ${model}RepositoryImpl with data sources (kmp-data-layer)
  - Add screens with scripts/new-screen.sh $name <screen> [--with-form] (kmp-project-conventions, feature checklist)
EOF