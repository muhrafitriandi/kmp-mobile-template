package com.yandey.kmplate.core.notification

import android.media.MediaPlayer
import androidx.test.platform.app.InstrumentationRegistry
import io.kotest.matchers.ints.shouldBeInRange
import io.kotest.matchers.nulls.shouldNotBeNull
import kotlin.test.Test

class NotificationSoundsTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun everyBundledSound_canBePlayed_fromItsAddress() {
        BundledSound.entries.forEach { sound ->
            val player = MediaPlayer()
            player.setDataSource(context, NotificationSound.Custom(sound).uri(context).shouldNotBeNull())
            player.prepare()
            player.duration shouldBeInRange 1..<THIRTY_SECONDS
            player.release()
        }
    }

    private companion object {
        const val THIRTY_SECONDS = 30_000
    }
}