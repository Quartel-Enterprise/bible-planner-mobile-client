package com.quare.bibleplanner.core.chapterstudy.domain.usecase.impl

internal sealed interface ChapterStudyAccessCheck {
    data object HasLocalStudy : ChapterStudyAccessCheck

    data object LoggedOut : ChapterStudyAccessCheck

    data object ProUser : ChapterStudyAccessCheck

    data class NeedsStatus(
        val key: ChapterStudyStatusKey,
    ) : ChapterStudyAccessCheck
}
