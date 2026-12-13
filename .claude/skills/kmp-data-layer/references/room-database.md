# AppDatabase and its builders

Detail for **kmp-data-layer** [The database and its builders](../SKILL.md#the-database-and-its-builders). The rules stay in `SKILL.md`; this file holds the live code.

```kotlin
// core/database — AppDatabase.kt (live code)
/**
 * The app's one database. Every schema change bumps [AppDatabase]'s version with an auto-migration (or a manual `Migration`
 * when Room can't infer it) and a migration test; schemas are exported to `core/database/schemas`.
 * v1: articles. v2: article_page_state.
 */
@Database(
    entities = [ArticleEntity::class, ArticlePageStateEntity::class],
    version = 2,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
@ConstructedBy(AppDatabaseConstructor::class)
public abstract class AppDatabase : RoomDatabase() {
    public abstract fun articleDao(): ArticleDao
}

@Suppress("KotlinNoActualForExpect")
public expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase> {
    override fun initialize(): AppDatabase
}
```

```kotlin
// core/database — commonMain/DatabaseBuilder.kt (live code, abridged: KDoc left out)
public fun <T : RoomDatabase> RoomDatabase.Builder<T>.buildAppDatabase(dispatchers: AppDispatchers): T = setDriver(BundledSQLiteDriver())
    .setQueryCoroutineContext(dispatchers.io)
    .build()

public object DatabaseFiles {
    public const val APP_DATABASE: String = "app.db"
}

// androidMain — DatabaseBuilder.android.kt (live code, abridged)
public inline fun <reified T : RoomDatabase> databaseBuilder(context: Context, fileName: String = DatabaseFiles.APP_DATABASE): RoomDatabase.Builder<T> {
    // …
}

// iosMain — DatabaseBuilder.ios.kt (live code)
public inline fun <reified T : RoomDatabase> databaseBuilder(path: String): RoomDatabase.Builder<T> = Room.databaseBuilder<T>(name = path)

// androidMain — di/PlatformDatabaseBindings.android.kt (live code)
@Single
public fun appDatabase(@Provided context: Context, dispatchers: AppDispatchers): AppDatabase = databaseBuilder<AppDatabase>(context).buildAppDatabase(dispatchers)

// iosMain — di/PlatformDatabaseBindings.ios.kt (live code): the file in the app's Documents directory (AppDirectories)
@Single
public fun appDatabase(directories: AppDirectories, dispatchers: AppDispatchers): AppDatabase =
    databaseBuilder<AppDatabase>(directories.file(DatabaseFiles.APP_DATABASE)).buildAppDatabase(dispatchers)

// commonMain — di/CoreDatabaseModule.kt (live code, abridged)
public class CoreDatabaseModule {
    @Single
    public fun articleDao(database: AppDatabase): ArticleDao = database.articleDao()
}
```

- Android puts the file in the app's private database directory; iOS in the app's Documents directory (backed up, kept across updates).
- `PlatformDatabaseBindings.ios.kt` is the same as Android's without the context. `CoreDatabaseModule` has one provider per DAO.

- **[KMP]** `AppDatabaseConstructor` has no hand-written `actual`s: Room's KSP processor generates them, which is why the `expect` carries `@Suppress("KotlinNoActualForExpect")`.
- **[Project]** `buildAppDatabase` is generic, so tests build their own `@Database` the same way (**kmp-integration-testing**).
- **[Project]** There is **one** `AppDatabase` for the app. Never call `Dispatchers.IO` or build a second database in a feature.
