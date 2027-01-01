package com.yandey.kmplate.architecture

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import javax.sound.sampled.AudioFileFormat
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioInputStream
import javax.sound.sampled.AudioSystem
import kotlin.test.Test

/** Both apps can play every `BundledSound` (ADR 0047). A wrong file would play the phone's own sound, and nobody would be told. */
class NotificationSoundsTest {
    private val repoRoot = File("..").canonicalFile // the test runs in architecture-test/
    private val files = File(repoRoot, FOLDER).listFiles().orEmpty().toList()
    private val names = checkNotNull(AppSources.productionClasses.find { it.name == "BundledSound" }).enumConstants.map { "${it.name.lowercase()}.wav" }

    @Test
    fun everySound_hasItsFile_andEveryFileItsSound() {
        names.shouldNotBeEmpty()
        files.map { it.name }.sorted() shouldBe names.sorted()
    }

    @Test
    fun everyFile_isOneBothSystemsPlay() {
        files.mapNotNull { file -> problemWithSound(file.readBytes())?.let { "${file.name} $it" } }.shouldBeEmpty()
    }

    @Test
    fun theIosApp_takesTheSameFolder() {
        File(repoRoot, "iosApp/iosApp.xcodeproj/project.pbxproj").readText() shouldContain "path = ../$FOLDER;"
    }

    @Test
    fun aFileThatASystemCantPlay_isFound() {
        problemWithSound(wav(seconds = 1)).shouldBeNull()
        problemWithSound(wav(seconds = 30)) shouldBe "lasts 30 seconds or more"
        problemWithSound(wav(seconds = 1, AudioFormat.Encoding.ULAW)) shouldBe "is not PCM"
        problemWithSound(wav(seconds = 0)) shouldBe "has no sound in it"
        problemWithSound("ID3 an MP3 with another name".toByteArray()) shouldBe "is not a WAV file"
        problemWithSound(ByteArray(0)) shouldBe "is not a WAV file"
    }

    /** As Java writes it: 8,000 samples a second, of one byte each. */
    private fun wav(seconds: Int, encoding: AudioFormat.Encoding = AudioFormat.Encoding.PCM_UNSIGNED): ByteArray {
        val format = AudioFormat(encoding, SAMPLE_RATE.toFloat(), 8, 1, 1, SAMPLE_RATE.toFloat(), false)
        val frames = seconds * SAMPLE_RATE
        val out = ByteArrayOutputStream()
        AudioSystem.write(AudioInputStream(ByteArrayInputStream(ByteArray(frames)), format, frames.toLong()), AudioFileFormat.Type.WAVE, out)
        return out.toByteArray()
    }

    private companion object {
        const val FOLDER = "core/notification/src/androidMain/res/raw"
        const val SAMPLE_RATE = 8_000
    }
}