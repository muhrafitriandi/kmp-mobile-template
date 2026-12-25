package com.yandey.kmplate.di

import android.content.Context
import com.yandey.kmplate.core.common.storage.AppDirectories
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Single

/** The app's private directories: files that last, and a cache that the system may clear. */
@Single
fun appDirectories(@Provided context: Context): AppDirectories = context.applicationContext.run {
    AppDirectories(files = filesDir.absolutePath, cache = cacheDir.absolutePath)
}