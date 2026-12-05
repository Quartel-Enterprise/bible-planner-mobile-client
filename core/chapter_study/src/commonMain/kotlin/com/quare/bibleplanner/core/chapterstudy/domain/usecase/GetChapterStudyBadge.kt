package com.quare.bibleplanner.core.chapterstudy.domain.usecase

import com.quare.bibleplanner.core.chapterstudy.domain.model.ChapterStudyBadgeModel
import com.quare.bibleplanner.core.chapterstudy.domain.model.ChapterStudyTargetModel

// Why: null means there is nothing to tell (logged out, or the chapter's status was not prefetched yet).
fun interface GetChapterStudyBadge {
    suspend operator fun invoke(target: ChapterStudyTargetModel): ChapterStudyBadgeModel?
}
