#!/usr/bin/env bash
# Adds a Room table to a database (AppDatabase by default): the entity, its DAO, the database entries, the Koin binding and
# the tests.
# Usage: scripts/new-table.sh <feature> <Model> (--rows <ends> [--keep-days <n>] | --parent <Model>) [--table <name>]
#                             [--database <Name>Database [--reason "<why>"]]
#   <feature>       one lowercase word, the package under core.database: orders -> core/database/.../orders/
#   <Model>         the row's class prefix: Order -> OrderEntity, OrderDao, orderDao()
#   --rows          how a row goes away (@RowsLiveUntil); writes the DAO's function for it, which TableRowsTest wants called
#                   as soon as a feature uses the DAO
#       replaced       the next load replaces it
#       too-old        it is deleted once it is older than --keep-days
#       user           the user deletes it, nothing else does
#       sent,too-old   the server needs it first; it is deleted --keep-days after it was sent, and never before
#       sent,user      the server needs it first; after that the user deletes it
#                      (only a queue of writes to send? That is the outbox: PendingWriteStore, kmp-data-layer "Offline writes")
#   --keep-days 30  how long too-old rows stay: there is no default, it depends on the data
#   --parent Order  instead of --rows: the rows belong to a row of OrderEntity (same database, a Long id) and go with it
#   --table order   the table name (default: <Model> in snake_case, OrderLine -> order_line)
#   --database CacheDatabase  another database (ADR 0026). Its first table creates it: the @Database class at version 1,
#                   its file (DatabaseFiles.CACHE_DATABASE = "cache.db"), its binding through DatabaseFactory and its UserDataStore. Creating
#                   one needs --reason, the ADR 0026 reason it isn't AppDatabase, written into its KDoc.
# The first table of the empty shell (after remove-samples.sh) takes the placeholder's place, and the version stays 1:
# nothing has shipped yet. Every later table bumps the database's version with an auto-migration and gets a migration
# test, built from the schema Room exported for the old version, so build once and commit core/database/schemas first.
# Run it from any directory, on a clean git tree (a failed run is undone with git checkout), after remove-samples.sh if you
# remove the samples. Then ./gradlew check. Guide: kmp-data-layer "Adding an entity".
set -euo pipefail

usage() { sed -n '2,26p' "$0" | sed 's/^# \{0,1\}//'; exit 1; }
root="$(cd "$(dirname "$0")/.." && pwd)"
# shellcheck source=lib/scaffold.sh
. "$root/scripts/lib/scaffold.sh"

[ $# -ge 2 ] || usage
feature="$1" model="$2"
shift 2
table="" rows="" keep_days="" parent="" Database="AppDatabase" reason=""
while [ $# -gt 0 ]; do
  case "$1" in
    --rows) [ $# -ge 2 ] || usage; rows="$2"; shift 2 ;;
    --keep-days) [ $# -ge 2 ] || usage; keep_days="$2"; shift 2 ;;
    --parent) [ $# -ge 2 ] || usage; parent="$2"; shift 2 ;;
    --table) [ $# -ge 2 ] || usage; table="$2"; shift 2 ;;
    --database) [ $# -ge 2 ] || usage; Database="$2"; shift 2 ;;
    --reason) [ $# -ge 2 ] || usage; reason="$2"; shift 2 ;;
    *) usage ;;
  esac
done
[[ "$feature" =~ ^[a-z][a-z0-9]*$ ]] || fail "<feature> must be one lowercase word (letters and digits), e.g. orders"
[[ "$model" =~ ^[A-Z][A-Za-z0-9]*$ ]] || fail "<Model> must be a class name such as Order"
how="--rows replaced | too-old | user | sent,too-old | sent,user, or --parent <Model> (kmp-data-layer \"How rows go away\")"
if [ -n "$parent" ]; then
  [ -z "$rows" ] || fail "--parent says it already: a row goes when its $parent goes. Leave --rows out"
  [[ "$parent" =~ ^[A-Z][A-Za-z0-9]*$ ]] || fail "--parent must be a class name such as Order"
  [ "$parent" != "$model" ] || fail "a row of $model can't go with its own table: the first one has no parent"
  rows=parent
fi
case "$rows" in
  replaced) ends="RowEnd.REPLACED" ;;
  too-old) ends="RowEnd.TOO_OLD" ;;
  user) ends="RowEnd.REMOVED_BY_USER" ;;
  sent,too-old) ends="RowEnd.SENT, RowEnd.TOO_OLD" ;;
  sent,user) ends="RowEnd.SENT, RowEnd.REMOVED_BY_USER" ;;
  parent) ends="" ;; # the parent's, read below
  sent) fail "when may a sent row go? --rows sent,too-old --keep-days <n>, or --rows sent,user" ;;
  *) fail "how does a row of $model go away? $how" ;;
esac
case "$rows" in
  *too-old) [[ "$keep_days" =~ ^[1-9][0-9]*$ ]] || fail "how long does a row of $model stay? --keep-days <n>" ;;
  *) [ -z "$keep_days" ] || fail "--keep-days is only for too-old rows" ;;
esac
[ -n "$table" ] || table="$(printf '%s' "$model" | sed -E 's/([a-z0-9])([A-Z])/\1_\2/g' | tr '[:upper:]' '[:lower:]')"
[[ "$table" =~ ^[a-z][a-z0-9_]*$ ]] || fail "--table must be lowercase snake_case, e.g. order_line"
[[ "$Database" =~ ^[A-Z][A-Za-z0-9]*Database$ ]] || fail "--database must be a class name ending in Database, e.g. CacheDatabase"

cd "$root"
read_base_package
db="$base.core.database"
src() { printf 'core/database/src/%s/kotlin/%s' "$1" "$(printf '%s' "$db" | tr . /)"; }
database="$(src commonMain)/$Database.kt"
module="$(src commonMain)/di/CoreDatabaseModule.kt"
files="$(src commonMain)/DatabaseBuilder.kt"
[ -e "$module" ] || fail "core:database has no CoreDatabaseModule.kt at $module"
new_database=0
if [ ! -e "$database" ]; then
  [ "$Database" != AppDatabase ] || fail "core:database has no AppDatabase.kt at $database"
  [ -n "$reason" ] || fail "$Database doesn't exist yet: creating it needs --reason, why it can't be AppDatabase (ADR 0026: a different lifecycle, a cache that's safe to throw away, different security needs)"
  [ -e "$files" ] || fail "core:database has no DatabaseBuilder.kt (DatabaseFiles) at $files"
  new_database=1
else
  [ -z "$reason" ] || fail "--reason is only for creating a database; $Database exists"
fi
database_binding="$(printf '%s' "${Database:0:1}" | tr '[:upper:]' '[:lower:]')${Database:1}" # CacheDatabase -> cacheDatabase
file_constant="$(printf '%s' "$Database" | sed -E 's/([a-z0-9])([A-Z])/\1_\2/g' | tr '[:lower:]' '[:upper:]')" # CACHE_DATABASE
file_name="$(printf '%s' "${Database%Database}" | sed -E 's/([a-z0-9])([A-Z])/\1_\2/g' | tr '[:upper:]' '[:lower:]').db" # cache.db
Entity="${model}Entity" Dao="${model}Dao"
dao="$(printf '%s' "${model:0:1}" | tr '[:upper:]' '[:lower:]')${model:1}Dao" # Order -> orderDao
entity_file="$(src commonMain)/$feature/$Entity.kt"
dao_file="$(src commonMain)/$feature/$Dao.kt"
for file in "$entity_file" "$dao_file"; do [ ! -e "$file" ] || fail "$file already exists"; done
! grep -rq "fun $dao()" "$(src commonMain)" --include='*Database.kt' || fail "a database already has $dao()"
! grep -rqE "tableName = \"$table\"" core/database/src/commonMain || fail "a table named $table already exists"

# The @Database lines in effect: a line that is code, not a "// shell:" or other comment.
active() { grep -nE "^[[:space:]]*$1" "$database" | head -n 1 || true; }
# A new database starts at version 1 with this table: nothing to migrate.
version=1 first_table=1 in_sample_block=0
if [ "$new_database" = 0 ]; then
  entities_line="$(active 'entities = \[')"
  [ -n "$entities_line" ] || fail "$Database has no 'entities = [...]' line"
  version_line="$(active 'version = [0-9]+,')"
  [ -n "$version_line" ] || fail "$Database has no 'version = <n>,' line"
  version="$(printf '%s' "$version_line" | sed -E 's/.*version = ([0-9]+),.*/\1/')"
  # With the samples still in, the lists are sample code: remove-samples.sh would take the table out of AppDatabase again.
  in_sample_block="$(head -n "${entities_line%%:*}" "$database" | awk '/\/\/ sample:start/ { open++ } /\/\/ sample:end/ { open-- } END { print (open > 0) }')"
  first_table=0
  if [ "$version" = 1 ] && printf '%s' "$entities_line" | grep -q 'PlaceholderEntity::class'; then first_table=1; fi
fi
next=$((version + 1))
schema_dir="core/database/schemas/$db.$Database"
if [ "$first_table" = 0 ] && [ ! -e "$schema_dir/$version.json" ]; then
  fail "$schema_dir/$version.json is missing: build once (./gradlew :core:database:kspAndroidMain) so Room exports version $version, commit it, then run this again"
fi

# The parent: its class, its table and its key.
if [ -n "$parent" ]; then
  Parent="${parent}Entity"
  parent_file="$(find "$(src commonMain)" -name "$Parent.kt" | head -n 1)"
  { [ -n "$parent_file" ] && [ "$new_database" = 0 ] && grep -vE '^[[:space:]]*//' "$database" | grep -q "$Parent::class"; } || fail "$Database has no $Parent: a row can only go with a row of the same database"
  grep -qE '@PrimaryKey(\([^)]*\))? val id: Long' "$parent_file" || fail "$Parent needs '@PrimaryKey val id: Long' for --parent"
  parent_table="$(sed -nE 's/.*tableName = "([a-z0-9_]+)".*/\1/p' "$parent_file" | head -n 1)"
  [ -n "$parent_table" ] || fail "$Parent has no tableName"
  ends="$(grep -vE '^[[:space:]]*(//|\*)' "$parent_file" | sed -nE 's/^@RowsLiveUntil\((.*)\)$/\1/p')"
  [ -n "$ends" ] || fail "$Parent doesn't say how its rows go away (@RowsLiveUntil)"
  parent_package="$(sed -n 's/^package //p' "$parent_file")"
  parent_id="$(printf '%s' "${parent:0:1}" | tr '[:upper:]' '[:lower:]')${parent:1}Id" # Order -> orderId
  parent_column="$(printf '%s' "$parent" | sed -E 's/([a-z0-9])([A-Z])/\1_\2/g' | tr '[:upper:]' '[:lower:]')_id" # order_id
  parent_dao="${parent_id%Id}Dao"
fi

# Rewrites one line of the database (by its line number) with a perl substitution. Fails when the line doesn't match.
edit_line() {
  local number="$1" expression="$2" before
  before="$(cat "$database")"
  perl -i -pe "s{$expression} if \$. == $number" "$database"
  [ "$before" != "$(cat "$database")" ] || fail "$database:$number has an unexpected form, so it was not changed (undo this run with git)"
}

# Adds an item to the end of a list of the @Database annotation ("entities", "autoMigrations"), on one line or over several.
append_to_list() {
  NAME="$1" ITEM="$2" perl -0777 -i -pe '
    s{^([ \t]*)(\Q$ENV{NAME}\E = \[)([^\[\]]*?),?(\s*)\]}{
      my ($indent, $open, $items, $end) = ($1, $2, $3, $4);
      $end =~ /\n/ ? "$indent$open$items,\n$indent    $ENV{ITEM},$end]" : "$indent$open$items, $ENV{ITEM}]"
    }me' "$database"
  grep -qF "$2" "$database" || fail "could not add $2 to '$1' in $database (undo this run with git)"
}

# 1. Entity and DAO. What the entity of a child table has on top of the others.
parent_imports="" parent_doc="" parent_property="" sent_doc="" sent_property="" entity_annotation="@Entity(tableName = \"$table\")"
if [ -n "$parent" ]; then
  parent_imports="
import androidx.room3.ForeignKey
import androidx.room3.Index"
  [ "$parent_package" = "$db.$feature" ] || parent_imports="$parent_imports
import $parent_package.$Parent"
  parent_doc="
 * @property $parent_id The row of \`$parent_table\` it belongs to. It must exist before this row is written."
  parent_property="
    @ColumnInfo(name = \"$parent_column\") val $parent_id: Long,"
  entity_annotation="@Entity(
    tableName = \"$table\",
    foreignKeys = [ForeignKey(entity = $Parent::class, parentColumns = [\"id\"], childColumns = [\"$parent_column\"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(\"$parent_column\")],
)"
fi
case "$rows" in
  sent,*)
    sent_doc="
 * @property sentAtMillis When the server had it, in epoch millis; null until then."
    sent_property="
    @ColumnInfo(name = \"sent_at_millis\") val sentAtMillis: Long? = null," ;;
esac
write "$entity_file" <<EOF
package $db.$feature

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey$parent_imports
import $db.RowEnd
import $db.RowsLiveUntil

/**
 * One row of \`$table\`. Replace the columns with yours before the first release: a column added later needs a version bump.
 *
 * @property id The row id, from the source that owns the data.$parent_doc
 * @property title What the row shows.
 * @property updatedAtMillis When the row was last written, in epoch millis.$sent_doc
 */
@RowsLiveUntil($ends)
$entity_annotation
data class $Entity(
    @PrimaryKey val id: Long,$parent_property
    val title: String,
    @ColumnInfo(name = "updated_at_millis") val updatedAtMillis: Long,$sent_property
)
EOF

dao_imports="" test_imports="" parent_row="" parent_argument="" delete="" delete_test=""
mark_sent="    /** The server has row [id] since [millis]. This deletes nothing. */
    @Query(\"UPDATE \`$table\` SET sent_at_millis = :millis WHERE id = :id\")
    suspend fun markSent(id: Long, millis: Long)"
limit="
    /** The limit of [store]. */
    companion object {
        /** How long a row is kept. */
        val KEPT_FOR: Duration = $keep_days.days
    }"
case "$rows" in
  *too-old)
    dao_imports="
import androidx.room3.Transaction
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days" ;;
esac
case "$rows" in
  replaced)
    dao_imports="
import androidx.room3.Transaction"
    test_imports="
import androidx.room3.useWriterConnection
import kotlin.test.assertFails"
    delete="    /** The table becomes exactly [rows], in one transaction: a row the source no longer has goes away. */
    @Transaction
    suspend fun replaceAll(rows: List<$Entity>) {
        deleteAll()
        upsert(rows)
    }

    /** Deletes every row. Only [replaceAll] calls it. */
    @Query(\"DELETE FROM \`$table\`\")
    suspend fun deleteAll()"
    delete_test="    @Test
    fun replaceAll_leavesOnlyTheNewRows() = withDao { dao ->
        dao.replaceAll(listOf(row(1), row(2)))

        dao.replaceAll(listOf(row(2, title = \"Changed\"), row(3)))

        dao.observeAll().first() shouldBe listOf(row(2, title = \"Changed\"), row(3))
    }

    @Test
    fun aReplaceThatFails_keepsTheOldRows() = withDatabase { db ->
        db.$dao().replaceAll(listOf(row(1)))
        db.useWriterConnection { connection ->
            connection.usePrepared(\"CREATE TRIGGER refuse BEFORE INSERT ON \`$table\` WHEN NEW.id = 3 BEGIN SELECT RAISE(ABORT, 'refused'); END\") { it.step() }
        }

        assertFails { db.$dao().replaceAll(listOf(row(2), row(3))) }

        db.$dao().observeAll().first() shouldBe listOf(row(1))
    }" ;;
  too-old)
    delete="    /** Writes [rows], and deletes the ones last written more than [KEPT_FOR] before [nowMillis]. */
    @Transaction
    suspend fun store(rows: List<$Entity>, nowMillis: Long) {
        deleteOlderThan(nowMillis - KEPT_FOR.inWholeMilliseconds)
        upsert(rows)
    }

    /** Deletes the rows written before [millis]. Only [store] calls it. */
    @Query(\"DELETE FROM \`$table\` WHERE updated_at_millis < :millis\")
    suspend fun deleteOlderThan(millis: Long)
$limit"
    delete_test="    @Test
    fun store_deletesTheRowsOlderThanTheLimit_andKeepsTheOneExactlyAtIt() = withDao { dao ->
        val limit = $Dao.KEPT_FOR.inWholeMilliseconds
        dao.store(listOf(row(1)), nowMillis = 1_000)

        dao.store(listOf(row(2)), nowMillis = 1_000 + limit)
        dao.observeAll().first() shouldBe listOf(row(1), row(2))

        dao.store(emptyList(), nowMillis = 1_001 + limit)
        dao.observeAll().first() shouldBe emptyList()
    }" ;;
  sent,too-old)
    delete="    /** Writes [rows], and deletes the ones sent more than [KEPT_FOR] before [nowMillis]. One that isn't sent stays. */
    @Transaction
    suspend fun store(rows: List<$Entity>, nowMillis: Long) {
        deleteSentBefore(nowMillis - KEPT_FOR.inWholeMilliseconds)
        upsert(rows)
    }

$mark_sent

    /** Deletes the rows sent before [millis]. Only [store] calls it. */
    @Query(\"DELETE FROM \`$table\` WHERE sent_at_millis < :millis\")
    suspend fun deleteSentBefore(millis: Long)
$limit"
    delete_test="    @Test
    fun aSentRow_staysUntilTheLimit_andOneThatIsntSentStaysForever() = withDao { dao ->
        val limit = $Dao.KEPT_FOR.inWholeMilliseconds
        dao.store(listOf(row(1), row(2)), nowMillis = 1_000)

        dao.markSent(1, millis = 1_000)
        dao.store(emptyList(), nowMillis = 1_000 + limit)
        dao.observeAll().first() shouldBe listOf(row(1).copy(sentAtMillis = 1_000), row(2))

        dao.store(emptyList(), nowMillis = 1_001 + limit)
        dao.observeAll().first() shouldBe listOf(row(2))
    }" ;;
  parent)
    test_imports="
import androidx.room3.useWriterConnection
import $base.core.common.result.Result
import $db.removeEveryRow
import kotlin.test.assertFails"
    [ "$parent_package" = "$db.$feature" ] || test_imports="$test_imports
import $parent_package.$Parent"
    parent_row="
            db.$parent_dao().upsert(listOf(parent()))"
    parent_argument="$parent_id = 1, "
    delete_test="    private fun parent(title: String = \"Parent\") = $Parent(id = 1, title = title, updatedAtMillis = 1_000)

    @Test
    fun aRow_goesWithTheRowItBelongsTo() = withDatabase { db ->
        db.$dao().upsert(listOf(row(1), row(2)))

        db.useWriterConnection { connection -> connection.usePrepared(\"DELETE FROM \`$parent_table\` WHERE id = 1\") { it.step() } }

        db.$dao().observeAll().first() shouldBe emptyList()
    }

    @Test
    fun aChangedParent_keepsItsRows_andARowWithoutAParentIsRefused() = withDatabase { db ->
        db.$dao().upsert(listOf(row(1)))

        db.$parent_dao().upsert(listOf(parent(title = \"Changed\")))
        assertFails { db.$dao().upsert(listOf(row(2).copy($parent_id = 99))) }

        db.$dao().observeAll().first() shouldBe listOf(row(1))
    }

    @Test
    fun removingTheUsersData_emptiesBothTables() = withDatabase { db ->
        db.$dao().upsert(listOf(row(1)))

        db.removeEveryRow() shouldBe Result.Success(Unit)

        db.$dao().observeAll().first() shouldBe emptyList()
        db.$parent_dao().observeAll().first() shouldBe emptyList()
    }" ;;
  *) # user, sent,user
    delete="    /** Deletes the row [id], when the user asks. */
    @Query(\"DELETE FROM \`$table\` WHERE id = :id\")
    suspend fun delete(id: Long)"
    delete_test="    @Test
    fun delete_removesOnlyThatRow() = withDao { dao ->
        dao.upsert(listOf(row(1), row(2)))

        dao.delete(1)

        dao.observeAll().first() shouldBe listOf(row(2))
    }"
    if [ "$rows" = sent,user ]; then
      delete="$mark_sent

$delete"
      delete_test="$delete_test

    @Test
    fun aSentRow_stays() = withDao { dao ->
        dao.upsert(listOf(row(1)))

        dao.markSent(1, millis = 1_000)

        dao.observeAll().first() shouldBe listOf(row(1).copy(sentAtMillis = 1_000))
    }"
    fi ;;
esac
[ -z "$delete" ] || delete="

$delete"
write "$dao_file" <<EOF
package $db.$feature

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert$dao_imports
import kotlinx.coroutines.flow.Flow

/** The \`$table\` table. Reads are flows, so the UI follows every write (kmp-data-layer: Room is the source of truth). */
@Dao
interface $Dao {
    /** Every row, by id. */
    @Query("SELECT * FROM \`$table\` ORDER BY id")
    fun observeAll(): Flow<List<$Entity>>

    /** Inserts the rows, or replaces those with the same id. */
    @Upsert
    suspend fun upsert(rows: List<$Entity>)$delete
}
EOF

# 2. The database: the entity, the version and its migration, the DAO. A new one is written whole, with its file name and
#    its binding through DatabaseFactory (ADR 0026).
if [ "$new_database" = 1 ]; then
  write "$database" <<EOF
package $db

import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import $db.$feature.$Dao
import $db.$feature.$Entity

/**
 * A database apart from \`AppDatabase\` (ADR 0026): $reason
 * Every schema change bumps its version with an auto-migration and a migration test; schemas are exported to
 * \`core/database/schemas\`. Opened once, by its binding in \`CoreDatabaseModule\`, in the file \`$file_name\`.
 * v1: $table ($feature).
 */
@Database(
    entities = [$Entity::class],
    version = 1,
)
@ConstructedBy(${Database}Constructor::class)
abstract class $Database : RoomDatabase() {
    /** The \`$table\` table. */
    abstract fun $dao(): $Dao
}

/** Room's generated constructor for [$Database]; Room writes the \`actual\`s. */
@Suppress("KotlinNoActualForExpect")
expect object ${Database}Constructor : RoomDatabaseConstructor<$Database> {
    /** Creates the database instance; Room generates the body. */
    override fun initialize(): $Database
}
EOF

  write "$(dirname "$database")/${Database}UserData.kt" <<EOF
package $db

import $base.core.common.result.DataError
import $base.core.common.result.EmptyResult
import $base.core.common.storage.UserDataStore
import org.koin.core.annotation.Single

/** Every row of every table of [$Database], when the user's data is removed (ADR 0042). */
@Single
internal class ${Database}UserData(private val database: $Database) : UserDataStore {
    override val name = "$file_name"

    override suspend fun clear(): EmptyResult<DataError.Local> = database.removeEveryRow()
}
EOF
  insert_before_closing_brace "$files" <<EOF

    /** The file of [$Database]. */
    const val $file_constant: String = "$file_name"
EOF
  add_to_class_body "$module" CoreDatabaseModule <<EOF

    /** [$Database], apart from \`AppDatabase\` (ADR 0026). */
    @Single
    fun $database_binding(factory: DatabaseFactory): $Database = factory.create(DatabaseFiles.$file_constant)
EOF
  add_import "$module" "$db.$Database"
elif [ "$first_table" = 1 ]; then
  entities_number="${entities_line%%:*}"
  edit_line "$entities_number" "PlaceholderEntity::class}{$Entity::class"
  perl -i -ne "print unless m{^import \\Q$db\\E\\.placeholder\\.PlaceholderEntity\$}" "$database"
  rm -f "$(src commonMain)/placeholder/PlaceholderEntity.kt"
  rmdir "$(src commonMain)/placeholder" 2>/dev/null || true
else
  append_to_list entities "$Entity::class"
  version_number="$(active 'version = [0-9]+,' | cut -d: -f1)" # the entities may have grown by a line
  edit_line "$version_number" "version = $version,}{version = $next,"
  migration="AutoMigration(from = $version, to = $next)"
  if [ -n "$(active 'autoMigrations = \[')" ]; then
    append_to_list autoMigrations "$migration"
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
if [ "$new_database" = 0 ]; then
  add_import "$database" "$db.$feature.$Entity"
  add_import "$database" "$db.$feature.$Dao"
  add_to_class_body "$database" "$Database" <<EOF

    /** The \`$table\` table. */
    abstract fun $dao(): $Dao
EOF
fi

# 3. Koin: one provider per DAO.
add_to_class_body "$module" CoreDatabaseModule <<EOF

    /** The \`$table\` table's DAO. */
    @Single
    fun $dao(database: $Database): $Dao = database.$dao()
EOF
add_import "$module" "$db.$feature.$Dao"
# The runtime graph test resolves what every binding function provides (Konsist checks it is listed).
graph_test="$(find composeApp/src/commonTest -name KoinGraphContractTest.kt | head -n 1)"
[ -n "$graph_test" ] || fail "no KoinGraphContractTest.kt in composeApp/src/commonTest"
insert_after "$graph_test" "        koin.get<AppDatabase>()" "        koin.get<$Dao>()"
add_import "$graph_test" "$db.$feature.$Dao"
if [ "$new_database" = 1 ]; then
  insert_after "$graph_test" "        koin.get<AppDatabase>()" "        koin.get<$Database>()"
  add_import "$graph_test" "$db.$Database"
fi

# 4. Tests: the DAO on an in-memory database, and the migration from the previous version.
write "$(src commonTest)/$feature/${Dao}IntegrationTest.kt" <<EOF
package $db.$feature

import $db.$Database
import $db.buildDatabase
import $base.core.testing.coroutines.TestAppDispatchers
import $base.core.testing.database.inMemoryDatabaseBuilder
import io.kotest.matchers.shouldBe$test_imports
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

/** \`$Dao\` on a real in-memory \`$Database\`, on a device and the iOS simulator. */
@OptIn(ExperimentalCoroutinesApi::class)
class ${Dao}IntegrationTest {
    private fun withDatabase(block: suspend TestScope.($Database) -> Unit) = runTest {
        val db = inMemoryDatabaseBuilder<$Database>().buildDatabase(TestAppDispatchers(UnconfinedTestDispatcher(testScheduler)))
        try {$parent_row
            block(db)
        } finally {
            db.close()
        }
    }

    private fun withDao(block: suspend TestScope.($Dao) -> Unit) = withDatabase { block(it.$dao()) }

    private fun row(id: Long, title: String = "Row \$id") = $Entity(id = id, ${parent_argument}title = title, updatedAtMillis = 1_000)

    @Test
    fun upsertedRows_areObservedById_andASameIdReplacesTheRow() = withDao { dao ->
        dao.upsert(listOf(row(2), row(1)))
        dao.upsert(listOf(row(2, title = "Changed")))

        dao.observeAll().first() shouldBe listOf(row(1), row(2, title = "Changed"))
    }

$delete_test
}
EOF

if [ "$first_table" = 0 ]; then
  test_class="${model}MigrationIntegrationTest"
  write "$(src commonTest)/$feature/$test_class.kt" <<EOF
package $db.$feature

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import $db.$Database
import $db.buildDatabase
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
 * \`$Database\` $version → $next adds \`$table\`, on a device and the iOS simulator: a database written as version $version
 * (from the schema Room exported) opens with the current \`$Database\`. Add rows of the older tables to check they survive.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class $test_class {
    @Test
    fun version${version}To${next}_addsAnEmpty${model}Table() = runTest {
        val path = testDatabasePath("${file_name%.db}_migration_${version}_$next.db")
        BundledSQLiteDriver().open(path).run {
            createExportedSchema<$Database>(version = $version)
            close()
        }

        val db = fileDatabaseBuilder<$Database>(path).buildDatabase(TestAppDispatchers(UnconfinedTestDispatcher(testScheduler)))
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
if [ "$new_database" = 1 ]; then
  echo "Created $Database ($file_name, version 1) with $table ($Entity, $Dao), bound in CoreDatabaseModule."
  echo "Build once so Room exports its schema to core/database/schemas, and commit it with the change."
elif [ "$first_table" = 1 ]; then
  echo "Added $table ($Entity, $Dao) in place of the placeholder; AppDatabase stays at version 1."
else
  echo "Added $table ($Entity, $Dao); $Database is now version $next (auto-migration from $version)."
  echo "Build once so Room exports $schema_dir/$next.json, and commit it with the change."
fi
echo "Next: replace the columns and queries with yours, then ./gradlew check."
if [ -n "$parent" ] && ! { grep -q 'val title: String,' "$parent_file" && grep -q 'val updatedAtMillis: Long,' "$parent_file"; }; then
  echo "Note: ${Dao}IntegrationTest writes a $Parent with the columns a new table has. Give it yours."
fi
if [ "$in_sample_block" = 1 ]; then
  echo "Note: the samples are still in, so the table joined their lists in AppDatabase. Run scripts/remove-samples.sh before adding"
  echo "tables you keep: it resets AppDatabase to the shell's version 1 and would leave $Dao without its table."
fi
