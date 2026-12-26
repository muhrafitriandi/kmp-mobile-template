package com.yandey.kmplate.di

import android.content.Context
import com.yandey.kmplate.core.common.storage.AppDirectories
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Single

/** The app's private files directory: not the cache directory, which the system may clear. */
@Single
fun appDirectories(@Provided context: Context): AppDirectories = AppDirectories(files = context.applicationContext.filesDir.absolutePath)