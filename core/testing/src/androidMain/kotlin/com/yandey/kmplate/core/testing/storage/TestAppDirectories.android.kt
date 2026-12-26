package com.yandey.kmplate.core.testing.storage

import androidx.test.platform.app.InstrumentationRegistry
import com.yandey.kmplate.core.common.storage.AppDirectories
import java.io.File
import kotlin.random.Random

actual fun testAppDirectories(): AppDirectories {
    val cache = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir
    val directory = File(cache, "test_files_${Random.nextLong().toULong()}").apply { mkdirs() }
    return AppDirectories(files = directory.absolutePath, cache = File(directory, "cache").absolutePath)
}