#!/usr/bin/env bash
# Adds a Room table to AppDatabase: the entity, its DAO, the AppDatabase entries, the Koin binding and the tests.
# Usage: scripts/new-table.sh <feature> <Model> [--table <name>]
#   <feature>       one lowercase word, the package under core.database: orders -> core/database/.../orders/
#   <Model>         the row's class prefix: Order -> OrderEntity, OrderDao, orderDao()
#   --table order   the table name (default: <Model> in snake_case, OrderLine -> order_line)
# The first table of the empty shell (after remove-samples.sh) takes the placeholder's place, and the version stays 1:
# nothing has shipped yet. Every later table bumps the version with an auto-migration and gets a migration test, built
# from the schema Room exported for the old version, so build once and commit core/database/schemas first.
# Run it from any directory, on a clean git tree (a failed run is undone with git checkout), after remove-samples.sh if you
# remove the samples. Then ./gradlew check. Guide: kmp-data-layer "Adding an entity".
set -euo pipefail

usage() { sed -n '2,11p' "$0" | sed 's/^# \{0,1\}//'; exit 1; }
root="$(cd "$(dirname "$0")/.." && pwd)"
# shellcheck source=lib/scaffold.sh
. "$root/scripts/lib/scaffold.sh"

[ $# -ge 2 ] || usage
feature="$1" model="$2"
shift 2
table=""
while [ $# -gt 0 ]; do
  case "$1" in
    --table) [ $# -ge 2 ] || usage; table="$2"; shift 2 ;;
    *) usage ;;
  esac
done
[[ "$feature" =~ ^[a-z][a-z0-9]*$ ]] || fail "<feature> must be one lowercase word (letters and digits), e.g. orders"
[[ "$model" =~ ^[A-Z][A-Za-z0-9]*$ ]] || fail "<Model> must be a class name such as Order"
[ -n "$table" ] || table="$(printf '%s' "$model" | sed -E 's/([a-z0-9])([A-Z])/\1_\2/g' | tr '[:upper:]' '[:lower:]')"
[[ "$table" =~ ^[a-z][a-z0-9_]*$ ]] || fail "--table must be lowercase snake_case, e.g. order_line"

cd "$root"
read_base_package
db="$base.core.database"
src() { printf 'core/database/src/%s/kotlin/%s' "$1" "$(printf '%s' "$db" | tr . /)"; }
database="$(src commonMain)/AppDatabase.kt"
bindings="$(src commonMain)/di/DatabaseBindings.kt"
[ -e "$database" ] || fail "core:database has no AppDatabase.kt at $database"
[ -e "$bindings" ] || fail "core:database has no DatabaseBindings.kt at $bindings"
Entity="${model}Entity" Dao="${model}Dao"
dao="$(printf '%s' "${model:0:1}" | tr '[:upper:]' '[:lower:]')${model:1}Dao" # Order -> orderDao
entity_file="$(src commonMain)/$feature/$Entity.kt"
dao_file="$(src commonMain)/$feature/$Dao.kt"
for file in "$entity_file" "$dao_file"; do [ ! -e "$file" ] || fail "$file already exists"; done
! grep -q "fun $dao()" "$database" || fail "AppDatabase already has $dao()"
! grep -rqE "tableName = \"$table\"" core/database/src/commonMain || fail "a table named $table already exists"

# The @Database lines in effect: a line that is code, not a "// shell:" or other comment.
active() { grep -nE "^[[:space:]]*$1" "$database" | head -n 1 || true; }
entities_line="$(active 'entities = \[')"
[ -n "$entities_line" ] || fail "AppDatabase has no 'entities = [...]' line"
version_line="$(active 'version = [0-9]+,')"
[ -n "$version_line" ] || fail "AppDatabase has no 'version = <n>,' line"
version="$(printf '%s' "$version_line" | sed -E 's/.*version = ([0-9]+),.*/\1/')"
# With the samples still in, the lists are sample code: remove-samples.sh would take the table out of AppDatabase again.
in_sample_block="$(head -n "${entities_line%%:*}" "$database" | awk '/\/\/ sample:start/ { open++ } /\/\/ sample:end/ { open-- } END { print (open > 0) }')"
first_table=0
if [ "$version" = 1 ] && printf '%s' "$entities_line" | grep -q 'PlaceholderEntity::class'; then first_table=1; fi
next=$((version + 1))
schema_dir="core/database/schemas/$db.AppDatabase"
if [ "$first_table" = 0 ] && [ ! -e "$schema_dir/$version.json" ]; then
  fail "$schema_dir/$version.json is missing: build once (./gradlew :core:database:kspAndroidMain) so Room exports version $version, commit it, then run this again"
fi

# Rewrites one line of AppDatabase (by its line number) with a perl substitution.
edit_line() {
  local number="$1" expression="$2"
  perl -i -pe "s{$expression} if \$. == $number" "$database"
}

# 1. Entity and DAO.
write "$entity_file" <<EOF
package $db.$feature

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey

/**
 * One row of \`$table\`. Replace the columns with yours before the first release: a column added later needs a version bump.
 *
 * @property id The row id, from the source that owns the data.
 * @property title What the row shows.
 * @property updatedAtMillis When the row was last written, in epoch millis.
 */
@Entity(tableName = "$table")
data class $Entity(
    @PrimaryKey val id: Long,
    val title: String,
    @ColumnInfo(name = "updated_at_millis") val updatedAtMillis: Long,
)
EOF

write "$dao_file" <<EOF
package $db.$feature

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

/** The \`$table\` table. Reads are flows, so the UI follows every write (kmp-data-layer: Room is the source of truth). */
@Dao
interface $Dao {
    /** Every row, by id. */
    @Query("SELECT * FROM \`$table\` ORDER BY id")
    fun observeAll(): Flow<List<$Entity>>

    /** Inserts the rows, or replaces those with the same id. */
    @Upsert
    suspend fun upsert(rows: List<$Entity>)

    /** Deletes every row. */
    @Query("DELETE FROM \`$table\`")
    suspend fun deleteAll()
}
EOF

# 2. AppDatabase: the entity, the version and its migration, the DAO.
entities_number="${entities_line%%:*}"
version_number="${version_line%%:*}"
if [ "$first_table" = 1 ]; then
  edit_line "$entities_number" "PlaceholderEntity::class}{$Entity::class"
  perl -i -ne "print unless m{^import \\Q$db\\E\\.placeholder\\.PlaceholderEntity\$}" "$database"
  rm -f "$(src commonMain)/placeholder/PlaceholderEntity.kt"
  rmdir "$(src commonMain)/placeholder" 2>/dev/null || true
else
  edit_line "$entities_number" "\\][ \\t]*,[ \\t]*\$}{, $Entity::class],"
  edit_line "$version_number" "version = $version,}{version = $next,"
  migration="AutoMigration(from = $version, to = $next)"
  migrations_line="$(active 'autoMigrations = \[')"
  if [ -n "$migrations_line" ]; then
    edit_line "${migrations_line%%:*}" "\\][ \\t]*,[ \\t]*\$}{, $migration],"
  else
    indent="$(sed -n "${version_number}p" "$database" | sed -E 's/^([[:space:]]*).*/\1/')"
    insert_after "$database" "$(sed -n "${version_number}p" "$database")" "${indent}autoMigrations = [$migration],"
  fi
  add_import "$database" "androidx.room3.AutoMigration"
  # The version log in the class KDoc: the line before its closing " */".
  tmp="$(mktemp)"
  l=" * v$next: $table ($feature)." awk '!done && $0 == " */" { print ENVIRON["l"]; done = 1 } { print }' "$database" > "$tmp"
  replace_keeping_ending "$database" "$tmp"
fi
add_import "$database" "$db.$feature.$Entity"
add_import "$database" "$db.$feature.$Dao"
add_to_class_body "$database" AppDatabase <<EOF

    /** The \`$table\` table. */
    abstract fun $dao(): $Dao
EOF

# 3. Koin: one binding function per DAO, public in core.database.di (kmp-di-koin).
printf '\n/** The `%s` table'"'"'s DAO. */\n@Single\nfun %s(database: AppDatabase): %s = database.%s()\n' "$table" "$dao" "$Dao" "$dao" >> "$bindings"
add_import "$bindings" "$db.$feature.$Dao"
add_import "$bindings" "$db.AppDatabase"
add_import "$bindings" "org.koin.core.annotation.Single"
# The runtime graph test resolves what every binding function provides (Konsist checks it is listed).
graph_test="$(find composeApp/src/commonTest -name KoinGraphContractTest.kt | head -n 1)"
[ -n "$graph_test" ] || fail "no KoinGraphContractTest.kt in composeApp/src/commonTest"
insert_after "$graph_test" "        koin.get<AppDatabase>()" "        koin.get<$Dao>()"
add_import "$graph_test" "$db.$feature.$Dao"

# 4. Tests: the DAO on an in-memory database, and the migration from the previous version.
write "$(src commonTest)/$feature/${Dao}IntegrationTest.kt" <<EOF
package $db.$feature

import $db.AppDatabase
import $db.buildAppDatabase
import $base.core.testing.coroutines.TestAppDispatchers
import $base.core.testing.database.inMemoryDatabaseBuilder
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

/** \`$Dao\` on a real in-memory \`AppDatabase\`, on a device and the iOS simulator. */
@OptIn(ExperimentalCoroutinesApi::class)
class ${Dao}IntegrationTest {
    private fun withDao(block: suspend TestScope.($Dao) -> Unit) = runTest {
        val db = inMemoryDatabaseBuilder<AppDatabase>().buildAppDatabase(TestAppDispatchers(UnconfinedTestDispatcher(testScheduler)))
        try {
            block(db.$dao())
        } finally {
            db.close()
        }
    }

    private fun row(id: Long, title: String = "Row \$id") = $Entity(id = id, title = title, updatedAtMillis = 1_000)

    @Test
    fun upsertedRows_areObservedById_andASameIdReplacesTheRow() = withDao { dao ->
        dao.upsert(listOf(row(2), row(1)))
        dao.upsert(listOf(row(2, title = "Changed")))

        dao.observeAll().first() shouldBe listOf(row(1), row(2, title = "Changed"))
    }

    @Test
    fun deleteAll_leavesNoRow() = withDao { dao ->
        dao.upsert(listOf(row(1)))

        dao.deleteAll()

        dao.observeAll().first() shouldBe emptyList()
    }
}
EOF

if [ "$first_table" = 0 ]; then
  test_class="${model}MigrationIntegrationTest"
  write "$(src commonTest)/$feature/$test_class.kt" <<EOF
package $db.$feature

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import $db.AppDatabase
import $db.buildAppDatabase
import $db.createExportedSchema
import $base.core.testing.coroutines.TestAppDispatchers
import $base.core.testing.database.fileDatabaseBuilder
import $base.core.testing.database.testDatabasePath
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

/**
 * \`AppDatabase\` $version → $next adds \`$table\`, on a device and the iOS simulator: a database written as version $version
 * (from the schema Room exported) opens with the current \`AppDatabase\`. Add rows of the older tables to check they survive.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class $test_class {
    @Test
    fun version${version}To${next}_addsAnEmpty${model}Table() = runTest {
        val path = testDatabasePath("migration_${version}_$next.db")
        BundledSQLiteDriver().open(path).run {
            createExportedSchema<AppDatabase>(version = $version)
            close()
        }

        val db = fileDatabaseBuilder<AppDatabase>(path).buildAppDatabase(TestAppDispatchers(UnconfinedTestDispatcher(testScheduler)))
        try {
            db.$dao().observeAll().first() shouldBe emptyList()
        } finally {
            db.close()
        }
    }
}
EOF
fi

format_sources
if [ "$first_table" = 1 ]; then
  echo "Added $table ($Entity, $Dao) in place of the placeholder; AppDatabase stays at version 1."
else
  echo "Added $table ($Entity, $Dao); AppDatabase is now version $next (auto-migration from $version)."
  echo "Build once so Room exports $schema_dir/$next.json, and commit it with the change."
fi
echo "Next: replace the columns and queries with yours, then ./gradlew check."
if [ "$in_sample_block" = 1 ]; then
  echo "Note: the samples are still in, so the table joined their lists in AppDatabase. Run scripts/remove-samples.sh before adding"
  echo "tables you keep: it resets AppDatabase to the shell's version 1 and would leave $Dao without its table."
fi
