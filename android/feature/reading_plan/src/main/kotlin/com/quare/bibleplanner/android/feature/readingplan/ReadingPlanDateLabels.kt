package com.quare.bibleplanner.android.feature.readingplan

import androidx.compose.runtime.Composable
import com.quare.bibleplanner.android.designsystem.date.rememberShortMonthLabel
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month

@Composable
internal fun Month.toShortMonthLabel(): String = rememberShortMonthLabel(this)

@Composable
internal fun LocalDate.toShortDateLabel(): String = "${day.toDayLabel()} ${month.toShortMonthLabel()}"

internal fun Int.toDayLabel(): String = toString().padStart(2, '0')
