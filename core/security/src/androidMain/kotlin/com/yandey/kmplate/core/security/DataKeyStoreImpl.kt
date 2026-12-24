package com.yandey.kmplate.core.security

import android.content.Context
import com.yandey.kmplate.core.common.coroutines.AppDispatchers
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Single

/** A preferences file and a Keystore key of its own, next to the app's. */
@Single(binds = [DataKeyStore::class])
internal class DataKeyStoreImpl(
    @Provided context: Context,
    dispatchers: AppDispatchers,
) : DataKeyStore,
    SecureStore by SecureStoreImpl(context, dispatchers, name = KeystoreConfig.DATA_KEYS)