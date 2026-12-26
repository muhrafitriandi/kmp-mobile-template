package com.yandey.kmplate.core.platform.language

import com.yandey.kmplate.core.common.locale.AppLanguage
import kotlinx.coroutines.flow.StateFlow
import org.koin.core.annotation.Single
import platform.Foundation.NSBundle
import platform.Foundation.NSGlobalDomain
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSUserDefaults

/**
 * The app's own `AppleLanguages`, the value the Settings app writes for this app too. `NSLocale.preferredLanguages`, which
 * texts, dates and requests read, follows it at once; UIKit's own screens follow after a restart. iOS closes the app when
 * its language changes in Settings, so reading the value once is enough.
 */
@Single
internal class LanguageSettingImpl : LanguageSetting {
    private val defaults = NSUserDefaults.standardUserDefaults
    private val state = LanguageState(languagesIn(appDomain).firstOrNull()?.let(AppLanguage::of)) { languagesIn(NSGlobalDomain) }
    override val selected: StateFlow<AppLanguage?> = state.selected
    override val language: StateFlow<AppLanguage> = state.language

    override fun select(language: AppLanguage?) {
        if (language == null) {
            defaults.removeObjectForKey(LANGUAGES)
        } else {
            defaults.setObject(listOf(language.tagOn(languagesIn(NSGlobalDomain))), LANGUAGES)
        }
        state.update(language)
    }

    /** Only what [domain] itself holds: `standardUserDefaults` alone would answer with the phone's languages too. */
    private fun languagesIn(domain: String?): List<String> = (domain?.let(defaults::persistentDomainForName)?.get(LANGUAGES) as? List<*>)?.filterIsInstance<String>().orEmpty()

    private companion object {
        const val LANGUAGES = "AppleLanguages"

        /** A test runs without a bundle identifier, and its values are then kept under the process's name. */
        val appDomain: String = NSBundle.mainBundle.bundleIdentifier ?: NSProcessInfo.processInfo.processName
    }
}