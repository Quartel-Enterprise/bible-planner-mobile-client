package com.quare.bibleplanner.feature.read.presentation.study

import com.quare.bibleplanner.core.chapterstudy.domain.model.ChapterStudyTargetModel
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.core.utils.suspendRunCatching
import com.quare.bibleplanner.feature.read.domain.usecase.ReadStudyUseCases
import com.quare.bibleplanner.feature.read.presentation.model.ReadChapterStudyBadgeUiModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest

internal class ReadChapterStudyBadgeLoader(
    private val studyUseCases: ReadStudyUseCases,
) {
    /*
     * Why: mapLatest drops the request of a chapter the reader already scrolled past. The badge of the study entry
     * is read from the status this just prefetched for the tap, and again whenever a generation starts or ends,
     * since each one changes what is left of the free studies.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observe(visibleChapter: Flow<ChapterLocationModel>): Flow<ReadChapterStudyBadgeUiModel?> = combine(
        visibleChapter,
        studyUseCases.chapterStudyGenerationCoordinator.jobs
            .map { jobs -> jobs.map { job -> job.target to job.status } }
            .distinctUntilChanged(),
    ) { chapter, _ -> chapter }.mapLatest(::load)

    private suspend fun load(chapter: ChapterLocationModel): ReadChapterStudyBadgeUiModel? {
        val target = ChapterStudyTargetModel(
            bookId = chapter.bookId,
            chapterNumber = chapter.chapterNumber,
        )
        studyUseCases.prefetchChapterStudyStatus(target)
        return suspendRunCatching { studyUseCases.getChapterStudyBadge(target) }
            .getOrNull()
            ?.let { badge ->
                ReadChapterStudyBadgeUiModel(
                    chapter = chapter,
                    badge = badge,
                )
            }
    }
}
