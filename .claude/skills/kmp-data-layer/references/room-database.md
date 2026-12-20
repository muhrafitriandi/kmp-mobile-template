# AppDatabase and its builders

Detail for **kmp-data-layer** [The database and its builders](../SKILL.md#the-database-and-its-builders). The rules stay in `SKILL.md`; this file holds the live code.

```kotlin
// core/database — AppDatabase.kt (live code, abridged: the tables, the version, its migrations and the DAOs change with every table, so they are left out)
@Database(
    // …
)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class AppDatabase : RoomDatabase() {
    // …
}

@Suppress("KotlinNoActualForExpect")
expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase> {
    override fun initialize(): AppDatabase
}
```

What the left-out parts look like (illustrative; the steps are in kmp-data-layer [Adding an entity](../SKILL.md#adding-an-entity-or-a-table-to-an-existing-feature)):

```kotlin
// Illustrative
@Database(
    entities = [ArticleEntity::class, OrderEntity::class],
    version = 5,
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 4, to = 5)],
)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class AppDatabase : RoomDatabase() {
    /** The articles feature's DAO. */
    abstract fun articleDao(): ArticleDao

    /** The `order` table. */
    abstract fun orderDao(): OrderDao
}
```

```kotlin
// core/database — commonMain/DatabaseBuilder.kt (live code, abridged: KDoc left out)
fun <T : RoomDatabase> RoomDatabase.Builder<T>.buildDatabase(dispatchers: AppDispatchers): T = setDriver(BundledSQLiteDriver())
    .setQueryCoroutineContext(dispatchers.io)
    .build()

object DatabaseFiles {
    const val APP_DATABASE: String = "app.db"
}

// commonMain — DatabaseFactory.kt (live code, abridged: KDoc left out)
expect class DatabaseFactory {
    inline fun <reified T : RoomDatabase> create(fileName: String): T
}

// androidMain — DatabaseFactory.android.kt (live code, abridged)
@Single
actual class DatabaseFactory(
    @Provided context: Context,
    @PublishedApi internal val dispatchers: AppDispatchers,
) {
    @PublishedApi internal val context: Context = context.applicationContext

    actual inline fun <reified T : RoomDatabase> create(fileName: String): T =
        Room.databaseBuilder<T>(context = context, name = context.getDatabasePath(fileName).absolutePath).buildDatabase(dispatchers)
}

// iosMain — DatabaseFactory.ios.kt (live code)
@Single
actual class DatabaseFactory(
    @PublishedApi internal val directories: AppDirectories,
    @PublishedApi internal val dispatchers: AppDispatchers,
) {
    actual inline fun <reified T : RoomDatabase> create(fileName: String): T = Room.databaseBuilder<T>(name = directories.file(fileName)).buildDatabase(dispatchers)
}

// commonMain — di/CoreDatabaseModule.kt (live code, abridged)
class CoreDatabaseModule {
    @Single
    fun appDatabase(factory: DatabaseFactory): AppDatabase = factory.create(DatabaseFiles.APP_DATABASE)

    @Single
    fun articleDao(database: AppDatabase): ArticleDao = database.articleDao()
}
```

- Android puts the file in the app's private database directory; iOS in the app's Documents directory (backed up, kept across updates).
- `DatabaseFactory` is the only platform code: the binding of a database is common code, one `@Single` function per database. `create` is inline with a reified type because Room finds the database's generated constructor (`@ConstructedBy`) that way. `CoreDatabaseModule` has one provider per DAO, each resolved in `KoinGraphContractTest`.

- **[KMP]** `AppDatabaseConstructor` has no hand-written `actual`s: Room's KSP processor generates them, which is why the `expect` carries `@Suppress("KotlinNoActualForExpect")`.
- **[Project]** `buildDatabase` is generic, so tests build their own `@Database` the same way (**kmp-integration-testing**).
- **[Project]** There is **one** `AppDatabase` by default ([ADR 0026](../../../../docs/adr/0026-one-database-by-default.md)). A second one is a `@Database` class in `core:database`, opened with `factory.create(DatabaseFiles.<NAME>)` in a `@Single` function, never built by hand or in a feature. Never call `Dispatchers.IO`.
