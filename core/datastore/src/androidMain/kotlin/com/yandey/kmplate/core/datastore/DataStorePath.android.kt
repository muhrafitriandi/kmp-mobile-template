package com.yandey.kmplate.core.datastore

import android.content.Context

/** The file in the app's private files directory (not the cache: the system may delete that). */
fun dataStorePath(context: Context, fileName: String): String = context.applicationContext.filesDir.resolve(fileName).absolutePath