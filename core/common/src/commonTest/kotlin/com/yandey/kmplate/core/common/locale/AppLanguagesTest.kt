package com.yandey.kmplate.core.common.locale

import io.kotest.matchers.shouldBe
import kotlin.test.Test

class AppLanguagesTest {
    @Test
    fun aShippedLanguage_keepsTheDeviceRegion() {
        AppLanguages.uiLocaleTag("id-ID") shouldBe "id-ID"
        AppLanguages.uiLocaleTag("en-GB") shouldBe "en-GB"
        AppLanguages.uiLocaleTag("id") shouldBe "id"
    }

    @Test
    fun androidsOldCode_becomesTheCurrentOne() {
        AppLanguages.uiLocaleTag("in-ID") shouldBe "id-ID"
        AppLanguages.uiLocaleTag("in_ID") shouldBe "id-ID"
    }

    @Test
    fun aLanguageTheAppDoesNotShip_isTheDefault_likeTheStrings() {
        AppLanguages.uiLocaleTag("fr-FR") shouldBe "en"
        AppLanguages.uiLocaleTag("zh-Hans-CN") shouldBe "en"
        AppLanguages.uiLocaleTag("") shouldBe "en"
    }

    @Test
    fun theLanguageCode_isMatchedWithoutCase() {
        AppLanguages.uiLocaleTag("ID-id") shouldBe "id-id"
    }

    @Test
    fun theDefault_isTheFirstSupportedLanguage() {
        AppLanguages.default shouldBe AppLanguages.supported.first()
    }
}