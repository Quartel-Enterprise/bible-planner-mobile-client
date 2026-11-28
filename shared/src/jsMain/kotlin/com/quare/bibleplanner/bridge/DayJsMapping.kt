package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.feature.day.presentation.model.DatePickerUiState
import com.quare.bibleplanner.feature.day.presentation.model.DatePresentationModel
import com.quare.bibleplanner.feature.day.presentation.model.DayMessage
import com.quare.bibleplanner.feature.day.presentation.model.DayUiAction
import com.quare.bibleplanner.feature.day.presentation.model.DayUiState
import com.quare.bibleplanner.feature.day.presentation.model.PickerType
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/*
 * Why: the mapping of DayPresenter lives in a file that isn't @JsExport, so its helpers stay out of the library's
 * exports (and their names can't clash there).
 */
internal fun DayUiState.toJs(): JsDayLoaded? = when (this) {
    DayUiState.Loading -> null
    is DayUiState.Loaded -> toJsLoaded()
}

private fun DayUiState.Loaded.toJsLoaded(): JsDayLoaded = JsDayLoaded(
    dayIndex = dayIndex,
    weekNumber = weekNumber,
    dayNumber = day.number,
    isRead = day.isRead,
    plannedReadDate = day.plannedReadDate?.toString(),
    readDate = formattedReadDate?.toIsoDateTime(),
    completedPassagesCount = completedPassagesCount,
    totalPassagesCount = totalPassagesCount,
    notes = day.notes.orEmpty(),
    passageRows = passageRows
        .map { row ->
            JsDayPassageRow(
                bookId = row.passage.bookId.name,
                chapterNumber = row.chapter?.number,
                startVerse = row.chapter?.startVerse,
                endVerse = row.chapter?.endVerse,
                isRead = row.isRead,
            )
        }.toTypedArray(),
    datePicker = datePickerUiState.toJs(),
)

// Why: the presentation model keeps the hour and minute as padded text; an unreadable one is left out with the date.
private fun DatePresentationModel.toIsoDateTime(): String? {
    val hour = hour.toIntOrNull() ?: return null
    val minute = minute.toIntOrNull() ?: return null
    return runCatching {
        LocalDateTime(
            year = year,
            month = month,
            day = day,
            hour = hour,
            minute = minute,
        ).toString()
    }.getOrNull()
}

// Why: initialTimestamp is the UTC midnight of the day the editor starts from, as Material's date picker reads it.
private fun DatePickerUiState.toJs(): JsDayDatePicker = JsDayDatePicker(
    visiblePicker = when (visiblePicker) {
        PickerType.DATE -> "date"
        PickerType.TIME -> "time"
        null -> null
    },
    initialDate = Instant
        .fromEpochMilliseconds(initialTimestamp)
        .toLocalDateTime(TimeZone.UTC)
        .date
        .toString(),
    initialHour = initialHour,
    initialMinute = initialMinute,
    latestSelectableDate = selectableDates.latestSelectableDate.toString(),
)

internal fun DayUiAction.toJsMessage(): JsDayMessage? = when (this) {
    is DayUiAction.ShowSnackBar -> JsDayMessage(
        key = when (message) {
            DayMessage.FAILED_TO_TOGGLE_CHAPTER -> "failed_to_toggle_chapter"
            DayMessage.NOTHING_TO_DELETE -> "nothing_to_delete"
        },
        text = null,
    )

    is DayUiAction.ShowSnackBarText -> JsDayMessage(
        key = "text",
        text = message,
    )

    DayUiAction.ClearFocus -> null
}
