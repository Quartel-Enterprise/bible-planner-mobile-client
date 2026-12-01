package com.quare.bibleplanner.android.feature.readingplan

import androidx.compose.runtime.Composable
import com.quare.bibleplanner.android.designsystem.date.rememberMonthLabel
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month

private const val SHORT_MONTH_LENGTH = 3

@Composable
internal fun Month.toShortMonthLabel(): String = rememberMonthLabel(
    month = this,
    year = null,
).take(SHORT_MONTH_LENGTH)

@Composable
internal fun LocalDate.toShortDateLabel(): String = "${day.toDayLabel()} ${month.toShortMonthLabel()}"

internal fun Int.toDayLabel(): String = toString().padStart(2, '0')
