package com.yandey.kmplate.core.webview.di

import com.yandey.kmplate.core.common.environment.EnvironmentConfig
import com.yandey.kmplate.core.webview.CoreWebviewEnvironment
import com.yandey.kmplate.core.webview.WebSites
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Single

/** Web pages inside the app (ADR 0035): [WebSites] for ViewModels. `WebPage` is a composable and needs no binding. */
@Module
@ComponentScan("com.yandey.kmplate.core.webview")
@Configuration
class CoreWebviewModule {
    /** The environment's allowed sites. Created with the graph, so a wrong value shows at start-up and not when the first page opens. */
    @Single(createdAtStart = true)
    fun webSites(@Provided environment: EnvironmentConfig): WebSites = WebSites.parse(CoreWebviewEnvironment(environment).allowedSites)
}