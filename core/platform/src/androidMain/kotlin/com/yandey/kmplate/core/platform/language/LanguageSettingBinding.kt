package com.yandey.kmplate.core.platform.language

import android.app.Application
import android.content.Context
import android.os.Build
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Single

/** Android keeps a language per app since version 13; before, the app does it itself. */
@Single
internal fun languageSetting(@Provided context: Context): LanguageSetting {
    val app = context.applicationContext as Application
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) SystemLanguageSetting(app) else StoredLanguageSetting(app)
}