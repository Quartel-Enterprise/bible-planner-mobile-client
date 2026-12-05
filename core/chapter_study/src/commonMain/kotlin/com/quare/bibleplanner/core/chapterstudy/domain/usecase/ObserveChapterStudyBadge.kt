package com.quare.bibleplanner.core.chapterstudy.domain.usecase

import com.quare.bibleplanner.core.chapterstudy.domain.model.ChapterStudyBadgeModel
import com.quare.bibleplanner.core.chapterstudy.domain.model.ChapterStudyTargetModel
import kotlinx.coroutines.flow.Flow

/*
 * Why: null means there is nothing to tell (logged out, or the chapter's status was not prefetched yet). A null is
 * emitted again when the status it waits for changes (a login, another Bible version or language), so the caller can
 * prefetch the new one.
 */
fun interface ObserveChapterStudyBadge {
    operator fun invoke(target: ChapterStudyTargetModel): Flow<ChapterStudyBadgeModel?>
}
