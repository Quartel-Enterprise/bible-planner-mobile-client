package com.quare.bibleplanner.bridge

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/*
 * Why: Material's date picker, which the ViewModels follow, keeps a day as the UTC midnight of that date in epoch
 * millis, and the web's date inputs speak ISO dates ("2026-01-31"). Kept out of the @JsExport files, so these helpers
 * stay out of the library's exports. A malformed date is null.
 */
internal fun String.toUtcDateMillis(): Long? = runCatching {
    LocalDate.parse(this).atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()
}.getOrNull()

internal fun Long.toUtcIsoDate(): String = Instant
    .fromEpochMilliseconds(this)
    .toLocalDateTime(TimeZone.UTC)
    .date
    .toString()
