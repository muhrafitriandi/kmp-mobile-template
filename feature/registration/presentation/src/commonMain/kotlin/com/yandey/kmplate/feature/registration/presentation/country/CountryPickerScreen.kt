package com.yandey.kmplate.feature.registration.presentation.country

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.yandey.kmplate.core.designsystem.component.LabeledRadioButton
import com.yandey.kmplate.core.designsystem.component.TopBar
import com.yandey.kmplate.core.designsystem.component.TopBarDefaults
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.layout.ScreenScaffold
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.Spacing
import com.yandey.kmplate.feature.registration.domain.validation.RegistrationRules
import com.yandey.kmplate.feature.registration.presentation.generated.resources.Res
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_country_none
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_country_title
import org.jetbrains.compose.resources.stringResource

/** "No country" first, then every country; [onPick] gets the tapped one (null for none). */
@Composable
internal fun CountryPickerScreen(
    selected: String?,
    onPick: (String?) -> Unit,
    onBack: () -> Unit,
) {
    ScreenScaffold(
        topBar = {
            TopBar(
                title = stringResource(Res.string.registration_country_title),
                navigationIcon = AppIcons.ArrowBack,
                onNavigationClick = onBack,
                navigationContentDescription = stringResource(TopBarDefaults.backContentDescription),
            )
        },
    ) { contentPadding ->
        LazyColumn(Modifier.fillMaxSize().selectableGroup(), contentPadding = contentPadding) {
            items(listOf(null) + RegistrationRules.countryCodes, key = { it.orEmpty() }) { code ->
                LabeledRadioButton(
                    label = countryLabel(code),
                    onClick = { onPick(code) },
                    selected = code == selected,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.L),
                )
            }
        }
    }
}

/** The name of [code], or "No country" for null. */
@Composable
internal fun countryLabel(code: String?): String = stringResource(code?.let { countryNames[it] } ?: Res.string.registration_country_none)

@PreviewLightDark
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun CountryPickerPreview() {
    CountryPickerScreen(selected = "JP", onPick = {}, onBack = {})
}