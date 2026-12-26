package com.yandey.kmplate.core.datastore

import com.yandey.kmplate.core.common.coroutines.ApplicationScope
import com.yandey.kmplate.core.common.storage.AppDirectories
import com.yandey.kmplate.core.testing.security.FakeDataCipher
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

/** Rejected names fail before any file is touched, so this runs on the host too. */
class DataStoreKeyValueStoreFactoryTest {
    @Test
    fun aNameWithoutTheJsonExtension_orAPath_isRejected() = runTest {
        val factory =
            DataStoreKeyValueStoreFactory(
                AppDirectories(files = "/data/app", cache = "/data/cache"),
                TestAppDispatchers(StandardTestDispatcher(testScheduler)),
                ApplicationScope(backgroundScope),
                FakeDataCipher(),
            )

        listOf("settings", "settings.txt", "../settings.json", "dir/settings.json", " ", ".json/x").forEach { name ->
            withClue("name=[$name]") { shouldThrow<IllegalArgumentException> { factory.create(name, TestSettingsSerializer) } }
        }
    }
}