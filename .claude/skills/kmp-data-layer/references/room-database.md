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
fun <T : RoomDatabase> RoomDatabase.Builder<T>.buildAppDatabase(dispatchers: AppDispatchers): T = setDriver(BundledSQLiteDriver())
    .setQueryCoroutineContext(dispatchers.io)
    .build()

object DatabaseFiles {
    const val APP_DATABASE: String = "app.db"
}

// androidMain — DatabaseBuilder.android.kt (live code, abridged)
inline fun <reified T : RoomDatabase> databaseBuilder(context: Context, fileName: String = DatabaseFiles.APP_DATABASE): RoomDatabase.Builder<T> {
    // …
}

// iosMain — DatabaseBuilder.ios.kt (live code)
inline fun <reified T : RoomDatabase> databaseBuilder(path: String): RoomDatabase.Builder<T> = Room.databaseBuilder<T>(name = path)

// androidMain — di/PlatformDatabaseBindings.android.kt (live code)
@Single
fun appDatabase(@Provided context: Context, dispatchers: AppDispatchers): AppDatabase = databaseBuilder<AppDatabase>(context).buildAppDatabase(dispatchers)

// iosMain — di/PlatformDatabaseBindings.ios.kt (live code): the file in the app's Documents directory (AppDirectories)
@Single
fun appDatabase(directories: AppDirectories, dispatchers: AppDispatchers): AppDatabase =
    databaseBuilder<AppDatabase>(directories.file(DatabaseFiles.APP_DATABASE)).buildAppDatabase(dispatchers)

// commonMain — di/CoreDatabaseModule.kt (live code, abridged)
class CoreDatabaseModule {
    @Single
    fun articleDao(database: AppDatabase): ArticleDao = database.articleDao()
}
```

- Android puts the file in the app's private database directory; iOS in the app's Documents directory (backed up, kept across updates).
- `PlatformDatabaseBindings.ios.kt` is the same as Android's without the context. `CoreDatabaseModule` has one provider per DAO, each resolved in `KoinGraphContractTest`.

- **[KMP]** `AppDatabaseConstructor` has no hand-written `actual`s: Room's KSP processor generates them, which is why the `expect` carries `@Suppress("KotlinNoActualForExpect")`.
- **[Project]** `buildAppDatabase` is generic, so tests build their own `@Database` the same way (**kmp-integration-testing**).
- **[Project]** There is **one** `AppDatabase` for the app. Never call `Dispatchers.IO` or build a second database in a feature.
