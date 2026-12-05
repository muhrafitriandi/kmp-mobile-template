package com.yandey.kmplate.di

import com.yandey.kmplate.core.navigation.deeplink.DeepLinkInbox
import org.koin.core.annotation.Single
import org.koin.mp.KoinPlatform

/** One inbox per process: the platform entry points put links in, `App()` shows them. */
@Single
fun deepLinkInbox(): DeepLinkInbox = DeepLinkInbox()

/**
 * Hands a link that opened the app to the UI. Called by the platform entry points after `initKoin` (composition root):
 * Android `MainActivity` (launch intent and new intents), iOS `onOpenURL` (Swift: `DeepLinksKt.openDeepLink(url:)`).
 */
fun openDeepLink(url: String) = KoinPlatform.getKoin().get<DeepLinkInbox>().open(url)