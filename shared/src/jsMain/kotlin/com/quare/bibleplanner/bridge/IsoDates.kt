package com.quare.bibleplanner.bridge

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn

/*
 * Why: the web's date inputs hand over ISO dates, which the ViewModels read as the UTC midnights Material's date pickers
 * hand over on the other UIs. Kept out of the exported presenter files, so these stay off the TypeScript API.
 */

internal fun String.toLocalDateOrNull(): LocalDate? = runCatching { LocalDate.parse(this) }.getOrNull()

internal fun LocalDate.toUtcMillis(): Long = atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()
