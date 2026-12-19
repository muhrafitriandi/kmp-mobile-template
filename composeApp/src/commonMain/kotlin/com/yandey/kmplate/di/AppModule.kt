package com.yandey.kmplate.di

import com.yandey.kmplate.core.presentation.message.UserMessageController
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single

/**
 * Bindings only the app can decide (`SignedOutTokenProvider` until an auth feature exists, `AppDirectories` per platform),
 * the app-wide `AppearanceViewModel` (the theme, through `AppearanceSource`), and the one `UserMessageController` that `App` shows.
 */
@Module
@ComponentScan("com.yandey.kmplate.di", "com.yandey.kmplate.appearance", "com.yandey.kmplate.startup")
@Configuration
class AppModule {
    /** One queue for the whole app: a message outlives the screen that sent it. */
    @Single
    fun userMessageController(): UserMessageController = UserMessageController()
}