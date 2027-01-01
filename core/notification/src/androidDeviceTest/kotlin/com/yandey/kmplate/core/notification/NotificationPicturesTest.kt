package com.yandey.kmplate.core.notification

import android.media.ExifInterface
import androidx.test.platform.app.InstrumentationRegistry
import com.yandey.kmplate.core.testing.coroutines.TestAppDispatchers
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test

class NotificationPicturesTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val pictures = NotificationPictures(context, TestAppDispatchers(Dispatchers.Default))
    private val files = TestPictures(context.cacheDir)

    @AfterTest
    fun tearDown() = runTest {
        pictures.forgetAll()
        files.delete()
    }

    private suspend fun sizeOf(
        width: Int,
        height: Int,
        orientation: Int = ExifInterface.ORIENTATION_NORMAL,
    ): Pair<Int, Int> = pictures.read(files.picture(width, height, orientation)).shouldNotBeNull().run { this.width to this.height }

    @Test
    fun aLargePicture_isMadeSmaller_andASmallOneStays() = runTest {
        sizeOf(4000, 3000) shouldBe (1024 to 768)
        sizeOf(1500, 1000) shouldBe (1024 to 683)
        sizeOf(300, 200) shouldBe (300 to 200)
    }

    @Test
    fun aPhotoTakenUpright_isTurnedTheWayItWasTaken() = runTest {
        sizeOf(400, 200, ExifInterface.ORIENTATION_ROTATE_90) shouldBe (200 to 400)
        sizeOf(400, 200, ExifInterface.ORIENTATION_ROTATE_180) shouldBe (400 to 200)
    }

    @Test
    fun aStripTooThinToDraw_isNoPicture() = runTest {
        pictures.read(files.picture(width = 1, height = 5000)).shouldBeNull()
    }

    @Test
    fun anId_mayHoldAnyCharacter_andHasItsOwnPicture() = runTest {
        pictures.keep("../article/7?", files.picture(300, 200))
        pictures.keep("x".repeat(1000), files.picture(40, 20))

        pictures.kept("../article/7?").shouldNotBeNull().width shouldBe 300
        pictures.kept("x".repeat(1000)).shouldNotBeNull().width shouldBe 40
        pictures.kept("article").shouldBeNull()
    }
}