package com.quare.bibleplanner.feature.day.presentation.mapper

import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.feature.day.domain.model.ChapterClickStrategy
import com.quare.bibleplanner.feature.day.domain.model.UpdateReadStatusOfPassageStrategy
import com.quare.bibleplanner.feature.day.presentation.model.DayPassageRow

// Why: a passage without chapters is a whole book, read and toggled as one row.
internal fun List<PassageModel>.toDayPassageRows(
    chapterReadStatus: Map<Pair<Int, Int>, Boolean>,
): List<DayPassageRow> = flatMapIndexed { passageIndex, passage ->
    if (passage.chapters.isEmpty()) {
        listOf(
            DayPassageRow(
                passage = passage,
                chapter = null,
                isRead = passage.isRead,
                clickStrategy = ChapterClickStrategy.NavigateToFirstChapterOfTheBook(
                    bookId = passage.bookId,
                    isChapterRead = passage.isRead,
                ),
                toggleStrategy = UpdateReadStatusOfPassageStrategy.EntireBook(passageIndex),
            ),
        )
    } else {
        passage.chapters.mapIndexed { chapterIndex, chapter ->
            DayPassageRow(
                passage = passage,
                chapter = chapter,
                isRead = chapterReadStatus[passageIndex to chapterIndex] == true,
                clickStrategy = ChapterClickStrategy.NavigateToChapter(
                    bookId = passage.bookId,
                    isChapterRead = passage.isRead,
                    chapterNumber = chapter.number,
                ),
                toggleStrategy = UpdateReadStatusOfPassageStrategy.Chapter(
                    passageIndex = passageIndex,
                    chapterIndex = chapterIndex,
                ),
            )
        }
    }
}
