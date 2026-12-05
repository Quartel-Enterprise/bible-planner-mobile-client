package com.quare.bibleplanner.core.chapterstudy.domain.usecase.impl

import com.quare.bibleplanner.core.chapterstudy.domain.coordinator.ChapterStudyGenerationCoordinator
import com.quare.bibleplanner.core.chapterstudy.domain.model.ChapterStudyBadgeModel
import com.quare.bibleplanner.core.chapterstudy.domain.model.ChapterStudyStatusModel
import com.quare.bibleplanner.core.chapterstudy.domain.model.ChapterStudyTargetModel
import com.quare.bibleplanner.core.chapterstudy.domain.store.ChapterStudyStatusPrefetchStore
import com.quare.bibleplanner.core.chapterstudy.domain.usecase.ObserveChapterStudyBadge
import com.quare.bibleplanner.core.provider.billing.domain.usecase.ObserveIsProUser
import com.quare.bibleplanner.core.user.domain.usecase.ObserveAuthenticatedUserId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

/*
 * Why: the badge only labels the entry to the study, so it never asks the server: it reads the status the reader
 * prefetches for the tap. It is read again when the account, the subscription, the Bible version, the language, a
 * generation or the prefetched statuses change, since each one changes what the next tap costs.
 */
internal class ObserveChapterStudyBadgeUseCase(
    private val localAccessChecker: ChapterStudyLocalAccessChecker,
    private val scopeResolver: ChapterStudyScopeResolver,
    private val quotaChecker: ChapterStudyQuotaChecker,
    private val generationCoordinator: ChapterStudyGenerationCoordinator,
    private val statusPrefetchStore: ChapterStudyStatusPrefetchStore,
    private val observeAuthenticatedUserId: ObserveAuthenticatedUserId,
    private val observeIsProUser: ObserveIsProUser,
) : ObserveChapterStudyBadge {
    override fun invoke(target: ChapterStudyTargetModel): Flow<ChapterStudyBadgeModel?> = combine(
        observeAuthenticatedUserId().distinctUntilChanged(),
        observeIsProUser().distinctUntilChanged(),
        scopeResolver.observe(target),
        generationCoordinator.jobs,
        statusPrefetchStore.statusesByKey,
    ) { _, _, _, _, statusesByKey ->
        when (val check = localAccessChecker.check(target)) {
            ChapterStudyAccessCheck.HasLocalStudy -> ChapterStudyBadgeModel.Generated

            ChapterStudyAccessCheck.LoggedOut -> null

            ChapterStudyAccessCheck.ProUser -> ChapterStudyBadgeModel.Pro

            is ChapterStudyAccessCheck.NeedsStatus -> statusesByKey[check.key]?.let { status ->
                getBadgeFromStatus(
                    status = status,
                    target = target,
                )
            }
        }
    }.distinctUntilChanged()

    private fun getBadgeFromStatus(
        status: ChapterStudyStatusModel,
        target: ChapterStudyTargetModel,
    ): ChapterStudyBadgeModel? {
        if (status.isUnlocked) return ChapterStudyBadgeModel.Generated
        val remainingFree = quotaChecker.getRemainingFree(
            status = status,
            target = target,
        )
        return when {
            remainingFree > 0 -> ChapterStudyBadgeModel.Free(remainingFree)

            // Why: a rewarded generation that failed left a free retry, so the tap opens the study with no offer.
            generationCoordinator.hasUnservedReward(target) -> null

            // Why: with no free study left the entry leads to the unlock offer or the paywall, as a Pro feature does.
            else -> ChapterStudyBadgeModel.Pro
        }
    }
}
