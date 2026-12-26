package com.yandey.kmplate.core.platform.language

import android.app.Activity
import android.app.Application
import android.content.ComponentCallbacks
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.Bundle
import android.os.LocaleList
import android.os.StrictMode
import com.yandey.kmplate.core.common.locale.AppLanguages
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Before Android 13: the app stores the language, sets it for the process (texts, dates and requests, also while no screen is
 * open) and gives it to its open activities, which stay open: starting them again shows a black screen for a moment. A new
 * activity takes it in [applyLanguageSetting].
 */
internal class StoredLanguageSetting(app: Application) : LanguageSetting {
    private val store = LanguageStore(app)
    private val activities = mutableSetOf<Activity>()
    private var phoneLanguages = phoneLocales()
    private val _selected = MutableStateFlow(store.code)
    override val selected: StateFlow<String?> = _selected.asStateFlow()

    init {
        if (_selected.value != null) setProcessLanguage(_selected.value)
        app.registerActivityLifecycleCallbacks(
            object : ActivityCallbacks() {
                override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
                    activities += activity
                }

                override fun onActivityDestroyed(activity: Activity) {
                    activities -= activity
                }
            },
        )
        app.registerComponentCallbacks(
            object : ComponentCallbacks {
                // Android sets the process back to the phone's languages with every change: a rotation, dark mode, the phone's language.
                override fun onConfigurationChanged(newConfig: Configuration) {
                    if (_selected.value != null) setProcessLanguage(_selected.value)
                    if (phoneLocales() == phoneLanguages) return
                    // The phone's own language, changed in its settings: an open activity may still hold an earlier choice.
                    phoneLanguages = phoneLocales()
                    activities.toList().forEach(Activity::recreate)
                }

                @Deprecated("Deprecated in ComponentCallbacks")
                override fun onLowMemory() = Unit
            },
        )
    }

    override fun select(code: String?) {
        if (code == _selected.value) return
        store.code = code
        setProcessLanguage(code)
        activities.toList().forEach { it.show(LocaleList.getDefault()) }
        _selected.value = code
    }
}

/**
 * Shows this activity in the language the user picked. Call it in `attachBaseContext`, right after `super`: later the
 * activity has already read its resources. From Android 13 the system does it, and this does nothing.
 */
fun Activity.applyLanguageSetting() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return
    val locales = localesFor(LanguageStore(this).code ?: return)
    LocaleList.setDefault(locales)
    applyOverrideConfiguration(
        Configuration().apply {
            setLocales(locales)
            // A new Configuration starts at 1; 0 leaves the user's text size as it is.
            fontScale = 0f
        },
    )
}

/** What the system does for an activity that handles a new language itself: its resources first, then the activity and its views. */
@Suppress("DEPRECATION") // before Android 13 there is no other way to change an open activity's language
private fun Activity.show(locales: LocaleList) {
    val changed = Configuration(resources.configuration).apply { setLocales(locales) }
    resources.updateConfiguration(changed, resources.displayMetrics)
    onConfigurationChanged(changed)
    window.decorView.dispatchConfigurationChanged(changed)
}

/** The stored language, in a file of its own: it is read before the first screen, and nothing else may slow that down. */
private class LanguageStore(context: Context) {
    // An activity asks for it before its own resources exist, so this can't move off the main thread. The first use after an
    // install also creates the folder, which is a write.
    private val preferences = allowingDiskAccess { context.getSharedPreferences(FILE, Context.MODE_PRIVATE) }

    var code: String?
        get() = allowingDiskAccess { preferences.getString(KEY, null) }?.takeIf { it in AppLanguages.supported }
        set(value) = preferences.edit().putString(KEY, value).apply()

    private inline fun <T> allowingDiskAccess(read: () -> T): T {
        val policy = StrictMode.allowThreadDiskWrites() // and reads
        return try {
            read()
        } finally {
            StrictMode.setThreadPolicy(policy)
        }
    }

    private companion object {
        const val FILE = "app_language"
        const val KEY = "code"
    }
}

private fun setProcessLanguage(code: String?) = LocaleList.setDefault(if (code == null) phoneLocales() else localesFor(code))

private fun localesFor(code: String): LocaleList = LocaleList.forLanguageTags(AppLanguages.tagOf(code, phoneLocales().tags()))

/** The system's own resources: they never take this app's language. */
private fun phoneLocales(): LocaleList = Resources.getSystem().configuration.locales