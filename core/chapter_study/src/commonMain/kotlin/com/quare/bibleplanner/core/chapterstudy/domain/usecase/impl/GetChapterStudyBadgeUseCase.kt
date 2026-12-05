package com.quare.bibleplanner.core.chapterstudy.domain.usecase.impl

import com.quare.bibleplanner.core.chapterstudy.domain.coordinator.ChapterStudyGenerationCoordinator
import com.quare.bibleplanner.core.chapterstudy.domain.model.ChapterStudyBadgeModel
import com.quare.bibleplanner.core.chapterstudy.domain.model.ChapterStudyTargetModel
import com.quare.bibleplanner.core.chapterstudy.domain.repository.ChapterStudyRepository
import com.quare.bibleplanner.core.chapterstudy.domain.store.ChapterStudyStatusPrefetchStore
import com.quare.bibleplanner.core.chapterstudy.domain.usecase.GetChapterStudyBadge
import com.quare.bibleplanner.core.provider.billing.domain.usecase.ObserveIsProUser
import com.quare.bibleplanner.core.user.domain.usecase.ObserveAuthenticatedUserId
import kotlinx.coroutines.flow.first

/*
 * Why: the badge only labels the entry to the study, so it never asks the server: it reads the status the reader
 * already prefetched for the tap. The server still decides on generation, so a stale badge costs nothing.
 */
internal class GetChapterStudyBadgeUseCase(
    private val repository: ChapterStudyRepository,
    private val scopeResolver: ChapterStudyScopeResolver,
    private val generationCoordinator: ChapterStudyGenerationCoordinator,
    private val statusPrefetchStore: ChapterStudyStatusPrefetchStore,
    private val observeAuthenticatedUserId: ObserveAuthenticatedUserId,
    private val observeIsProUser: ObserveIsProUser,
) : GetChapterStudyBadge {
    override suspend fun invoke(target: ChapterStudyTargetModel): ChapterStudyBadgeModel? {
        val scope = scopeResolver.resolve(target)
        val hasLocalStudy = repository.findCachedStudy(
            chapter = scope.chapter,
            languageCode = scope.languageCode,
        ) != null
        if (hasLocalStudy) return ChapterStudyBadgeModel.Generated
        val userId = observeAuthenticatedUserId().first() ?: return null
        if (observeIsProUser().first()) return ChapterStudyBadgeModel.Pro
        val status = statusPrefetchStore.find(
            ChapterStudyStatusKey(
                userId = userId,
                scope = scope,
            ),
        ) ?: return null
        if (status.isUnlocked) return ChapterStudyBadgeModel.Generated
        val spentCount = status.usedCount + generationCoordinator.getGeneratingCount(excluding = target)
        val remaining = status.freeLimit - spentCount
        // Why: with no free study left the entry leads to the unlock offer or the paywall, as a Pro feature does.
        return if (remaining > 0) ChapterStudyBadgeModel.Free(remaining) else ChapterStudyBadgeModel.Pro
    }
}
