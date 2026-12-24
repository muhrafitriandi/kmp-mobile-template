package com.yandey.kmplate.core.presentation.error

import com.yandey.kmplate.core.common.result.ErrorNotice
import com.yandey.kmplate.core.designsystem.component.ButtonStyle
import com.yandey.kmplate.core.presentation.generated.resources.Res
import com.yandey.kmplate.core.presentation.generated.resources.common_close
import com.yandey.kmplate.core.presentation.generated.resources.common_retry
import com.yandey.kmplate.core.presentation.sheet.SheetButton
import com.yandey.kmplate.core.presentation.sheet.SheetIcon
import com.yandey.kmplate.core.presentation.sheet.SheetImage
import com.yandey.kmplate.core.presentation.sheet.SheetMessage
import com.yandey.kmplate.core.presentation.text.UiText
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class ErrorNoticeSheetTest {
    private val fallback = UiText.Dynamic("Something went wrong")

    @Test
    fun theBackendsTexts_areShownAsTheyAre() {
        val notice = ErrorNotice(
            title = "Paused",
            description = "Back at 9.",
            imageUrl = "https://cdn.example.com/p.png",
            primary = ErrorNotice.Button("Status page", ErrorNotice.Action.OpenUrl("https://status.example.com")),
        )

        notice.toSheetMessage(fallback) shouldBe SheetMessage(
            title = UiText.Dynamic("Paused"),
            description = UiText.Dynamic("Back at 9."),
            image = SheetImage.Url("https://cdn.example.com/p.png", fallback = SheetIcon.Error),
            primary = SheetButton(UiText.Dynamic("Status page")),
        )
    }

    @Test
    fun whatTheBackendLeavesOut_isTheAppsText_andThereIsAlwaysAButton() {
        ErrorNotice(description = "Back at 9.").toSheetMessage(fallback) shouldBe SheetMessage(
            title = fallback,
            description = UiText.Dynamic("Back at 9."),
            image = SheetImage.Icon(SheetIcon.Error),
            primary = SheetButton(UiText.Resource(Res.string.common_close)),
        )
        ErrorNotice(title = "Paused", secondary = ErrorNotice.Button(null, ErrorNotice.Action.Retry)).toSheetMessage(fallback).secondary shouldBe
            SheetButton(UiText.Resource(Res.string.common_retry), style = ButtonStyle.Text)
    }
}