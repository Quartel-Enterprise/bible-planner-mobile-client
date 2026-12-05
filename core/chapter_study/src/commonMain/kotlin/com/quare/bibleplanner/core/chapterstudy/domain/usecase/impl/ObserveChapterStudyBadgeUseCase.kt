package com.quare.bibleplanner.core.chapterstudy.domain.usecase.impl

import com.quare.bibleplanner.core.chapterstudy.domain.coordinator.ChapterStudyGenerationCoordinator
import com.quare.bibleplanner.core.chapterstudy.domain.model.ChapterStudyBadgeModel
import com.quare.bibleplanner.core.chapterstudy.domain.model.ChapterStudyStatusModel
import com.quare.bibleplanner.core.chapterstudy.domain.model.ChapterStudyTargetModel
import com.quare.bibleplanner.core.chapterstudy.domain.store.ChapterStudyStatusPrefetchStore
import com.quare.bibleplanner.core.chapterstudy.domain.usecase.ObserveChapterStudyBadge
import com.quare.bibleplanner.core.provider.billing.domain.usecase.ObserveIsProUser
import com.quare.bibleplanner.core.user.domain.usecase.ObserveAuthenticatedUserId
import com.quare.bibleplanner.core.utils.suspendRunCatching
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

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
    /*
     * Why: deduplicated together with the status key, so a null is told again when the account, the Bible version or
     * the language changes the status it waits for: the caller then prefetches that one. A phase change of a running
     * generation changes neither the count nor the reward, so it does not read the badge again.
     */
    override fun invoke(target: ChapterStudyTargetModel): Flow<ChapterStudyBadgeModel?> = combine(
        observeAuthenticatedUserId().distinctUntilChanged(),
        observeIsProUser().distinctUntilChanged(),
        scopeResolver.observe(target),
        generationCoordinator.jobs
            .map { jobs -> jobs.map { job -> job.target to job.status } }
            .distinctUntilChanged(),
        statusPrefetchStore.statusesByKey,
    ) { userId, isProUser, scope, _, statusesByKey ->
        // Why: one failed read (the local database) leaves this emission without a badge, not the whole flow.
        val check = suspendRunCatching {
            localAccessChecker.check(
                scope = scope,
                userId = userId,
                isProUser = isProUser,
            )
        }.getOrNull()
        val badge = when (check) {
            ChapterStudyAccessCheck.HasLocalStudy -> ChapterStudyBadgeModel.Generated

            ChapterStudyAccessCheck.LoggedOut,
            null,
            -> null

            ChapterStudyAccessCheck.ProUser -> ChapterStudyBadgeModel.Pro

            is ChapterStudyAccessCheck.NeedsStatus -> statusesByKey[check.key]?.let { status ->
                getBadgeFromStatus(
                    status = status,
                    target = target,
                )
            }
        }
        (check as? ChapterStudyAccessCheck.NeedsStatus)?.key to badge
    }.distinctUntilChanged()
        .map { (_, badge) -> badge }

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
