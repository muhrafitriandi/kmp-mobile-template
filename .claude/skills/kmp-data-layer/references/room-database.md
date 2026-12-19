# AppDatabase and its builders

Detail for **kmp-data-layer** [The database and its builders](../SKILL.md#the-database-and-its-builders). The rules stay in `SKILL.md`; this file holds the live code.

```kotlin
// core/database — AppDatabase.kt (live code, abridged: the schema history line and the KDoc of the DAOs left out)
/**
 * The app's one database. Every schema change bumps [AppDatabase]'s version with an auto-migration (or a manual `Migration`
 * when Room can't infer it) and a migration test; schemas are exported to `core/database/schemas`.
 */
@Database(
    // sample:start articles backgroundtasks
    entities = [ArticleEntity::class, ArticlePageStateEntity::class, TaskEventEntity::class, TimerRunEntity::class],
    version = 4,
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3), AutoMigration(from = 3, to = 4, spec = BackgroundTasksV3ToV4::class)],
    // sample:end
    // shell:articles entities = [PlaceholderEntity::class],
    // shell:articles version = 1,
)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class AppDatabase : RoomDatabase() {
    // sample:start articles
    abstract fun articleDao(): ArticleDao
    // sample:end

    // sample:start backgroundtasks
    abstract fun taskEventDao(): TaskEventDao

    abstract fun timerRunDao(): TimerRunDao
    // sample:end
}

@Suppress("KotlinNoActualForExpect")
expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase> {
    override fun initialize(): AppDatabase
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
- `PlatformDatabaseBindings.ios.kt` is the same as Android's without the context. `CoreDatabaseModule` has one provider per DAO.

- **[KMP]** `AppDatabaseConstructor` has no hand-written `actual`s: Room's KSP processor generates them, which is why the `expect` carries `@Suppress("KotlinNoActualForExpect")`.
- **[Project]** `buildAppDatabase` is generic, so tests build their own `@Database` the same way (**kmp-integration-testing**).
- **[Project]** There is **one** `AppDatabase` for the app. Never call `Dispatchers.IO` or build a second database in a feature.
