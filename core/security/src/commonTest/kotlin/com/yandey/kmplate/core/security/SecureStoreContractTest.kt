package com.yandey.kmplate.core.security

import com.yandey.kmplate.core.common.result.Result
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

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
        assertEquals(Result.Success(null), store.get("missing"))
    }

    @Test
    fun aStoredValue_isReadBack_includingUnicodeAndEmpty() = runTest {
        listOf("eyJhbGciOiJIUzI1NiJ9.payload.sig", "pässwörd 🔐 ключ", "").forEachIndexed { index, value ->
            store.put("key$index", value)

            assertEquals(Result.Success(value), store.get("key$index"), "value=[$value]")
        }
    }

    @Test
    fun aLongValue_isReadBack() = runTest {
        val value = "x".repeat(LONG_VALUE_LENGTH)
        store.put("long", value)

        assertEquals(Result.Success(value), store.get("long"))
    }

    @Test
    fun put_overwritesTheOldValue() = runTest {
        store.put("token", "old")
        store.put("token", "new")

        assertEquals(Result.Success("new"), store.get("token"))
    }

    @Test
    fun remove_deletesOneKey_andRemovingAMissingKeySucceeds() = runTest {
        store.put("a", "1")
        store.put("b", "2")

        assertEquals(Result.Success(Unit), store.remove("a"))
        assertEquals(Result.Success(Unit), store.remove("a"))

        assertEquals(Result.Success(null), store.get("a"))
        assertEquals(Result.Success("2"), store.get("b"))
    }

    @Test
    fun clear_deletesEveryKey() = runTest {
        store.put("a", "1")
        store.put("b", "2")

        assertEquals(Result.Success(Unit), store.clear())

        assertEquals(Result.Success(null), store.get("a"))
        assertEquals(Result.Success(null), store.get("b"))
    }

    @Test
    fun valuesSurviveANewInstance() = runTest {
        store.put("token", "kept")

        assertEquals(Result.Success("kept"), createStore().get("token"))
    }

    private companion object {
        const val LONG_VALUE_LENGTH = 10_000
    }
}