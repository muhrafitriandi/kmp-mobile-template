package com.yandey.kmplate.core.presentation.message

import com.yandey.kmplate.core.presentation.text.UiText
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class UserMessageTest {
    @Test
    fun aMessageWithAnAction_staysLonger_byDefault() {
        UserMessage(UiText.Dynamic("Saved")).duration shouldBe MessageDuration.Short
        UserMessage(UiText.Dynamic("Offline"), actionLabel = UiText.Dynamic("Retry")).duration shouldBe MessageDuration.Long
    }
}