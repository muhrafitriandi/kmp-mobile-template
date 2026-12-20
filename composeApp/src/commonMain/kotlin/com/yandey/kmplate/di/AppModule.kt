package com.yandey.kmplate.di

import com.yandey.kmplate.core.presentation.message.UserMessageController
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single

/**
 * Bindings only the app can decide (`SignedOutTokenProvider` until an auth feature exists, `AppDirectories` per platform)
 * and the one `UserMessageController` that `App` shows. Each of the app's packages has its own module class, beside the
 * code it scans (`AppearanceModule`, `StartupModule`): one class at the app's root package would scan every module's
 * packages too, and bind their classes a second time.
 */
@Module
@ComponentScan
@Configuration
class AppModule {
    /** One queue for the whole app: a message outlives the screen that sent it. */
    @Single
    fun userMessageController(): UserMessageController = UserMessageController()
}