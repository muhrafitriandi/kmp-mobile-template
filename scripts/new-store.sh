#!/usr/bin/env bash
# Adds a preferences store to a feature's data module: the stored shape with its serializer and file name, the store class
# (its own Koin binding), a host test of the file's format and a test on a real file.
# Usage: scripts/new-store.sh <feature> <Name> [--preload | --temporary]
#   <feature>   an existing feature (feature/<feature>/data), one lowercase word
#   <Name>      the store's class prefix: Filters -> FiltersStore, FiltersPreferences, the file <feature>_filters.json
#   --preload   the first frame shows what it holds (a theme, a language): the store is a PreloadedKeyValueStore, bound as a
#               Preload, and LaunchGate holds the first frame until it is read (ADR 0023). Without it the store is read
#               when first asked, through data or current(), and never delays the launch.
#   --temporary the store is a TemporaryKeyValueStore, for a draft that several screens edit (ADR 0044): its value is over a
#               day after its last change and a week after it was first saved. Decide both limits for your flow.
# Run it from any directory, on a clean git tree (a failed run is undone with git checkout). Then give the stored shape your
# fields, inject the store into the repository that owns the concern, and ./gradlew check. Guide: kmp-data-layer "DataStore".
set -euo pipefail

usage() { sed -n '2,13p' "$0" | sed 's/^# \{0,1\}//'; exit 1; }
root="$(cd "$(dirname "$0")/.." && pwd)"
# shellcheck source=lib/scaffold.sh
. "$root/scripts/lib/scaffold.sh"

[ $# -ge 2 ] || usage
feature="$1" Name="$2"
shift 2
preload=0 temporary=0
while [ $# -gt 0 ]; do
  case "$1" in
    --preload) preload=1; shift ;;
    --temporary) temporary=1; shift ;;
    *) usage ;;
  esac
done
[ $((preload + temporary)) -le 1 ] || fail "a store is preloaded or temporary, not both: the first frame shows nothing that can be over"
[[ "$feature" =~ ^[a-z][a-z0-9]*$ ]] || fail "<feature> must be one lowercase word (letters and digits), e.g. orders"
[[ "$Name" =~ ^[A-Z][A-Za-z0-9]*$ ]] || fail "<Name> must be a class name such as Filters"

cd "$root"
read_base_package
build="feature/$feature/data/build.gradle.kts"
[ -e "$build" ] || fail "there is no feature/$feature/data module: generate it first (scripts/new-feature.sh $feature)"
pkg="$base.feature.$feature.data.local"
src() { printf 'feature/%s/data/src/%s/kotlin/%s' "$feature" "$1" "$(printf '%s' "$pkg" | tr . /)"; }
snake="$(printf '%s' "$Name" | sed -E 's/([a-z0-9])([A-Z])/\1_\2/g' | tr '[:upper:]' '[:lower:]')" # OrderFilters -> order_filters
constant="$(printf '%s' "$snake" | tr '[:lower:]' '[:upper:]')"
file_name="${feature}_$snake"
Store="${Name}Store" Preferences="${Name}Preferences" Serializer="${Name}Serializer" Files="${Name}Files"
store_file="$(src commonMain)/$Store.kt"
preferences_file="$(src commonMain)/$Preferences.kt"
test_file="$(src commonTest)/${Store}IntegrationTest.kt"
unit_test_file="$(src commonTest)/${Store}Test.kt"
for file in "$store_file" "$preferences_file" "$test_file" "$unit_test_file"; do [ ! -e "$file" ] || fail "$file already exists"; done
# Each store is its own file: two stores on one file would overwrite each other.
! git grep -qF "\"$file_name\" + DataStoreFiles.EXTENSION" -- '*.kt' || fail "a store already uses the file $file_name.json"

# 1. The stored shape, its serializer and its file name.
write "$preferences_file" <<EOF
package $pkg

import $base.core.datastore.DataStoreFiles
import $base.core.datastore.JsonDataStoreSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * What \`$file_name.json\` holds. Replace the field with yours. Give every field a default: a file written by an older version
 * of the app, without the field, still reads, and a missing or unreadable file reads as \`$Preferences()\`.
 */
@Serializable
internal data class $Preferences(@SerialName("enabled") val enabled: Boolean = false)

internal object $Serializer : JsonDataStoreSerializer<$Preferences>($Preferences(), $Preferences.serializer())

internal object $Files {
    const val $constant = "$file_name" + DataStoreFiles.EXTENSION
}
EOF

# 2. The store: a class of its own, so Koin tells it from every other store without a name.
if [ "$preload" = 1 ]; then
  write "$store_file" <<EOF
package $pkg

import $base.core.common.startup.Preload
import $base.core.datastore.KeyValueStoreFactory
import $base.core.datastore.PreloadedKeyValueStore
import org.koin.core.annotation.Single

/**
 * The \`$file_name.json\` file. The first frame shows what it holds, so it is preloaded (ADR 0023): \`LaunchGate\` holds the
 * first frame until it is read, and \`value\` holds the file's value from then on. It is bound as a [Preload] by hand: Koin
 * binds a class only to the interfaces it names, and [Preload] comes through [PreloadedKeyValueStore]. Created once.
 */
@Single(binds = [Preload::class])
internal class $Store(factory: KeyValueStoreFactory) : PreloadedKeyValueStore<$Preferences> by factory.createPreloaded($Files.$constant, $Serializer)
EOF
elif [ "$temporary" = 1 ]; then
  write "$store_file" <<EOF
package $pkg

import $base.core.datastore.KeyValueStoreFactory
import $base.core.datastore.TemporaryKeyValueStore
import org.koin.core.annotation.Single
import kotlin.time.Duration.Companion.days

/**
 * The \`$file_name.json\` file, for as long as the user is busy with it (ADR 0044). Once it is over, \`data\` and \`current()\` give
 * the default. Call \`clear()\` when the flow is completed or discarded, and read the store again right before the last step.
 */
@Single
internal class $Store(factory: KeyValueStoreFactory) :
    TemporaryKeyValueStore<$Preferences> by factory.createTemporary($Files.$constant, $Serializer, expiresAfter = EXPIRES_AFTER, atMost = AT_MOST) {
    private companion object {
        /** Since the last change. */
        val EXPIRES_AFTER = 1.days

        /** Since it was first saved, however often it is changed. */
        val AT_MOST = 7.days
    }
}
EOF
else
  write "$store_file" <<EOF
package $pkg

import $base.core.datastore.KeyValueStore
import $base.core.datastore.KeyValueStoreFactory
import org.koin.core.annotation.Single

/**
 * The \`$file_name.json\` file, read when first asked: \`data\` and \`current()\` start from the file, never from a default.
 * Created once.
 */
@Single
internal class $Store(factory: KeyValueStoreFactory) : KeyValueStore<$Preferences> by factory.createPersistent($Files.$constant, $Serializer)
EOF
fi

# 3. The tests: the file's format and the class on the host (Kover counts host tests only), the store on a real file in a
#    temporary directory on a device and the iOS simulator (*IntegrationTest).
write "$unit_test_file" <<EOF
package $pkg

import $base.core.testing.datastore.FakeKeyValueStore
import $base.core.testing.datastore.asFactory
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import okio.Buffer
import kotlin.test.Test

class ${Store}Test {
    @Test
    fun theStoredShape_roundTrips_andAFileWithoutAFieldReadsItsDefault() = runTest {
        val buffer = Buffer()
        $Serializer.writeTo($Preferences(enabled = true), buffer)

        $Serializer.readFrom(buffer) shouldBe $Preferences(enabled = true)
        $Serializer.readFrom(Buffer().writeUtf8("{}")) shouldBe $Preferences()
    }

    @Test
    fun theStore_readsWhatItWrote() = runTest {
        val store = $Store(FakeKeyValueStore($Preferences()).asFactory())

        store.update { it.copy(enabled = true) }

        store.current() shouldBe $Preferences(enabled = true)
    }
}
EOF

if [ "$preload" = 1 ]; then
  first_read="        store.await()

        store.value.value shouldBe $Preferences(enabled = true)"
else
  first_read="        store.current() shouldBe $Preferences(enabled = true)"
fi
if [ "$temporary" = 1 ]; then
  saved_test="    @Test
    fun aValue_isGoneOnceItIsOver() = runTest {
        val store = store()
        store.update { it.copy(enabled = true) }

        clock.advanceBy(6.hours)
        store.current() shouldBe $Preferences(enabled = true)

        clock.advanceBy(7.days)
        store.current() shouldBe $Preferences()
    }"
  time_imports='import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours'
else
  saved_test="    @Test
    fun aSavedFile_isTheFirstValue() = runTest {
        FileSystem.SYSTEM.write(directory / $Files.$constant) { writeUtf8(\"\"\"{\"enabled\":true}\"\"\") }
        val store = store()

$first_read
    }"
  time_imports=''
fi
write "$test_file" <<EOF
package $pkg

import $base.core.common.coroutines.ApplicationScope
import $base.core.common.result.Result
import $base.core.common.storage.AppDirectories
import $base.core.datastore.DataStoreKeyValueStoreFactory
import $base.core.testing.coroutines.TestAppDispatchers
import $base.core.testing.security.FakeDataCipher
import $base.core.testing.time.TestClock
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.Path
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
$time_imports

/** \`$Store\` on a real file, built the way Koin builds it (a device and the iOS simulator: \`*IntegrationTest\`). */
class ${Store}IntegrationTest {
    private val directory: Path = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "${file_name}_test_\${Random.nextLong()}"
    private val clock = TestClock()

    @BeforeTest
    fun createDirectory() = FileSystem.SYSTEM.createDirectories(directory)

    @AfterTest
    fun deleteDirectory() = FileSystem.SYSTEM.deleteRecursively(directory, mustExist = false)

    private fun TestScope.store() = $Store(
        DataStoreKeyValueStoreFactory(AppDirectories(files = directory.toString(), cache = directory.toString()), TestAppDispatchers(StandardTestDispatcher(testScheduler)), ApplicationScope(backgroundScope), FakeDataCipher(), clock),
    )

    @Test
    fun aMissingFile_readsAsTheDefault() = runTest {
        store().current() shouldBe $Preferences()
    }

$saved_test

    @Test
    fun anUpdate_isObserved() = runTest {
        val store = store()

        store.update { it.copy(enabled = true) } shouldBe Result.Success(Unit)

        store.data.first() shouldBe $Preferences(enabled = true)
    }
}
EOF

# 4. The data module's build: the serialization plugin (the stored shape is @Serializable), the device test plugin (the
#    integration test), core:datastore and core:testing.
grep -qF 'alias(libs.plugins.convention.serialization)' "$build" ||
  insert_after "$build" 'alias(libs.plugins.convention.kmp.library)' '    alias(libs.plugins.convention.serialization)'
grep -qF 'alias(libs.plugins.convention.android.device.test)' "$build" ||
  insert_after_last "$build" 'alias(libs.plugins.' '    alias(libs.plugins.convention.android.device.test)'
grep -qF 'implementation(projects.core.datastore)' "$build" ||
  insert_after "$build" "implementation(projects.feature.$feature.domain)" '            implementation(projects.core.datastore)'
grep -qF 'implementation(projects.core.testing)' "$build" ||
  insert_after "$build" 'commonTest.dependencies {' '            implementation(projects.core.testing)'

format_sources
if [ "$preload" = 1 ]; then
  echo "Added $Store ($file_name.json), preloaded: the first frame waits for it (at most LaunchGate.LIMIT)."
elif [ "$temporary" = 1 ]; then
  echo "Added $Store ($file_name.json), temporary: decide its two limits, and call clear() when the flow is completed or discarded."
else
  echo "Added $Store ($file_name.json), read when first asked."
fi
echo "Next: give $Preferences your fields, inject $Store into the repository that owns the concern, then ./gradlew check. Personal data in it? Add encrypted = true to the store's factory call."
