package com.quare.bibleplanner.feature.read.presentation.study

import com.quare.bibleplanner.core.chapterstudy.domain.model.ChapterStudyTargetModel
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.feature.read.domain.usecase.ReadStudyUseCases
import com.quare.bibleplanner.feature.read.presentation.model.ReadChapterStudyBadgeUiModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadChapterStudyBadgesUiModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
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
    fun observe(
        isStudyBeside: Flow<Boolean>,
        visibleChapter: Flow<ChapterLocationModel?>,
        shownChapters: Flow<List<ChapterLocationModel>>,
    ): Flow<ReadChapterStudyBadgesUiModel> {
        val chapterWithStudyEntry = combine(
            isStudyBeside,
            visibleChapter,
        ) { isBeside, chapter -> chapter.takeUnless { isBeside } }.distinctUntilChanged()
        val visibleBadge = chapterWithStudyEntry.flatMapLatest { chapter ->
            if (chapter == null) flowOf(null) else observeBadge(chapter)
        }
        return combine(
            visibleBadge,
            observeShownBadges(
                isStudyBeside = isStudyBeside,
                shownChapters = shownChapters,
            ),
        ) { visible, shown ->
            ReadChapterStudyBadgesUiModel(
                visible = visible,
                shown = shown,
            )
            // Why: the reader's state is built from this, and must not wait for the first badge to be read.
        }.onStart { emit(ReadChapterStudyBadgesUiModel.NONE) }
    }

    /*
     * Why: vertical reading lists several chapters, each with its own study entry, so each keeps the badge it
     * already has instead of only the chapter in view having one. Nothing is prefetched for them: a chapter gets
     * its status when it comes into view, and its badge stays from then on.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeShownBadges(
        isStudyBeside: Flow<Boolean>,
        shownChapters: Flow<List<ChapterLocationModel>>,
    ): Flow<List<ReadChapterStudyBadgeUiModel>> = combine(
        isStudyBeside,
        shownChapters,
    ) { isBeside, chapters -> if (isBeside) emptyList() else chapters }
        .distinctUntilChanged()
        .flatMapLatest { chapters ->
            if (chapters.isEmpty()) {
                flowOf(emptyList())
            } else {
                combine(chapters.map(::observeKnownBadge)) { badges -> badges.filterNotNull() }
            }
        }

    private fun observeKnownBadge(chapter: ChapterLocationModel): Flow<ReadChapterStudyBadgeUiModel?> = studyUseCases
        .observeChapterStudyBadge(chapter.toStudyTarget())
        .map { badge ->
            badge?.let {
                ReadChapterStudyBadgeUiModel(
                    chapter = chapter,
                    badge = it,
                )
            }
        }

    private fun ChapterLocationModel.toStudyTarget(): ChapterStudyTargetModel = ChapterStudyTargetModel(
        bookId = bookId,
        chapterNumber = chapterNumber,
    )

    private fun observeBadge(chapter: ChapterLocationModel): Flow<ReadChapterStudyBadgeUiModel?> {
        val target = chapter.toStudyTarget()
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
            }
    }
}
