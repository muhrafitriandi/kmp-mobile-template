package com.yandey.kmplate.core.designsystem.format

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

/** Android's "Use 24-hour format" setting (or the locale's default when the user never chose). */
@Composable
actual fun deviceHourCycle(): HourCycle = if (DateFormat.is24HourFormat(LocalContext.current)) HourCycle.H24 else HourCycle.H12