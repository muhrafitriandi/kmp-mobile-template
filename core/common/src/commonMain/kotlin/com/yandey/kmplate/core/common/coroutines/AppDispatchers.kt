package com.yandey.kmplate.core.common.coroutines

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import org.koin.core.annotation.Single

/** Injected instead of `Dispatchers.*`, so tests can swap every dispatcher for a test one (kotlin-coroutines). */
public interface AppDispatchers {
    /** The main (UI) thread. */
    public val main: CoroutineDispatcher

    /** Blocking I/O: disk, database, network. */
    public val io: CoroutineDispatcher

    /** CPU-bound work. */
    public val default: CoroutineDispatcher
}

/** The real dispatchers. Tests use `TestAppDispatchers` from `core:testing`. */
@Single
internal class AppDispatchersImpl : AppDispatchers {
    override val main: CoroutineDispatcher = Dispatchers.Main
    override val io: CoroutineDispatcher = Dispatchers.IO
    override val default: CoroutineDispatcher = Dispatchers.Default
}