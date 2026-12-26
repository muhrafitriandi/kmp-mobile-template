package com.yandey.kmplate.core.platform.language

import com.yandey.kmplate.core.common.locale.AppLanguage
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class LanguageStateTest {
    private var phone = listOf("in-ID", "en-US")

    @Test
    fun withoutAChoice_theLanguageIsThePhones_alsoWhenThatChanges() {
        val state = LanguageState(selected = null) { phone }
        state.language.value shouldBe AppLanguage.INDONESIAN

        phone = listOf("en-GB")
        state.update(state.selected.value)

        state.selected.value shouldBe null
        state.language.value shouldBe AppLanguage.ENGLISH
    }

    @Test
    fun aPhoneInALanguageTheAppDoesNotShip_showsTheDefault_likeTheStrings() {
        // Not the phone's second language: Compose resources look at the first one only.
        LanguageState(selected = null) { listOf("fr-FR", "id-ID") }.language.value shouldBe AppLanguage.DEFAULT
        LanguageState(selected = null) { emptyList() }.language.value shouldBe AppLanguage.DEFAULT
    }

    @Test
    fun aChoice_winsOverThePhone_untilItIsTakenBack() {
        val state = LanguageState(selected = AppLanguage.ENGLISH) { phone }
        state.language.value shouldBe AppLanguage.ENGLISH

        state.update(null)

        state.language.value shouldBe AppLanguage.INDONESIAN
    }
}