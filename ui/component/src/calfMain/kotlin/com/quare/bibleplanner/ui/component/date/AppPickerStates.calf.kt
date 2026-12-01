package com.quare.bibleplanner.ui.component.date

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.mohamedrejeb.calf.ui.datepicker.AdaptiveDatePicker
import com.mohamedrejeb.calf.ui.datepicker.AdaptiveDatePickerState
import com.mohamedrejeb.calf.ui.datepicker.AdaptiveDateRangePicker
import com.mohamedrejeb.calf.ui.datepicker.AdaptiveDateRangePickerState
import com.mohamedrejeb.calf.ui.datepicker.rememberAdaptiveDatePickerState
import com.mohamedrejeb.calf.ui.datepicker.rememberAdaptiveDateRangePickerState
import com.mohamedrejeb.calf.ui.timepicker.AdaptiveTimePicker
import com.mohamedrejeb.calf.ui.timepicker.AdaptiveTimePickerState
import com.mohamedrejeb.calf.ui.timepicker.rememberAdaptiveTimePickerState

@Stable
actual class AppDatePickerState internal constructor(
    internal val adaptive: AdaptiveDatePickerState,
) {
    actual val selectedDateMillis: Long?
        get() = adaptive.selectedDateMillis
}

@Stable
actual class AppDateRangePickerState internal constructor(
    internal val adaptive: AdaptiveDateRangePickerState,
) {
    actual val selectedStartDateMillis: Long?
        get() = adaptive.selectedStartDateMillis
    actual val selectedEndDateMillis: Long?
        get() = adaptive.selectedEndDateMillis
}

@Stable
actual class AppTimePickerState internal constructor(
    internal val adaptive: AdaptiveTimePickerState,
) {
    actual val hour: Int
        get() = adaptive.hour
    actual val minute: Int
        get() = adaptive.minute
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal actual fun rememberPlatformDatePickerState(
    initialSelectedDateMillis: Long?,
    selectableDates: SelectableDates,
): AppDatePickerState {
    val adaptive = rememberAdaptiveDatePickerState(
        initialSelectedDateMillis = initialSelectedDateMillis,
        selectableDates = selectableDates,
    )
    return remember(adaptive) { AppDatePickerState(adaptive) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal actual fun rememberPlatformDateRangePickerState(
    initialSelectedStartDateMillis: Long?,
    initialSelectedEndDateMillis: Long?,
    initialDisplayedMonthMillis: Long?,
    selectableDates: SelectableDates,
): AppDateRangePickerState {
    val adaptive = rememberAdaptiveDateRangePickerState(
        initialSelectedStartDateMillis = initialSelectedStartDateMillis,
        initialSelectedEndDateMillis = initialSelectedEndDateMillis,
        initialDisplayedMonthMillis = initialDisplayedMonthMillis,
        selectableDates = selectableDates,
    )
    return remember(adaptive) { AppDateRangePickerState(adaptive) }
}

@Composable
internal actual fun rememberPlatformTimePickerState(
    initialHour: Int,
    initialMinute: Int,
    is24Hour: Boolean,
): AppTimePickerState {
    val adaptive = rememberAdaptiveTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = is24Hour,
    )
    return remember(adaptive) { AppTimePickerState(adaptive) }
}

@Composable
internal actual fun AppDatePicker(state: AppDatePickerState) {
    AdaptiveDatePicker(state.adaptive)
}

@Composable
internal actual fun AppDateRangePicker(state: AppDateRangePickerState) {
    AdaptiveDateRangePicker(state = state.adaptive)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal actual fun AppTimePicker(
    state: AppTimePickerState,
    modifier: Modifier,
) {
    AdaptiveTimePicker(
        state = state.adaptive,
        modifier = modifier,
    )
}
