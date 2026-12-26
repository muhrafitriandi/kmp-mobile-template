package com.yandey.kmplate.core.platform.language

import android.app.Activity
import android.app.Application
import android.app.LocaleManager
import android.content.ComponentCallbacks
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import androidx.annotation.RequiresApi
import com.yandey.kmplate.core.common.locale.AppLanguage
import kotlinx.coroutines.flow.StateFlow

/** Android 13 and later: the system stores the language, applies it to the process and tells its activities. */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
internal class SystemLanguageSetting(app: Application) : LanguageSetting {
    private val locales = app.getSystemService(LocaleManager::class.java)
    private val state = LanguageState(stored()) { locales.systemLocales.tags() }
    override val selected: StateFlow<AppLanguage?> = state.selected
    override val language: StateFlow<AppLanguage> = state.language

    init {
        // The user can also change it, or the phone's language, on the system's pages.
        app.registerActivityLifecycleCallbacks(
            object : ActivityCallbacks() {
                override fun onActivityResumed(activity: Activity) = state.update(stored())
            },
        )
        app.registerComponentCallbacks(
            object : ComponentCallbacks {
                override fun onConfigurationChanged(newConfig: Configuration) = state.update(stored())

                @Deprecated("Deprecated in ComponentCallbacks")
                override fun onLowMemory() = Unit
            },
        )
    }

    override fun select(language: AppLanguage?) {
        val phone = locales.systemLocales
        val chosen = if (language == null) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(language.tagOn(phone.tags()))
        locales.applicationLocales = chosen
        // The system tells the process a moment later, but what reacts to the new language may send a request at once.
        LocaleList.setDefault(if (language == null) phone else chosen)
        state.update(language)
    }

    private fun stored(): AppLanguage? = locales.applicationLocales.tags().firstOrNull()?.let(AppLanguage::of)
}