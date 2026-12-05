package com.quare.bibleplanner.feature.read.presentation.study

import com.quare.bibleplanner.core.chapterstudy.domain.model.ChapterStudyTargetModel
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.feature.read.domain.usecase.ReadStudyUseCases
import com.quare.bibleplanner.feature.read.presentation.model.ReadChapterStudyBadgeUiModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.transform
import kotlinx.coroutines.flow.withIndex

internal class ReadChapterStudyBadgeLoader(
    private val studyUseCases: ReadStudyUseCases,
) {
    /*
     * Why: flatMapLatest drops the request of a chapter the reader already scrolled past, and a null chapter (the
     * study sits beside the reader, where the entry is hidden) clears the badge and prefetches nothing. The status
     * is prefetched once the chapter shows, as a head start for the tap, and again whenever the badge has nothing
     * to tell: a generation clears the prefetched statuses, and a login makes them worth asking for. Each badge is
     * shown before that request, so a slow or offline one never holds back what is already known.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observe(visibleChapter: Flow<ChapterLocationModel?>): Flow<ReadChapterStudyBadgeUiModel?> =
        visibleChapter.flatMapLatest { chapter ->
            if (chapter == null) flowOf(null) else observeBadge(chapter)
        }

    private fun observeBadge(chapter: ChapterLocationModel): Flow<ReadChapterStudyBadgeUiModel?> {
        val target = ChapterStudyTargetModel(
            bookId = chapter.bookId,
            chapterNumber = chapter.chapterNumber,
        )
        return studyUseCases
            .observeChapterStudyBadge(target)
            .withIndex()
            .transform { (index, badge) ->
                emit(
                    badge?.let {
                        ReadChapterStudyBadgeUiModel(
                            chapter = chapter,
                            badge = it,
                        )
                    },
                )
                if (index == 0 || badge == null) studyUseCases.prefetchChapterStudyStatus(target)
            }.catch { emit(null) }
    }
}
