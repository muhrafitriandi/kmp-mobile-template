package com.yandey.kmplate.di

import com.yandey.kmplate.core.presentation.launch.LaunchScreenHolds
import com.yandey.kmplate.core.presentation.message.UserMessageController
import com.yandey.kmplate.core.presentation.sheet.SheetController
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single

/**
 * Bindings only the app can decide (`SignedOutTokenProvider` until an auth feature exists, `AppDirectories` per platform),
 * the app-wide `AppearanceViewModel` (the theme, through `AppearanceSource`), and the one `UserMessageController`,
 * `SheetController` and `LaunchScreenHolds` that `App` uses.
 */
@Module
@ComponentScan("com.yandey.kmplate.di", "com.yandey.kmplate.appearance", "com.yandey.kmplate.error", "com.yandey.kmplate.integrity", "com.yandey.kmplate.startup")
@Configuration
class AppModule {
    /** One queue for the whole app: a message outlives the screen that sent it. */
    @Single
    fun userMessageController(): UserMessageController = UserMessageController()

    /** One queue for the whole app, like the messages: two features never open a sheet over each other's. */
    @Single
    fun sheetController(): SheetController = SheetController()

    /** One for the whole app: the screens add to it, the shell waits for it. */
    @Single
    fun launchScreenHolds(): LaunchScreenHolds = LaunchScreenHolds()
}