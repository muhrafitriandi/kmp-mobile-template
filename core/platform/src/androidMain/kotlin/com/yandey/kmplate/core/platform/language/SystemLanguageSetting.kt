package com.yandey.kmplate.core.platform.language

import android.app.Activity
import android.app.Application
import android.app.LocaleManager
import android.os.Build
import android.os.LocaleList
import androidx.annotation.RequiresApi
import com.yandey.kmplate.core.common.locale.AppLanguages
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Android 13 and later: the system stores the language, applies it to the whole process and starts the activity again. */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
internal class SystemLanguageSetting(app: Application) : LanguageSetting {
    private val locales = app.getSystemService(LocaleManager::class.java)
    private val _selected = MutableStateFlow(stored())
    override val selected: StateFlow<String?> = _selected.asStateFlow()

    init {
        // The user can also change it on the system's page, and comes back to the app then.
        app.registerActivityLifecycleCallbacks(
            object : ActivityCallbacks() {
                override fun onActivityResumed(activity: Activity) {
                    _selected.value = stored()
                }
            },
        )
    }

    override fun select(code: String?) {
        locales.applicationLocales = if (code == null) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(AppLanguages.tagOf(code, locales.systemLocales.tags()))
        _selected.value = code
    }

    private fun stored(): String? = locales.applicationLocales.tags().firstOrNull()?.let(AppLanguages::codeOf)
}