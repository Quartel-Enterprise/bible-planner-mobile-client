package com.quare.bibleplanner.core.chapterstudy.domain.usecase.impl

import com.quare.bibleplanner.core.chapterstudy.domain.model.ChapterStudyTargetModel
import com.quare.bibleplanner.core.chapterstudy.domain.repository.ChapterStudyRepository
import com.quare.bibleplanner.core.provider.billing.domain.usecase.ObserveIsProUser
import com.quare.bibleplanner.core.user.domain.usecase.ObserveAuthenticatedUserId
import kotlinx.coroutines.flow.first

internal class ChapterStudyLocalAccessChecker(
    private val repository: ChapterStudyRepository,
    private val scopeResolver: ChapterStudyScopeResolver,
    private val observeAuthenticatedUserId: ObserveAuthenticatedUserId,
    private val observeIsProUser: ObserveIsProUser,
) {
    // Why: the account and the subscription are only read when the step before them didn't decide.
    suspend fun check(target: ChapterStudyTargetModel): ChapterStudyAccessCheck = check(
        scope = scopeResolver.resolve(target),
        getUserId = { observeAuthenticatedUserId().first() },
        getIsProUser = { observeIsProUser().first() },
    )

    // Why: for a caller that already observes the scope, the account and the subscription.
    suspend fun check(
        scope: ChapterStudyScope,
        userId: String?,
        isProUser: Boolean,
    ): ChapterStudyAccessCheck = check(
        scope = scope,
        getUserId = { userId },
        getIsProUser = { isProUser },
    )

    private suspend fun check(
        scope: ChapterStudyScope,
        getUserId: suspend () -> String?,
        getIsProUser: suspend () -> Boolean,
    ): ChapterStudyAccessCheck {
        val hasLocalStudy = repository.findCachedStudy(
            chapter = scope.chapter,
            languageCode = scope.languageCode,
        ) != null
        if (hasLocalStudy) return ChapterStudyAccessCheck.HasLocalStudy
        val userId = getUserId() ?: return ChapterStudyAccessCheck.LoggedOut
        if (getIsProUser()) return ChapterStudyAccessCheck.ProUser
        return ChapterStudyAccessCheck.NeedsStatus(
            ChapterStudyStatusKey(
                userId = userId,
                scope = scope,
            ),
        )
    }
}
