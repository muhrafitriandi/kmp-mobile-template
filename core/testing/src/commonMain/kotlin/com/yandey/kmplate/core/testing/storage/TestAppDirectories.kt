package com.yandey.kmplate.core.testing.storage

import com.yandey.kmplate.core.common.storage.AppDirectories

/**
 * A new, empty directory in the device's or the simulator's temporary storage, as the app's [AppDirectories]: an app UI
 * test binds it in place of the real one (which needs the Android `Context`), so the app's own stores run on real files
 * without sharing them with another test.
 */
expect fun testAppDirectories(): AppDirectories