package com.yandey.kmplate.feature.reports.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.yandey.kmplate.core.designsystem.component.PillButton
import com.yandey.kmplate.core.designsystem.component.StepIndicator
import com.yandey.kmplate.core.designsystem.component.StepItem
import com.yandey.kmplate.core.designsystem.component.TopBar
import com.yandey.kmplate.core.designsystem.component.TopBarDefaults
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.layout.ScreenScaffold
import com.yandey.kmplate.core.designsystem.theme.Spacing
import com.yandey.kmplate.feature.reports.presentation.generated.resources.Res
import com.yandey.kmplate.feature.reports.presentation.generated.resources.reports_step_details
import com.yandey.kmplate.feature.reports.presentation.generated.resources.reports_step_review
import com.yandey.kmplate.feature.reports.presentation.generated.resources.reports_step_topic
import com.yandey.kmplate.feature.reports.presentation.generated.resources.reports_title
import org.jetbrains.compose.resources.stringResource

internal enum class ReportStep { TOPIC, DETAILS, REVIEW }

/** The frame every step has: where the user is in the flow, the step's [content], and the button that goes on. */
@Composable
internal fun ReportStepScreen(
    step: ReportStep,
    nextText: String,
    nextEnabled: Boolean,
    onNext: () -> Unit,
    onBack: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    ScreenScaffold(
        topBar = {
            TopBar(
                title = stringResource(Res.string.reports_title),
                navigationIcon = AppIcons.ArrowBack,
                onNavigationClick = onBack,
                navigationContentDescription = stringResource(TopBarDefaults.backContentDescription),
            )
        },
    ) { contentPadding ->
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(contentPadding).padding(Spacing.L),
            verticalArrangement = Arrangement.spacedBy(Spacing.L),
        ) {
            StepIndicator(
                steps = listOf(Res.string.reports_step_topic, Res.string.reports_step_details, Res.string.reports_step_review).map { StepItem(stringResource(it)) },
                currentStep = step.ordinal,
                modifier = Modifier.fillMaxWidth(),
            )
            content()
            PillButton(text = nextText, onClick = onNext, enabled = nextEnabled, modifier = Modifier.fillMaxWidth())
        }
    }
}