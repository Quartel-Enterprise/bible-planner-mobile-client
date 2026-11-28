package com.quare.bibleplanner.nativeui

import com.quare.bibleplanner.core.date.DateRepresentation
import com.quare.bibleplanner.core.date.toDateRepresentation
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

// Why: Swift can't read a Kotlin Instant, and the day relative to today must match the one Compose shows.
object NativeDates {
    fun getEpochMillis(instant: Instant): Long = instant.toEpochMilliseconds()

    fun getDateRepresentation(instant: Instant): DateRepresentation =
        instant.toLocalDateTime(TimeZone.currentSystemDefault()).date.toDateRepresentation()
}
