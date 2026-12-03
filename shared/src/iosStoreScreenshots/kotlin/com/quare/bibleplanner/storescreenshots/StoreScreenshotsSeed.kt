package com.quare.bibleplanner.storescreenshots

import com.quare.bibleplanner.core.books.domain.usecase.InitializeBibleVersionsUseCase
import com.quare.bibleplanner.core.books.domain.usecase.InitializeBooksIfNeededUseCase
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.model.theme.Theme
import com.quare.bibleplanner.core.plan.domain.repository.PlanRepository
import com.quare.bibleplanner.core.plan.domain.usecase.SetPlanStartTimeUseCase
import com.quare.bibleplanner.core.plan.domain.usecase.UpdateDayReadStatusUseCase
import com.quare.bibleplanner.core.preferences.themeselection.domain.usecase.SetThemeOption
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.applanguage.domain.usecase.SetAppLanguage
import org.koin.core.Koin

/*
 * Why: the reading the Compose plan shot shows (week 16 of the chronological plan, in 1 Kings): the first 15 weeks
 * and three days of the 16th read, today the 16th week's fourth day, and the last 14 of them read on consecutive
 * days. The days read before the streak were read DAYS_BEFORE_STREAK_GAP days early, the gap that starts it.
 */
internal class StoreScreenshotsSeed(
    private val koin: Koin,
    private val clock: StoreScreenshotsClock,
) {
    suspend fun seed(run: StoreScreenshotsRun) {
        koin.get<InitializeBooksIfNeededUseCase>()()
        koin.get<InitializeBibleVersionsUseCase>()()
        koin.get<SetAppLanguage>()(getLanguage(run.languageTag))
        koin.get<SetThemeOption>()(if (run.isDark) Theme.DARK else Theme.LIGHT)
        koin.get<PlanRepository>().setSelectedReadingPlan(ReadingPlanType.CHRONOLOGICAL)
        val today = clock.getDeviceTimestamp()
        val planStart = today - READ_DAYS * MILLIS_PER_DAY
        koin.get<SetPlanStartTimeUseCase>()(SetPlanStartTimeUseCase.Strategy.SpecificTime(planStart))
        markSampleDaysRead(planStart)
    }

    private suspend fun markSampleDaysRead(planStart: Long) {
        val updateDayReadStatus = koin.get<UpdateDayReadStatusUseCase>()
        repeat(READ_DAYS) { dayIndex ->
            val isBeforeStreak = dayIndex < READ_DAYS - STREAK_DAYS
            val readDayIndex = if (isBeforeStreak) dayIndex - DAYS_BEFORE_STREAK_GAP else dayIndex
            clock.pinnedTimestamp = planStart + readDayIndex * MILLIS_PER_DAY
            updateDayReadStatus(
                weekNumber = dayIndex / DAYS_PER_WEEK + 1,
                dayNumber = dayIndex % DAYS_PER_WEEK + 1,
                isRead = true,
                readingPlanType = ReadingPlanType.CHRONOLOGICAL,
            )
        }
        clock.pinnedTimestamp = null
    }

    private fun getLanguage(languageTag: String): Language = when {
        languageTag.startsWith("pt") -> Language.PORTUGUESE_BRAZIL
        languageTag.startsWith("es") -> Language.SPANISH
        else -> Language.ENGLISH
    }

    private companion object {
        const val DAYS_PER_WEEK = 7
        const val MILLIS_PER_DAY = 86_400_000L
        const val CURRENT_WEEK = 16
        const val DAYS_READ_THIS_WEEK = 3
        const val READ_DAYS = (CURRENT_WEEK - 1) * DAYS_PER_WEEK + DAYS_READ_THIS_WEEK
        const val STREAK_DAYS = 14
        const val DAYS_BEFORE_STREAK_GAP = 2
    }
}
