package com.yandey.kmplate.update

import android.content.Context
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Single

/** The page of the installed app, by its package name. */
@Single
fun storePage(@Provided context: Context): StorePage = StorePage("https://play.google.com/store/apps/details?id=${context.packageName}")