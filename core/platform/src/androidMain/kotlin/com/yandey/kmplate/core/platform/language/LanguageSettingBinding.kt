package com.yandey.kmplate.core.platform.language

import android.app.Application
import android.content.Context
import android.os.Build
import com.yandey.kmplate.core.common.coroutines.AppDispatchers
import com.yandey.kmplate.core.common.coroutines.ApplicationScope
import com.yandey.kmplate.core.common.startup.Preload
import com.yandey.kmplate.core.datastore.KeyValueStoreFactory
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Single

/** Android keeps a language per app since version 13; before, the app does it itself. */
@Single
internal fun languageSetting(
    @Provided context: Context,
    stores: KeyValueStoreFactory,
    scope: ApplicationScope,
    dispatchers: AppDispatchers,
): LanguageSetting {
    val app = context.applicationContext as Application
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) SystemLanguageSetting(app) else StoredLanguageSetting(app, LanguageStore(stores), scope, dispatchers)
}

/** Holds the first screen, and a background task, until the stored language is set. Where the system stores it, it already is. */
@Single
internal class LanguagePreload(private val setting: LanguageSetting) : Preload {
    override val name = LanguageStore.FILE

    override suspend fun await() {
        (setting as? StoredLanguageSetting)?.awaitStored()
    }
}