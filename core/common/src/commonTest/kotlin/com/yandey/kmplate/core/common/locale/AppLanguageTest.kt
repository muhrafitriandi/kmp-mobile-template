package com.yandey.kmplate.core.common.locale

import io.kotest.matchers.shouldBe
import kotlin.test.Test

class AppLanguageTest {
    @Test
    fun aShippedLanguage_keepsTheDeviceRegion() {
        AppLanguage.uiLocaleTag("id-ID") shouldBe "id-ID"
        AppLanguage.uiLocaleTag("en-GB") shouldBe "en-GB"
        AppLanguage.uiLocaleTag("id") shouldBe "id"
    }

    @Test
    fun androidsOldCode_becomesTheCurrentOne() {
        AppLanguage.uiLocaleTag("in-ID") shouldBe "id-ID"
        AppLanguage.uiLocaleTag("in_ID") shouldBe "id-ID"
    }

    @Test
    fun aLanguageTheAppDoesNotShip_isTheDefault_likeTheStrings() {
        AppLanguage.uiLocaleTag("fr-FR") shouldBe "en"
        AppLanguage.uiLocaleTag("zh-Hans-CN") shouldBe "en"
        AppLanguage.uiLocaleTag("") shouldBe "en"
    }

    @Test
    fun theLanguageCode_isMatchedWithoutCase() {
        AppLanguage.uiLocaleTag("ID-id") shouldBe "id-id"
    }

    @Test
    fun of_isTheLanguageAlone_orNullWhenItIsNotShipped() {
        AppLanguage.of("id-ID") shouldBe AppLanguage.INDONESIAN
        AppLanguage.of("in_ID") shouldBe AppLanguage.INDONESIAN
        AppLanguage.of("EN") shouldBe AppLanguage.ENGLISH
        AppLanguage.of("fr-FR") shouldBe null
        AppLanguage.of("") shouldBe null
    }

    @Test
    fun aPickedLanguage_takesThePhonesOwnVariant() {
        AppLanguage.ENGLISH.tagOn(listOf("id-ID", "en-GB", "en-US")) shouldBe "en-GB"
        AppLanguage.INDONESIAN.tagOn(listOf("in-ID")) shouldBe "id-ID"
        AppLanguage.INDONESIAN.tagOn(listOf("en-US")) shouldBe "id"
        AppLanguage.INDONESIAN.tagOn(emptyList()) shouldBe "id"
    }
}