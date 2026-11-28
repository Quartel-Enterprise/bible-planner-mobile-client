package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.books.util.toVerseNumbersLabel
import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationGroupLabel
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationGroupUiModel
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationItemUiModel
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationPeriod
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationTypeFilter
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationsContentUiModel
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationsUiState
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.number
import software.quare.loadable.valueOrNull

/*
 * Why: the mapping of AnnotationsPresenter lives in a file that isn't @JsExport, so its helpers stay out of the
 * library's exports (and their names can't clash there).
 */
internal fun AnnotationsUiState.toJs(): JsAnnotationsState = JsAnnotationsState(
    content = content.valueOrNull()?.toJs(),
    searchQuery = searchQuery,
    isCustomRangePickerOpen = isCustomRangePickerOpen,
    pendingRemoval = pendingRemoval?.toJs(),
)

private fun AnnotationsContentUiModel.toJs(): JsAnnotationsContent = JsAnnotationsContent(
    totalCount = totalCount,
    shownCount = shownCount,
    typeFilters = typeFilters
        .map { filter ->
            JsAnnotationTypeFilter(
                type = filter.type.toJsKey(),
                count = filter.count,
                isSelected = filter.isSelected,
            )
        }.toTypedArray(),
    colorFilters = colorFilters
        .map { filter ->
            JsAnnotationColorFilter(
                color = filter.color.toJs(),
                count = filter.count,
                isSelected = filter.isSelected,
            )
        }.toTypedArray(),
    bookFilters = bookFilters
        .map { filter ->
            JsAnnotationBookFilter(
                bookId = filter.bookId?.name,
                count = filter.count,
                isSelected = filter.isSelected,
            )
        }.toTypedArray(),
    periodFilters = periodFilters
        .map { filter ->
            JsAnnotationPeriodFilter(
                period = filter.period.toJsKey(),
                count = filter.count,
                isSelected = filter.isSelected,
            )
        }.toTypedArray(),
    selectedBookId = selectedBookId?.name,
    selectedPeriod = selectedPeriod.toJsKey(),
    customRangeStart = customRange?.start?.toString(),
    customRangeEnd = customRange?.end?.toString(),
    today = today.toString(),
    hasActiveFilters = hasActiveFilters,
    groups = groups.map { group -> group.toJs() }.toTypedArray(),
    otherVersions = otherVersions
        .map { otherVersion ->
            JsAnnotationsOtherVersion(
                bibleVersionId = otherVersion.bibleVersionId,
                versionAbbreviation = otherVersion.versionAbbreviation,
                count = otherVersion.count,
            )
        }.toTypedArray(),
)

private fun AnnotationGroupUiModel.toJs(): JsAnnotationGroup {
    val monthOfYear = label as? AnnotationGroupLabel.MonthOfYear
    return JsAnnotationGroup(
        label = when (label) {
            AnnotationGroupLabel.Today -> "today"
            AnnotationGroupLabel.Yesterday -> "yesterday"
            is AnnotationGroupLabel.MonthOfYear -> "month"
        },
        month = monthOfYear?.month?.number,
        year = monthOfYear?.year,
        items = items.map { item -> item.toJs() }.toTypedArray(),
    )
}

private fun AnnotationItemUiModel.toJs(): JsAnnotationItem = JsAnnotationItem(
    key = key,
    bookId = passage.chapter.bookId.name,
    chapterNumber = passage.chapter.chapterNumber,
    verseNumbers = passage.verseNumbers.toVerseNumbersLabel(),
    text = text,
    versionAbbreviation = versionAbbreviation,
    highlightColor = passage.highlightColor?.toJs(),
    isSaved = passage.isSaved,
    note = passage.note?.text,
)

private fun HighlightColor.toJs(): JsHighlightColor = JsHighlightColor(
    key = key,
    preset = (this as? HighlightColor.Preset)?.preset?.key,
    hue = (this as? HighlightColor.Custom)?.hue,
    lightness = (this as? HighlightColor.Custom)?.lightness,
)

internal fun AnnotationTypeFilter.toJsKey(): String = name.lowercase()

internal fun AnnotationPeriod.toJsKey(): String = name.lowercase()

/*
 * Why: the custom range picker's two ISO dates as the UTC midnights the ViewModel reads, as Material's date range
 * picker hands them over; null when either is malformed or after today.
 */
internal fun parseCustomRange(
    start: String,
    end: String?,
    today: LocalDate,
): Pair<Long, Long?>? {
    val startDate = start.toLocalDateOrNull() ?: return null
    val endDate = end?.let { it.toLocalDateOrNull() ?: return null }
    if (startDate > today || (endDate != null && endDate > today)) return null
    return startDate.toUtcMillis() to endDate?.toUtcMillis()
}

private fun String.toLocalDateOrNull(): LocalDate? = runCatching { LocalDate.parse(this) }.getOrNull()

private fun LocalDate.toUtcMillis(): Long = atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()
