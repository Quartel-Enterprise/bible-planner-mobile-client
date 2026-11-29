package com.quare.bibleplanner.core.daystudy.domain.coordinator

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.daystudy.domain.exception.LimitReachedException
import com.quare.bibleplanner.core.daystudy.domain.model.DayStudyGenerationEventModel
import com.quare.bibleplanner.core.daystudy.domain.model.DayStudyGenerationJob
import com.quare.bibleplanner.core.daystudy.domain.model.DayStudyGenerationStatus
import com.quare.bibleplanner.core.daystudy.domain.model.DayStudyPhaseModel
import com.quare.bibleplanner.core.daystudy.domain.usecase.GetDayStudyUseCase
import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.core.model.route.DayNavRoute
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.model.toPlanTypeAnalyticsValue
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.billing.domain.usecase.ObserveIsProUser
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import com.quare.bibleplanner.core.utils.suspendRunCatching
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import software.quare.connectivity.IsConnected
import software.quare.connectivity.NetworkConnectivityObserver
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

class DayStudyGenerationCoordinatorImpl(
    private val applicationScope: ApplicationScope,
    private val getDayStudy: GetDayStudyUseCase,
    private val observeIsProUser: ObserveIsProUser,
    private val networkConnectivityObserver: NetworkConnectivityObserver,
    private val isConnected: IsConnected,
    private val trackEvent: TrackEvent,
) : DayStudyGenerationCoordinator {
    override val jobs: StateFlow<List<DayStudyGenerationJob>>
        field = MutableStateFlow<List<DayStudyGenerationJob>>(emptyList())

    /*
     * Why: the day on screen already shows its own card/sheet, so the global floating card
     * suppresses this key and only shows backgrounded days.
     */
    override val activeKey: StateFlow<String?>
        field = MutableStateFlow<String?>(null)

    /*
     * Why: the card's Open navigates first; the arriving day screen consumes this one-shot key
     * to open the study.
     */
    override val pendingOpenKey: StateFlow<String?>
        field = MutableStateFlow<String?>(null)

    // Why: dismissing only hides the card; generation keeps running and caching regardless.
    override val dismissedKeys: StateFlow<Set<String>>
        field = MutableStateFlow<Set<String>>(emptySet())

    private val unservedRewardKeys = MutableStateFlow<Set<String>>(emptySet())

    /*
     * Why: the day's card and the day study route hold the same day at once, and the route is cleared after the pop
     * that returns to the day, so a day stays active until every holder lets it go. Only the main thread calls these.
     */
    private val activeHolderCounts: MutableMap<String, Int> = linkedMapOf()
    private val connectivityPollInterval: Duration = 3.seconds
    private val generationStartMarks: MutableMap<String, TimeMark> = mutableMapOf()
    private val phaseEntriesByKey: MutableMap<String, MutableMap<DayStudyPhaseModel, Long>> = mutableMapOf()
    private val logger = Logger.withTag(PERF_LOG_TAG)

    override fun keyOf(dayRoute: DayNavRoute): String = listOf(
        dayRoute.readingPlanType,
        dayRoute.weekNumber.toString(),
        dayRoute.dayNumber.toString(),
    ).joinToString(KEY_SEPARATOR)

    override fun start(
        passages: List<PassageModel>,
        dayRoute: DayNavRoute,
        label: String,
        isRewarded: Boolean,
    ): String {
        val key = keyOf(dayRoute)
        if (isGenerating(key)) return key
        dismissedKeys.update { it - key }
        if (isRewarded) unservedRewardKeys.update { it + key }
        generationStartMarks[key] = TimeSource.Monotonic.markNow()
        putJob(
            DayStudyGenerationJob(
                key = key,
                label = label,
                dayRoute = dayRoute,
                phase = null,
                status = DayStudyGenerationStatus.Generating,
            ),
        )
        applicationScope.launch {
            val streamJob = launch {
                runGeneration(
                    key = key,
                    passages = passages,
                    dayRoute = dayRoute,
                    isRewarded = isRewarded,
                )
            }
            val connectivityWatcher = launch {
                observeConnectivity().firstOrNull { isOnline -> !isOnline } ?: return@launch
                streamJob.cancel()
                failGeneration(
                    key = key,
                    dayRoute = dayRoute,
                    isRewarded = isRewarded,
                    isLimitReached = false,
                    isOffline = true,
                )
            }
            streamJob.join()
            connectivityWatcher.cancel()
        }
        return key
    }

    private fun observeConnectivity(): Flow<Boolean> = merge(
        networkConnectivityObserver.observe(),
        flow {
            while (true) {
                delay(connectivityPollInterval)
                emit(isConnected())
            }
        },
    )

    private suspend fun runGeneration(
        key: String,
        passages: List<PassageModel>,
        dayRoute: DayNavRoute,
        isRewarded: Boolean,
    ) {
        suspendRunCatching {
            collectGeneration(
                key = key,
                dayRoute = dayRoute,
                passages = passages,
                isRewarded = isRewarded,
            )
        }.onFailure { throwable ->
            failGeneration(
                key = key,
                dayRoute = dayRoute,
                isRewarded = isRewarded,
                isLimitReached = throwable is LimitReachedException,
                isOffline = false,
            )
        }
    }

    private suspend fun collectGeneration(
        key: String,
        dayRoute: DayNavRoute,
        passages: List<PassageModel>,
        isRewarded: Boolean,
    ) {
        try {
            getDayStudy(
                passages = passages,
                isRewarded = isRewarded,
            ).collect { event ->
                when (event) {
                    is DayStudyGenerationEventModel.PhaseChanged -> {
                        recordPhaseEntry(
                            key = key,
                            phase = event.phase,
                        )
                        updateJob(key) { it.copy(phase = event.phase) }
                    }

                    is DayStudyGenerationEventModel.Completed -> {
                        unservedRewardKeys.update { it - key }
                        updateJob(key) { it.copy(status = DayStudyGenerationStatus.Done(event.study)) }
                        trackGenerationEnd(
                            name = AnalyticsEventNames.DAY_STUDY_GENERATION_COMPLETED,
                            dayRoute = dayRoute,
                            isRewarded = isRewarded,
                        )
                        trackGenerationTime(
                            key = key,
                            reason = null,
                        )
                    }
                }
            }
        } catch (timeout: TimeoutCancellationException) {
            throw IllegalStateException("Day study stream stalled without events", timeout)
        }
    }

    private suspend fun failGeneration(
        key: String,
        dayRoute: DayNavRoute,
        isRewarded: Boolean,
        isLimitReached: Boolean,
        isOffline: Boolean,
    ) {
        if (isLimitReached) unservedRewardKeys.update { it - key }
        val reason = when {
            isLimitReached -> LIMIT_REACHED_REASON
            isOffline -> OFFLINE_REASON
            else -> ERROR_REASON
        }
        updateJob(key) {
            it.copy(
                status = DayStudyGenerationStatus.Failed(
                    isLimitReached = isLimitReached,
                    isOffline = isOffline,
                ),
            )
        }
        trackGenerationEnd(
            name = AnalyticsEventNames.DAY_STUDY_GENERATION_FAILED,
            dayRoute = dayRoute,
            isRewarded = isRewarded,
            extraParams = mapOf(AnalyticsParams.REASON to reason),
        )
        trackGenerationTime(
            key = key,
            reason = reason,
        )
    }

    override fun setActive(key: String) {
        activeHolderCounts[key] = (activeHolderCounts[key] ?: 0) + 1
        activeKey.value = key
    }

    override fun clearActive(key: String) {
        val remainingHolders = (activeHolderCounts[key] ?: 0) - 1
        if (remainingHolders > 0) {
            activeHolderCounts[key] = remainingHolders
            return
        }
        activeHolderCounts.remove(key)
        activeKey.update { current -> current.takeIf { it != key } ?: activeHolderCounts.keys.lastOrNull() }
    }

    override fun requestOpen(key: String) {
        pendingOpenKey.value = key
    }

    override fun consumePendingOpen(key: String) {
        pendingOpenKey.update { current -> current.takeIf { it != key } }
    }

    override fun dismissFromCard(key: String) {
        dismissedKeys.update { it + key }
    }

    override fun acknowledge(key: String) {
        jobs.update { currentJobs -> currentJobs.filterNot { it.key == key } }
        dismissedKeys.update { it - key }
    }

    override fun getGeneratingCount(excludingKey: String?): Int = jobs.value.count { job ->
        job.key != excludingKey && job.status == DayStudyGenerationStatus.Generating
    }

    override fun hasUnservedReward(key: String): Boolean = key in unservedRewardKeys.value

    private fun isGenerating(key: String): Boolean =
        jobs.value.any { it.key == key && it.status == DayStudyGenerationStatus.Generating }

    private fun putJob(job: DayStudyGenerationJob) {
        jobs.update { currentJobs -> currentJobs.filterNot { it.key == job.key } + job }
    }

    private fun updateJob(
        key: String,
        transform: (DayStudyGenerationJob) -> DayStudyGenerationJob,
    ) {
        jobs.update { currentJobs -> currentJobs.map { job -> if (job.key == key) transform(job) else job } }
    }

    private fun recordPhaseEntry(
        key: String,
        phase: DayStudyPhaseModel,
    ) {
        val mark = generationStartMarks[key] ?: return
        phaseEntriesByKey
            .getOrPut(key, ::mutableMapOf)
            .getOrPut(phase) { mark.elapsedNow().inWholeMilliseconds }
    }

    private suspend fun trackGenerationTime(
        key: String,
        reason: String?,
    ) {
        val mark = generationStartMarks.remove(key) ?: return
        val durationMs = mark.elapsedNow().inWholeMilliseconds
        val phaseDurations = getPhaseDurations(
            entries = phaseEntriesByKey.remove(key).orEmpty(),
            totalMs = durationMs,
        )
        logger.d {
            "day_study_generation_time key=$key durationMs=$durationMs success=${reason == null} " +
                "reason=$reason phases=$phaseDurations"
        }
        trackEvent(
            name = AnalyticsEventNames.DAY_STUDY_GENERATION_TIME,
            params = buildMap {
                put(AnalyticsParams.DURATION_MS, durationMs)
                put(AnalyticsParams.SUCCESS, reason == null)
                put(AnalyticsParams.IS_PRO, observeIsProUser().first())
                reason?.let { put(AnalyticsParams.REASON, it) }
                putAll(phaseDurations)
            },
        )
    }

    private fun getPhaseDurations(
        entries: Map<DayStudyPhaseModel, Long>,
        totalMs: Long,
    ): Map<String, Long> {
        val ordered = entries.entries.sortedBy { it.value }
        return ordered
            .mapIndexed { index, entry ->
                val end = ordered.getOrNull(index + 1)?.value ?: totalMs
                entry.key.toDurationParam() to (end - entry.value)
            }.toMap()
    }

    private suspend fun trackGenerationEnd(
        name: String,
        dayRoute: DayNavRoute,
        isRewarded: Boolean,
        extraParams: Map<String, Any> = emptyMap(),
    ) {
        trackEvent(
            name = name,
            params = mapOf(
                AnalyticsParams.PLAN_TYPE to dayRoute.readingPlanType.toPlanTypeAnalyticsValue(),
                AnalyticsParams.WEEK_NUMBER to dayRoute.weekNumber,
                AnalyticsParams.DAY_NUMBER to dayRoute.dayNumber,
                AnalyticsParams.IS_PRO to observeIsProUser().first(),
                AnalyticsParams.IS_REWARDED to isRewarded,
            ) + extraParams,
        )
    }

    private companion object {
        const val KEY_SEPARATOR = "|"
        const val LIMIT_REACHED_REASON = "limit_reached"
        const val ERROR_REASON = "error"
        const val OFFLINE_REASON = "offline"
        const val PERF_LOG_TAG = "DayStudyPerf"
    }
}

private fun DayStudyPhaseModel.toDurationParam(): String = when (this) {
    DayStudyPhaseModel.READING -> AnalyticsParams.READING_MS
    DayStudyPhaseModel.CHAPTERS -> AnalyticsParams.CHAPTERS_MS
    DayStudyPhaseModel.CONTEXT -> AnalyticsParams.CONTEXT_MS
    DayStudyPhaseModel.QUESTIONS -> AnalyticsParams.QUESTIONS_MS
}
