package com.yandey.kmplate.update

import org.koin.core.annotation.Single

/** Your app's page: put its Apple ID from App Store Connect behind this address, `https://apps.apple.com/app/id<number>`. */
private const val APP_STORE_URL = "https://apps.apple.com"

/** The app's page in the App Store. */
@Single
fun storePage(): StorePage = StorePage(APP_STORE_URL)