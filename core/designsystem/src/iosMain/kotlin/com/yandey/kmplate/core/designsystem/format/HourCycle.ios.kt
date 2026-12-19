package com.yandey.kmplate.core.designsystem.format

import androidx.compose.runtime.Composable
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSLocale
import platform.Foundation.currentLocale

/** iOS's "24-Hour Time" setting: the current locale carries it, and the `j` template asks for the user's hour. */
@Composable
actual fun deviceHourCycle(): HourCycle = if (NSDateFormatter.dateFormatFromTemplate("j", 0u, NSLocale.currentLocale)?.contains('a') == true) HourCycle.H12 else HourCycle.H24