package com.yandey.kmplate.core.designsystem.resources

import com.yandey.kmplate.core.designsystem.generated.resources.Res
import com.yandey.kmplate.core.designsystem.generated.resources.cd_dismiss
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import org.jetbrains.compose.resources.getString
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.Test

/**
 * Android reports Indonesian by its old code `in`, and Compose resources look for `values-in/`, which no module writes:
 * the CMP convention plugin builds it from `values-id/`. Without that copy an Indonesian phone would read English.
 */
class LegacyLocaleResourcesTest {
    private val original = Locale.getDefault()

    @AfterTest
    fun restoreTheLocale() {
        Locale.setDefault(original)
    }

    @Test
    fun indonesian_readsTheIndonesianStrings_underAndroidsOldCode() = runTest {
        Locale.setDefault(Locale.forLanguageTag("id"))

        Locale.getDefault().language shouldBe "in"
        getString(Res.string.cd_dismiss) shouldBe "Tutup"
    }

    @Test
    fun english_stillReadsTheDefaultStrings() = runTest {
        Locale.setDefault(Locale.forLanguageTag("en"))

        getString(Res.string.cd_dismiss) shouldBe "Dismiss"
    }
}