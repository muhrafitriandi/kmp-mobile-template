package com.yandey.kmplate.architecture

import com.lemonappdev.konsist.api.verify.assertTrue
import com.yandey.kmplate.architecture.AppSources.code
import com.yandey.kmplate.architecture.AppSources.repoPath
import io.kotest.assertions.withClue
import io.kotest.matchers.collections.shouldContainAll
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import kotlin.test.Test

/** Nothing the app keeps on the device is forgotten when the user's data is removed (ADR 0042, kmp-data-layer). */
class UserDataTest {
    private val stores by lazy { AppSources.productionClasses.filter { type -> type.parents().any { it.name == STORE } } }

    @Test
    fun whateverKeepsDataOnTheDevice_isRemovedWithTheUsersData() {
        val found = AppSources.production.filter { !it.repoPath.startsWith("/core/testing/") && STORAGE.containsMatchIn(it.code()) }.map { it.nameWithExtension }

        withClue("A file that is only on the left is new storage: give it a $STORE and name it in this list. One only on the right is gone") {
            found.toSet() shouldContainExactlyInAnyOrder REMOVED_BY.keys + KEEPS_NOTHING
        }
        withClue("Every class in this list implements $STORE") {
            stores.map { it.name } shouldContainAll REMOVED_BY.values.toSet()
        }
    }

    @Test
    fun everyDatabase_isEmptiedWithTheUsersData() {
        AppSources.productionClasses
            .filter { type -> type.parents().any { it.name == "RoomDatabase" } }
            .assertTrue { database -> stores.any { store -> store.primaryConstructor?.parameters.orEmpty().any { it.type.name == database.name } } }
    }

    @Test
    fun everyUserDataStore_isBound_soThatItIsCollected() {
        stores.assertTrue { it.hasAnnotationWithName("Single") }
    }

    private companion object {
        const val STORE = "UserDataStore"

        /** The ways this app and its platforms have to a file, a preference, a secret or a page's data. */
        val STORAGE = Regex(
            """\b(AppDirectories|SystemFileSystem|systemFileSystem|DiskCache|SharedPreferences|filesDir|noBackupFilesDir|cacheDir|dataDir|openFileOutput|""" +
                """getDatabasePath|databaseBuilder|NSUserDefaults|NSFileManager|SecItemAdd)\b|\b(WK)?WebView\(""",
        )

        /** A file that stores something, and the [STORE] that removes it. */
        val REMOVED_BY = mapOf(
            "AppImages.kt" to "AppImages",
            "DatabaseFactory.android.kt" to "DatabaseUserData",
            "DatabaseFactory.ios.kt" to "DatabaseUserData",
            "DataStoreFactory.kt" to "DataStoreKeyValueStoreFactory",
            "KeyValueStoreFactory.kt" to "DataStoreKeyValueStoreFactory",
            "EncryptedFile.kt" to "DataStoreKeyValueStoreFactory",
            "TemporaryContent.kt" to "DataStoreKeyValueStoreFactory",
            "SecureStoreImpl.kt" to "SecretsUserData",
            "PickedCopies.kt" to "PickedFilesUserData",
            "FileDownloads.kt" to "FileDownloadsImpl",
            "HandedFiles.kt" to "HandedFiles",
            "NotificationPictures.kt" to "NotificationsUserData",
            "LanguageSettingImpl.kt" to "LanguageUserData",
            "PlatformWebView.android.kt" to "WebPagesUserData",
            "PlatformWebView.ios.kt" to "WebPagesUserData",
            "WebPagesUserData.kt" to "WebPagesUserData",
        )

        /** Files that name a storage and keep nothing of the user in it. */
        val KEEPS_NOTHING = setOf(
            // Where the folders are, and how Okio reaches them.
            "AppDirectories.kt",
            "PlatformAppBindings.android.kt",
            "PlatformAppBindings.ios.kt",
            "SystemFileSystem.android.kt",
            "SystemFileSystem.ios.kt",
            "TemporaryFiles.ios.kt",
            // Its folder belongs to PickedCopies and FileDownloads.
            "CachedFiles.kt",
            // iOS's copy of a picture, which iOS takes or the app deletes at once.
            "NotificationPicture.kt",
            // Reads a file to send it.
            "FileBody.kt",
            // iOS's temporary copy of a picked file, deleted once PickedCopies has its own.
            "FilePicker.ios.kt",
            "PickedFilesImpl.kt",
            // An empty file that says the app was opened before, and a look for the files of a jailbreak.
            "EarlierInstall.kt",
            "IosIntegrityChecks.kt",
        )
    }
}