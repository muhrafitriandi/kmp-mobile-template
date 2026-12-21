package com.yandey.kmplate.feature.registration.presentation.country

import androidx.compose.runtime.Composable
import com.yandey.kmplate.core.navigation.Navigator
import com.yandey.kmplate.core.navigation.route.RegistrationRoute

/** A list to pick from holds no state of its own: no ViewModel, the choice goes straight back to the form. */
@Composable
internal fun CountryPickerEntry(route: RegistrationRoute.PickCountry, navigator: Navigator) {
    CountryPickerScreen(
        selected = route.selected,
        onPick = { code -> navigator.goBack(CountryPicked, code.orEmpty()) },
        onBack = { navigator.goBack() },
    )
}