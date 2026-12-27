package com.yandey.kmplate.core.security

import com.yandey.kmplate.core.common.result.Result
import io.kotest.matchers.shouldBe
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.test.runTest
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUUID
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

/** On the real Keychain and a real folder, in which the app's files would be. */
@OptIn(ExperimentalForeignApi::class)
class EarlierInstallTest {
    private val files = NSFileManager.defaultManager
    private val folder = NSTemporaryDirectory() + NSUUID().UUIDString
    private val tokens = SecureStoreImpl(service = "$TEST_SERVICE.tokens")
    private val keys = SecureStoreImpl(service = "$TEST_SERVICE.keys")

    @BeforeTest
    fun keepSecretsOfAnEarlierInstall() = runTest {
        files.createDirectoryAtPath(folder, withIntermediateDirectories = true, attributes = null, error = null)
        tokens.put("token", "old")
        keys.put("key", "old")
    }

    @AfterTest
    fun cleanUp() = runTest {
        tokens.clear()
        keys.clear()
        files.removeItemAtPath(folder, error = null)
    }

    private fun launch(filesFolder: String = folder) = forgetEarlierInstall(filesFolder, listOf("$TEST_SERVICE.tokens", "$TEST_SERVICE.keys"))

    @Test
    fun theFirstLaunchAfterAReinstall_forgetsEverySecret() = runTest {
        launch()

        tokens.get("token") shouldBe Result.Success(null)
        keys.get("key") shouldBe Result.Success(null)
    }

    @Test
    fun theFirstLaunchAfterAnUpdate_keepsThem_alsoFromAVersionThatDidNotDoThis() = runTest {
        files.createFileAtPath("$folder/app.db", contents = null, attributes = null)

        launch()

        tokens.get("token") shouldBe Result.Success("old")
        keys.get("key") shouldBe Result.Success("old")
    }

    @Test
    fun aSecondLaunch_keepsWhatTheFirstOneStored_evenIfTheAppWroteNoFile() = runTest {
        launch()
        tokens.put("token", "new")

        launch()

        tokens.get("token") shouldBe Result.Success("new")
    }

    @Test
    fun aFolderThatCannotBeRead_isNoFirstLaunch() = runTest {
        launch(filesFolder = "$folder/missing")

        tokens.get("token") shouldBe Result.Success("old")
    }

    private companion object {
        const val TEST_SERVICE = "com.yandey.kmplate.securestore.test.install"
    }
}