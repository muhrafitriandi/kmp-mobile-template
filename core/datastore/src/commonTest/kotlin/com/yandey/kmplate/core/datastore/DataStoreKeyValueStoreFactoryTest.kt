package com.yandey.kmplate.core.datastore

import com.yandey.kmplate.core.common.coroutines.ApplicationScope
import com.yandey.kmplate.core.common.storage.AppDirectories
import com.yandey.kmplate.core.testing.security.FakeDataCipher
import com.yandey.kmplate.core.testing.time.TestClock
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.days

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
                TestClock(),
            )

        listOf("settings", "settings.txt", "../settings.json", "dir/settings.json", " ", ".json/x").forEach { name ->
            withClue("name=[$name]") {
                shouldThrow<IllegalArgumentException> { factory.createPersistent(name, TestSettingsSerializer) }
                shouldThrow<IllegalArgumentException> { factory.createTemporary(name, TestSettingsSerializer, expiresAfter = 1.days, atMost = 7.days) }
            }
        }
        listOf(0.days to 7.days, 7.days to 1.days).forEach { (expiresAfter, atMost) ->
            shouldThrow<IllegalArgumentException> { factory.createTemporary("draft.json", TestSettingsSerializer, expiresAfter, atMost) }
        }
    }
}