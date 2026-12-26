package com.yandey.kmplate.core.platform.file

import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.getOrNull
import com.yandey.kmplate.core.testing.coroutines.TestAppDispatchers
import com.yandey.kmplate.core.testing.storage.testAppDirectories
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.writeString
import platform.UniformTypeIdentifiers.UTTypeImage
import platform.UniformTypeIdentifiers.UTTypeItem
import platform.UniformTypeIdentifiers.UTTypePDF
import kotlin.test.Test
import kotlin.time.Clock

class PickedFilesSimulatorTest {
    private val directories = testAppDirectories()

    private fun TestScope.files(): PickedFiles = PickedFilesImpl(PickedCopies(directories, Clock.System), TestAppDispatchers(StandardTestDispatcher(testScheduler)))

    @Test
    fun iOSsTemporaryCopy_isKept_withItsType_andThenDeleted() = runTest {
        val picked = Path(directories.files, "ada.jpg")
        SystemFileSystem.sink(picked).buffered().use { it.writeString("hello") }

        val file = files().keep(PickedFile(picked.toString()), maxSizeBytes = 100).getOrNull().shouldNotBeNull()

        file.mimeType shouldBe "image/jpeg"
        file.sizeBytes shouldBe 5
        SystemFileSystem.exists(picked) shouldBe false
    }

    @Test
    fun aPhotoThatCouldNotBeLoaded_isUnreadable() = runTest {
        files().keep(PickedFile("${directories.files}/missing-photo"), maxSizeBytes = 100) shouldBe Result.Failure(PickedFileError.Unreadable)
    }

    @Test
    fun aMimeType_becomesWhatThePickerFiltersBy() {
        typeOf("image/*") shouldBe UTTypeImage
        typeOf("application/pdf") shouldBe UTTypePDF
        typeOf("no-type") shouldBe UTTypeItem
    }
}