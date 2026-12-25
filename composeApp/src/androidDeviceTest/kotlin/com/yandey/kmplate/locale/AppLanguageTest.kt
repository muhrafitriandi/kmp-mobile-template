package com.yandey.kmplate.locale

import android.app.LocaleManager
import android.os.Build
import android.os.LocaleList
import androidx.annotation.RequiresApi
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import com.yandey.kmplate.composeapp.generated.resources.Res
import com.yandey.kmplate.composeapp.generated.resources.integrity_developer_title
import com.yandey.kmplate.core.designsystem.format.LocaleFormat
import com.yandey.kmplate.core.network.header.AcceptLanguageHeaderProvider
import io.kotest.assertions.nondeterministic.eventually
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.getString
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.seconds

/** The language the user picks for this app on Android's own page, while the phone stays in another one (ADR 0039). */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@SdkSuppress(minSdkVersion = Build.VERSION_CODES.TIRAMISU)
class AppLanguageTest {
    private val languages = InstrumentationRegistry.getInstrumentation().targetContext.getSystemService(LocaleManager::class.java)

    @AfterTest
    fun followThePhoneAgain() {
        languages.applicationLocales = LocaleList.getEmptyLocaleList()
    }

    private suspend fun shown() = listOf(
        getString(Res.string.integrity_developer_title),
        LocaleFormat.date(LocalDate(2026, 12, 3)),
        AcceptLanguageHeaderProvider().provide().second,
    )

    @Test
    fun textsDatesAndTheLanguageSentToTheServer_changeTogether() = runBlocking<Unit> {
        languages.applicationLocales = LocaleList.forLanguageTags("id-ID")
        eventually(10.seconds) { shown() shouldBe listOf("Opsi developer aktif", "3 Des 2026", "id-ID") }

        languages.applicationLocales = LocaleList.forLanguageTags("en-US")
        eventually(10.seconds) { shown() shouldBe listOf("Developer options are on", "Dec 3, 2026", "en-US") }
    }
}