package com.quare.bibleplanner.ui.component.date

import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.ui.Modifier

/*
 * Why: the pickers are the system ones on iOS and Material's elsewhere (Calf). Their states are the one seam over it,
 * so a screen reads the picked values without naming Calf.
 */
@Stable
expect class AppDatePickerState {
    val selectedDateMillis: Long?
}

@Stable
expect class AppDateRangePickerState {
    val selectedStartDateMillis: Long?
    val selectedEndDateMillis: Long?
}

@Stable
expect class AppTimePickerState {
    val hour: Int
    val minute: Int
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberAppDatePickerState(
    initialSelectedDateMillis: Long? = null,
    selectableDates: SelectableDates = DatePickerDefaults.AllDates,
): AppDatePickerState = rememberPlatformDatePickerState(
    initialSelectedDateMillis = initialSelectedDateMillis,
    selectableDates = selectableDates,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberAppDateRangePickerState(
    initialSelectedStartDateMillis: Long? = null,
    initialSelectedEndDateMillis: Long? = null,
    initialDisplayedMonthMillis: Long? = initialSelectedStartDateMillis,
    selectableDates: SelectableDates = DatePickerDefaults.AllDates,
): AppDateRangePickerState = rememberPlatformDateRangePickerState(
    initialSelectedStartDateMillis = initialSelectedStartDateMillis,
    initialSelectedEndDateMillis = initialSelectedEndDateMillis,
    initialDisplayedMonthMillis = initialDisplayedMonthMillis,
    selectableDates = selectableDates,
)

@Composable
fun rememberAppTimePickerState(
    initialHour: Int = 0,
    initialMinute: Int = 0,
    is24Hour: Boolean = false,
): AppTimePickerState = rememberPlatformTimePickerState(
    initialHour = initialHour,
    initialMinute = initialMinute,
    is24Hour = is24Hour,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal expect fun rememberPlatformDatePickerState(
    initialSelectedDateMillis: Long?,
    selectableDates: SelectableDates,
): AppDatePickerState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal expect fun rememberPlatformDateRangePickerState(
    initialSelectedStartDateMillis: Long?,
    initialSelectedEndDateMillis: Long?,
    initialDisplayedMonthMillis: Long?,
    selectableDates: SelectableDates,
): AppDateRangePickerState

@Composable
internal expect fun rememberPlatformTimePickerState(
    initialHour: Int,
    initialMinute: Int,
    is24Hour: Boolean,
): AppTimePickerState

@Composable
internal expect fun AppDatePicker(state: AppDatePickerState)

@Composable
internal expect fun AppDateRangePicker(state: AppDateRangePickerState)

@Composable
internal expect fun AppTimePicker(
    state: AppTimePickerState,
    modifier: Modifier,
)
