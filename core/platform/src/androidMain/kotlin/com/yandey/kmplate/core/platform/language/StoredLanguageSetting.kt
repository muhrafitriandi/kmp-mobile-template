package com.yandey.kmplate.core.platform.language

import android.app.Activity
import android.app.Application
import android.content.ComponentCallbacks
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Bundle
import android.os.LocaleList
import androidx.activity.ComponentActivity
import com.yandey.kmplate.core.common.coroutines.AppDispatchers
import com.yandey.kmplate.core.common.coroutines.ApplicationScope
import com.yandey.kmplate.core.common.locale.AppLanguage
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Before Android 13: the app stores the language ([LanguageStore]) and sets it for the process (texts, dates and requests,
 * also while no screen is open) and for each activity. An open activity stays open: starting it again shows a black screen
 * for a moment.
 */
internal class StoredLanguageSetting(
    app: Application,
    private val store: LanguageStore,
    private val scope: ApplicationScope,
    dispatchers: AppDispatchers,
) : LanguageSetting {
    private val state = LanguageState(selected = null) { phoneLocales().tags() }
    override val selected: StateFlow<AppLanguage?> = state.selected
    override val language: StateFlow<AppLanguage> = state.language

    private val activities = mutableSetOf<Activity>()
    private val restoring = scope.launch(dispatchers.main) { store.current().code?.let(AppLanguage::of)?.let(::show) }

    init {
        app.registerActivityLifecycleCallbacks(
            object : ActivityCallbacks() {
                // Before the activity sets its content: super.onCreate calls this.
                override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
                    activities += activity
                    selected.value?.let {
                        // Android sets the process back to the phone's languages while it creates an activity, and tells nobody.
                        LocaleList.setDefault(localesFor(it))
                        activity.resources.setLocales(localesFor(it))
                    }
                    (activity as? ComponentActivity)?.addOnConfigurationChangedListener { activity.keepLanguage() }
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
                    selected.value?.let { LocaleList.setDefault(localesFor(it)) }
                    state.update(selected.value)
                }

                @Deprecated("Deprecated in ComponentCallbacks")
                override fun onLowMemory() = Unit
            },
        )
    }

    /** Returns once the stored language, if any, is set. */
    suspend fun awaitStored() = restoring.join()

    override fun select(language: AppLanguage?) {
        if (language == selected.value) return
        restoring.cancel() // the user was faster than the file
        show(language)
        // The newest choice, not this one: two quick changes may be written in any order.
        scope.launch { store.update { LanguagePreferences(selected.value?.code) } }
    }

    private fun show(language: AppLanguage?) {
        val locales = localesFor(language)
        LocaleList.setDefault(locales)
        state.update(language) // before the activities: keepLanguage compares them with the choice
        activities.toList().forEach { it.show(locales) }
    }

    /** Android gives an activity the phone's languages again with a change it handles itself. */
    private fun Activity.keepLanguage() {
        val wanted = localesFor(selected.value ?: return)
        if (resources.configuration.locales[0] != wanted[0]) show(wanted)
    }
}

/** What the system does for an activity that handles a new language itself: its resources first, then the activity and its views. */
private fun Activity.show(locales: LocaleList) {
    resources.setLocales(locales)
    onConfigurationChanged(resources.configuration)
    window.peekDecorView()?.dispatchConfigurationChanged(resources.configuration)
}

@Suppress("DEPRECATION") // before Android 13 there is no other way to change the language of resources in use
private fun Resources.setLocales(locales: LocaleList) = updateConfiguration(Configuration(configuration).apply { setLocales(locales) }, displayMetrics)

private fun localesFor(language: AppLanguage?): LocaleList = phoneLocales().let { phone ->
    if (language ==
        null
    ) {
        phone
    } else {
        LocaleList.forLanguageTags(language.tagOn(phone.tags()))
    }
}

/** The system's own resources: they never take this app's language. */
private fun phoneLocales(): LocaleList = Resources.getSystem().configuration.locales