package com.yandey.kmplate.core.security

import com.yandey.kmplate.core.common.result.Result
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

/** The behavior every platform's [SecureStore] must have. Each platform test subclasses it with its real implementation. */
abstract class SecureStoreContractTest {
    protected abstract fun createStore(): SecureStore

    protected lateinit var store: SecureStore

    @BeforeTest
    fun setUp() = runTest {
        store = createStore()
        store.clear()
    }

    @AfterTest
    fun tearDown() = runTest { store.clear() }

    @Test
    fun aMissingKey_isNull_notAnError() = runTest {
        store.get("missing") shouldBe Result.Success(null)
    }

    @Test
    fun aStoredValue_isReadBack_includingUnicodeAndEmpty() = runTest {
        listOf("eyJhbGciOiJIUzI1NiJ9.payload.sig", "pässwörd 🔐 ключ", "").forEachIndexed { index, value ->
            store.put("key$index", value)

            withClue("value=[$value]") { store.get("key$index") shouldBe Result.Success(value) }
        }
    }

    @Test
    fun aLongValue_isReadBack() = runTest {
        val value = "x".repeat(LONG_VALUE_LENGTH)
        store.put("long", value)

        store.get("long") shouldBe Result.Success(value)
    }

    @Test
    fun put_overwritesTheOldValue() = runTest {
        store.put("token", "old")
        store.put("token", "new")

        store.get("token") shouldBe Result.Success("new")
    }

    @Test
    fun remove_deletesOneKey_andRemovingAMissingKeySucceeds() = runTest {
        store.put("a", "1")
        store.put("b", "2")

        store.remove("a") shouldBe Result.Success(Unit)
        store.remove("a") shouldBe Result.Success(Unit)

        store.get("a") shouldBe Result.Success(null)
        store.get("b") shouldBe Result.Success("2")
    }

    @Test
    fun clear_deletesEveryKey() = runTest {
        store.put("a", "1")
        store.put("b", "2")

        store.clear() shouldBe Result.Success(Unit)

        store.get("a") shouldBe Result.Success(null)
        store.get("b") shouldBe Result.Success(null)
    }

    @Test
    fun valuesSurviveANewInstance() = runTest {
        store.put("token", "kept")

        createStore().get("token") shouldBe Result.Success("kept")
    }

    private companion object {
        const val LONG_VALUE_LENGTH = 10_000
    }
}