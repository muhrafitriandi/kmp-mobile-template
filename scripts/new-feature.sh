#!/usr/bin/env bash
# Generates a new feature from the shape of the reference feature: feature/<name>/{domain,data,presentation,testing}.
# Usage: scripts/new-feature.sh <name> [--remote <path>]   (<name>: one lowercase word, e.g. orders; prefix Orders)
#   --remote v1/orders/  also writes the feature's first typed request, data/remote/resource/<Name>.kt (ADR 0016).
# Run it from any directory, on a clean git tree, then build the screens (docs/NEW_PROJECT.md, kmp-module-structure).
set -euo pipefail

usage() { sed -n '2,5p' "$0" | sed 's/^# \{0,1\}//'; exit 1; }
fail() { echo "error: $*" >&2; exit 1; }

[ $# -eq 1 ] || [ $# -eq 3 ] || usage
name="$1"
[[ "$name" =~ ^[a-z][a-z0-9]*$ ]] || fail "<name> must be one lowercase word (letters and digits), e.g. settings"
remote_path=""
if [ $# -eq 3 ]; then
  [ "$2" = "--remote" ] || usage
  remote_path="$3"
  # Relative to the environment's base URL: a leading / or a host would bypass its base path (kmp-network).
  [[ "$remote_path" =~ ^[A-Za-z0-9][A-Za-z0-9._~/-]*$ ]] || fail "--remote takes a relative path such as v1/orders/ (no leading /, host, query or {parameter})"
fi

root="$(cd "$(dirname "$0")/.." && pwd)"
cd "$root"
[ ! -e "feature/$name" ] || fail "feature/$name already exists"

# The app's base package, read from the code, so the script still works after scripts/rename-template.sh.
nav_route="$(find core/navigation/src/commonMain -name NavRoute.kt | head -n 1)"
[ -n "$nav_route" ] || fail "core/navigation has no NavRoute.kt"
base="$(sed -n 's/^package \(.*\)\.core\.navigation$/\1/p' "$nav_route")"
[ -n "$base" ] || fail "could not read the base package from $nav_route"

Name="$(printf '%s' "${name:0:1}" | tr '[:lower:]' '[:upper:]')${name:1}" # bash 3.2 (macOS) has no ${name^}
pkg="$base.feature.$name"
nav="$base.core.navigation"
dir() { printf 'feature/%s/%s/src/%s/kotlin/%s' "$name" "$1" "$2" "$(printf '%s' "$pkg.$1" | tr . /)"; }
route_file="$(dirname "$nav_route")/route/${Name}Route.kt"
[ ! -e "$route_file" ] || fail "$route_file already exists"

# Writes stdin to a file without a final newline (the repository's style; ktlint keeps it that way).
write() { mkdir -p "$(dirname "$1")"; printf '%s' "$(cat)" > "$1"; }
# Inserts a line after the first line matching a fixed string, or fails loudly: a silent miss would leave the feature unwired.
insert_after() {
  local file="$1" anchor="$2" line="$3" tmp
  grep -qF -- "$anchor" "$file" || fail "$file has no line \"$anchor\" to add \"$line\" after"
  tmp="$(mktemp)"
  awk -v a="$anchor" -v l="$line" '{ print } !done && index($0, a) { print l; done = 1 }' "$file" > "$tmp"
  # Keep the file's own ending: awk always ends with a newline.
  if [ -n "$(tail -c 1 "$file")" ]; then printf '%s' "$(cat "$tmp")" > "$file"; else cat "$tmp" > "$file"; fi
  rm -f "$tmp"
}
# Inserts after the last line that contains a fixed string (keeps lists such as includes in order).
insert_after_last() {
  local file="$1" anchor="$2" line="$3" last
  last="$(grep -nF -- "$anchor" "$file" | tail -n 1 | cut -d: -f2-)"
  [ -n "$last" ] || fail "$file has no line containing \"$anchor\""
  insert_after "$file" "$last" "$line"
}

echo "Generating feature '$name' ($pkg)"

# --- Route group (core:navigation) -------------------------------------------------------------------------------------
write "$route_file" <<EOF
package $nav.route

import $nav.NavRoute
import kotlinx.serialization.Serializable

/** The $name feature's destinations. Routes carry ids, never domain models (kmp-navigation). */
@Serializable // on the group too: subclassesOfSealed needs the sealed serializer
sealed interface ${Name}Route : NavRoute {
    @Serializable
    data object Home : ${Name}Route
}
EOF
serializers="$(dirname "$nav_route")/RouteSerializers.kt"
insert_after "$serializers" "import kotlinx.serialization.ExperimentalSerializationApi" "import $nav.route.${Name}Route"
insert_after_last "$serializers" "subclassesOfSealed<" "        subclassesOfSealed<${Name}Route>()"
serializers_test="$(find core/navigation/src/commonTest -name RouteSerializersTest.kt | head -n 1)"
insert_after "$serializers_test" "import kotlinx.serialization.PolymorphicSerializer" "import $nav.route.${Name}Route"
insert_after "$serializers_test" "val routes: List<NavRoute> = listOf(" "            ${Name}Route.Home,"

# --- domain ------------------------------------------------------------------------------------------------------------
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
write "$(dir domain commonMain)/di/${Name}DomainModule.kt" <<EOF
package $pkg.domain.di

import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module

@Module
@ComponentScan("$pkg.domain")
@Configuration
class ${Name}DomainModule
EOF

# --- data --------------------------------------------------------------------------------------------------------------
if [ -n "$remote_path" ]; then
  data_plugins="    alias(libs.plugins.convention.kmp.library)
    alias(libs.plugins.convention.serialization)
    alias(libs.plugins.convention.koin)"
  data_dependencies="            implementation(projects.feature.$name.domain)
            implementation(projects.core.network)
            // Add what else the repositories read: projects.core.database, projects.core.datastore."
else
  data_plugins="    alias(libs.plugins.convention.kmp.library)
    alias(libs.plugins.convention.koin)"
  data_dependencies="            implementation(projects.feature.$name.domain)
            // Add what the repositories read: projects.core.network, projects.core.database, projects.core.datastore."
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
# No sources yet: Fake<Name>Repository and a<Model>() builders go here once the domain has them.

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
write "feature/$name/presentation/src/commonMain/composeResources/values/strings.xml" <<EOF
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="${name}_home_title">$Name</string>
    <string name="${name}_home_back">Back</string>
    <string name="${name}_home_empty_title">Nothing here yet</string>
    <string name="${name}_home_empty_body">This screen was generated by new-feature.sh.</string>
</resources>
EOF
# Every other app language gets a copy to translate (LocalizationTest: same keys in every locale). The list is read from
# AppLanguages.supported, so an app that adds a language gets it here too. Android still reports some languages by
# their old code (Indonesian as "in"), and Compose resources need an exact copy under that code as well.
languages_file="$(find core/common/src/commonMain -name AppLanguages.kt | head -n 1)"
[ -n "$languages_file" ] || fail "core/common has no AppLanguages.kt"
languages="$(sed -n 's/.*val supported: List<String> = listOf(\(.*\)).*/\1/p' "$languages_file" | tr -d '" ' | tr , ' ')"
[ -n "$languages" ] || fail "could not read AppLanguages.supported from $languages_file"
strings="feature/$name/presentation/src/commonMain/composeResources"
translated="$(printf '%s\n' $languages | tail -n +2)" # the first language is the default, in values/
for language in $translated; do
  sed 's|^<resources>$|<!-- Copied from values/ by new-feature.sh: translate before release. -->\
<resources>|' "$strings/values/strings.xml" | write "$strings/values-$language/strings.xml"
  case "$language" in id) legacy=in ;; he) legacy=iw ;; yi) legacy=ji ;; *) legacy="" ;; esac
  if [ -n "$legacy" ]; then
    mkdir -p "$strings/values-$legacy"
    cp "$strings/values-$language/strings.xml" "$strings/values-$legacy/strings.xml"
  fi
done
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
write "$P/navigation/${Name}Entries.kt" <<EOF
package $pkg.presentation.navigation

import androidx.navigation3.runtime.EntryProviderScope
import $nav.NavRoute
import $nav.Navigator
import $nav.route.${Name}Route
import $screen.${Name}HomeEntry

/** The feature's screens; \`App()\` calls this once inside its \`NavigationHost\`. */
fun EntryProviderScope<NavRoute>.${name}Entries(navigator: Navigator) {
    entry<${Name}Route.Home> { ${Name}HomeEntry(navigator) }
}
EOF
write "$P/home/${Name}HomeContract.kt" <<EOF
package $screen

data class ${Name}HomeUiState(
    val isLoading: Boolean = false,
)

sealed interface ${Name}HomeUiEvent {
    data object Back : ${Name}HomeUiEvent
}

sealed interface ${Name}HomeUiEffect {
    data object NavigateBack : ${Name}HomeUiEffect
}
EOF
write "$P/home/${Name}HomeViewModel.kt" <<EOF
package $screen

import $base.core.presentation.mvi.MviViewModel
import org.koin.core.annotation.KoinViewModel

@KoinViewModel
class ${Name}HomeViewModel : MviViewModel<${Name}HomeUiState, ${Name}HomeUiEvent, ${Name}HomeUiEffect>(${Name}HomeUiState()) {
    override fun onEvent(event: ${Name}HomeUiEvent) = when (event) {
        ${Name}HomeUiEvent.Back -> sendEffect(${Name}HomeUiEffect.NavigateBack)
    }
}
EOF
write "$P/home/${Name}HomeEntry.kt" <<EOF
package $screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import $nav.Navigator
import $base.core.presentation.mvi.ObserveEffects
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun ${Name}HomeEntry(navigator: Navigator) {
    val viewModel = koinViewModel<${Name}HomeViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()

    ObserveEffects(viewModel.effects) { effect ->
        when (effect) {
            ${Name}HomeUiEffect.NavigateBack -> navigator.goBack()
        }
    }

    ${Name}HomeScreen(state = state, onEvent = viewModel::onEvent)
}
EOF
write "$P/home/${Name}HomeScreen.kt" <<EOF
package $screen

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import $base.core.designsystem.component.EmptyState
import $base.core.designsystem.component.TopBar
import $base.core.designsystem.icon.AppIcons
import $base.core.designsystem.preview.AppPreviewWrapper
import $base.core.designsystem.theme.Spacing
import $res.Res
import $res.${name}_home_back
import $res.${name}_home_empty_body
import $res.${name}_home_empty_title
import $res.${name}_home_title
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ${Name}HomeScreen(state: ${Name}HomeUiState, onEvent: (${Name}HomeUiEvent) -> Unit) {
    Scaffold(
        topBar = {
            TopBar(
                title = stringResource(Res.string.${name}_home_title),
                navigationIcon = AppIcons.ArrowBack,
                onNavigationClick = { onEvent(${Name}HomeUiEvent.Back) },
                navigationContentDescription = stringResource(Res.string.${name}_home_back),
            )
        },
    ) { padding ->
        val modifier = Modifier.fillMaxSize().padding(padding)
        when {
            state.isLoading -> Unit

            else -> EmptyState(
                title = stringResource(Res.string.${name}_home_empty_title),
                body = stringResource(Res.string.${name}_home_empty_body),
                icon = AppIcons.Info,
                modifier = modifier.padding(Spacing.L),
            )
        }
    }
}

@PreviewFontScale
@PreviewLightDark
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun ${Name}HomeScreenPreview() {
    ${Name}HomeScreen(${Name}HomeUiState(), onEvent = {})
}
EOF
write "$T/home/${Name}HomeViewModelTest.kt" <<EOF
package $screen

import app.cash.turbine.test
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ${Name}HomeViewModelTest {
    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun back_navigatesBack() = runTest {
        val viewModel = ${Name}HomeViewModel()

        viewModel.effects.test {
            viewModel.onEvent(${Name}HomeUiEvent.Back)
            awaitItem() shouldBe ${Name}HomeUiEffect.NavigateBack
        }
    }
}
EOF
write "$T/home/${Name}HomeUiTest.kt" <<EOF
package $screen

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import $base.core.designsystem.theme.AppTheme
import $base.core.testing.ui.enablePlatformAccessibilityChecks
import $res.Res
import $res.${name}_home_back
import $res.${name}_home_empty_title
import io.kotest.matchers.shouldBe
import org.jetbrains.compose.resources.getString
import kotlin.test.Test

/** On a device and the iOS simulator (\`*UiTest\` never runs on the host JVM). */
@OptIn(ExperimentalTestApi::class)
class ${Name}HomeUiTest {
    @Test
    fun theEmptyState_isShown_andBackIsSent() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val events = mutableListOf<${Name}HomeUiEvent>()
        setContent { AppTheme(dynamicColor = false) { ${Name}HomeScreen(${Name}HomeUiState(), onEvent = { events += it }) } }

        onNodeWithText(getString(Res.string.${name}_home_empty_title)).assertIsDisplayed()
        onNodeWithContentDescription(getString(Res.string.${name}_home_back)).performClick()

        events shouldBe listOf(${Name}HomeUiEvent.Back)
    }
}
EOF

# --- Wiring: settings, :composeApp, coverage ---------------------------------------------------------------------------
for layer in domain data testing presentation; do
  insert_after_last settings.gradle.kts 'include(":feature:' "include(\":feature:$name:$layer\")"
done
# After the last feature's presentation line (commonMain), not its testing line (commonTest).
insert_after_last composeApp/build.gradle.kts ".presentation)" "            implementation(projects.feature.$name.domain)"
insert_after composeApp/build.gradle.kts "projects.feature.$name.domain)" "            implementation(projects.feature.$name.data)"
insert_after composeApp/build.gradle.kts "projects.feature.$name.data)" "            implementation(projects.feature.$name.presentation)"
app="$(find composeApp/src/commonMain -name App.kt | head -n 1)"
insert_after "$app" "import $nav.NavigationHost" "import $pkg.presentation.navigation.${name}Entries"
insert_after_last "$app" "Entries(navigator = it)" "            ${name}Entries(navigator = it)"
for layer in domain data presentation; do
  insert_after_last coverage/build.gradle.kts "kover(projects.feature." "    kover(projects.feature.$name.$layer)"
done

# Sorts the imports added above and regenerates the module graph in docs/ARCHITECTURE.md. GRADLE overrides the command.
# No build cache: a cached format task restores its report without formatting the files again.
"${GRADLE:-./gradlew}" --quiet --no-build-cache ktlintFormat generateModuleGraph

cat <<EOF

Generated feature/$name and wired it into settings.gradle.kts, :composeApp (App.kt), core:navigation and :coverage.${remote_path:+
Its first request is data/remote/resource/${Name}.kt (GET $remote_path): call client.get(${Name}()) in a remote data source.}
Next:
  - Run ./gradlew check
  - Navigate to ${Name}Route.Home from another feature (navigator.goTo), or make it the start route in App.kt
  - Build the domain (models, <Name>Error, repository interface, use cases), the data layer and the screens
    from the shape of the reference feature (kmp-project-conventions, feature checklist)
EOF
