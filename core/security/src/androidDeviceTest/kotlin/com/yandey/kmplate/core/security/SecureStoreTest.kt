package com.yandey.kmplate.core.security

import androidx.test.platform.app.InstrumentationRegistry
import com.yandey.kmplate.core.common.coroutines.AppDispatchers
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import java.io.File
import kotlin.test.Test

/** Runs the shared contract against the real Android Keystore (device or emulator). */
class SecureStoreTest : SecureStoreContractTest() {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private val dispatchers = object : AppDispatchers {
        override val main = Dispatchers.Main
        override val io = Dispatchers.IO
        override val default = Dispatchers.Default
    }

    override fun createStore(): SecureStore = SecureStoreImpl(context, dispatchers)

    @Test
    fun theValueIsNeverStoredInPlainText() = runTest {
        val secret = "plain-text-secret-123"
        store.put("token", secret)

        val file = File(context.applicationInfo.dataDir, "shared_prefs/${KeystoreConfig.PREFERENCES_FILE}.xml")
        withClue("no preferences file at $file") { file.exists() shouldBe true }
        withClue("the secret is readable in $file") { (secret in file.readText()) shouldBe false }
    }
}