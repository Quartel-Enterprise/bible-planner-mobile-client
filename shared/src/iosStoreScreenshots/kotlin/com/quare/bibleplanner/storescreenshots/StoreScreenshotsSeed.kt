package com.quare.bibleplanner.storescreenshots

import com.quare.bibleplanner.core.books.domain.usecase.InitializeBibleVersionsUseCase
import com.quare.bibleplanner.core.books.domain.usecase.InitializeBooksIfNeededUseCase
import com.quare.bibleplanner.core.books.domain.usecase.SetSelectedVersion
import com.quare.bibleplanner.core.daystudy.domain.model.DayStudyGenerationEventModel
import com.quare.bibleplanner.core.daystudy.domain.usecase.GetDayPassagesForDayStudyUseCase
import com.quare.bibleplanner.core.daystudy.domain.usecase.GetDayStudyUseCase
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.model.theme.Theme
import com.quare.bibleplanner.core.plan.domain.repository.PlanRepository
import com.quare.bibleplanner.core.plan.domain.usecase.SetPlanStartTimeUseCase
import com.quare.bibleplanner.core.plan.domain.usecase.UpdateDayNotesUseCase
import com.quare.bibleplanner.core.plan.domain.usecase.UpdateDayReadStatusUseCase
import com.quare.bibleplanner.core.preferences.themeselection.domain.usecase.SetThemeOption
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.applanguage.domain.usecase.SetAppLanguage
import com.quare.bibleplanner.feature.bibleversion.domain.DownloadBibleUseCase
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import org.koin.core.Koin
import kotlin.time.Duration.Companion.days

/*
 * Why: the reading the Compose plan shot shows: the first 15 weeks and three days of the 16th read, today the 16th
 * week's fourth day. The streak message counts the consecutive dates read ending today, so the last 14 days were each
 * read a day after their own date, up to today, and the days before them on their own date, which leaves the one
 * day gap that starts the streak. The language's Bible version is selected, and what the screen shows of Genesis 1-3
 * comes from the fake server (StoreScreenshotsServer) through the app's own code: the reader's verses downloaded, the
 * study generated once, so it is cached and opens by itself. The chat's thread is stored (StoreScreenshotsChat).
 */
internal class StoreScreenshotsSeed(
    private val koin: Koin,
    private val clock: StoreScreenshotsClock,
) {
    suspend fun seed(run: StoreScreenshotsRun) {
        val language = getSampleLanguage(run.languageTag)
        val versionId = StoreScreenshotsBible.versionIdOf(language)
        koin.get<InitializeBooksIfNeededUseCase>()()
        koin.get<InitializeBibleVersionsUseCase>()()
        koin.get<SetAppLanguage>()(language)
        koin.get<SetSelectedVersion>()(versionId)
        koin.get<SetThemeOption>()(if (run.isDark) Theme.DARK else Theme.LIGHT)
        koin.get<PlanRepository>().setSelectedReadingPlan(ReadingPlanType.BOOKS)
        val today = clock.getDeviceTimestamp()
        val planStart = today - READ_DAYS.days.inWholeMilliseconds
        koin.get<SetPlanStartTimeUseCase>()(SetPlanStartTimeUseCase.Strategy.SpecificTime(planStart))
        markSampleDaysRead(planStart)
        koin.get<UpdateDayNotesUseCase>()(
            weekNumber = SAMPLE_WEEK,
            dayNumber = SAMPLE_DAY,
            readingPlanType = ReadingPlanType.BOOKS,
            notes = getSampleNote(language),
        )
        when (run.screen) {
            StoreScreenshotsScreen.READ -> koin.get<DownloadBibleUseCase>()(versionId).getOrThrow()

            StoreScreenshotsScreen.STUDY -> generateSampleStudy()

            // Why: the chat suggests the study's questions, as after the study's own "ask" button.
            StoreScreenshotsScreen.CHAT -> {
                generateSampleStudy()
                StoreScreenshotsChat(koin.get()).seed(
                    language = language,
                    now = today,
                )
            }

            StoreScreenshotsScreen.PLAN, StoreScreenshotsScreen.BOOKS, StoreScreenshotsScreen.DAY -> Unit
        }
    }

    private suspend fun generateSampleStudy() {
        val passages = koin
            .get<GetDayPassagesForDayStudyUseCase>()(
            weekNumber = SAMPLE_WEEK,
            dayNumber = SAMPLE_DAY,
            readingPlanType = ReadingPlanType.BOOKS,
        ).filterNotNull()
            .first()
        // Why: rewarded, as a study a free user unlocks; the cache it fills is the same for every user.
        koin
            .get<GetDayStudyUseCase>()(
            passages = passages,
            isRewarded = true,
        ).filterIsInstance<DayStudyGenerationEventModel.Completed>()
            .first()
    }

    private suspend fun markSampleDaysRead(planStart: Long) {
        val updateDayReadStatus = koin.get<UpdateDayReadStatusUseCase>()
        repeat(READ_DAYS) { dayIndex ->
            val isInStreak = dayIndex >= READ_DAYS - STREAK_DAYS
            val readDayOffset = if (isInStreak) dayIndex + 1 else dayIndex
            clock.pinnedTimestamp = planStart + readDayOffset.days.inWholeMilliseconds
            updateDayReadStatus(
                weekNumber = dayIndex / DAYS_PER_WEEK + 1,
                dayNumber = dayIndex % DAYS_PER_WEEK + 1,
                isRead = true,
                readingPlanType = ReadingPlanType.BOOKS,
            )
        }
        clock.pinnedTimestamp = null
    }

    // Why: the Compose day shot's note on Genesis 1-3, so the day shows what its notes field is for.
    private fun getSampleNote(language: Language): String = when (language) {
        Language.PORTUGUESE_BRAZIL ->
            "Seis dias de \"era bom\", e a primeira coisa chamada de não boa é estar sozinho. " +
                "Não era essa a ordem que eu esperava."

        Language.SPANISH ->
            "Seis días de \"era bueno\", y lo primero que se llama no bueno es estar solo. No " +
                "era ese el orden que yo esperaba."

        Language.ENGLISH ->
            "Six days of \"it is good\", and the first thing called not good is being alone. " +
                "That is not the order I expected."
    }

    private companion object {
        const val DAYS_PER_WEEK = 7
        const val CURRENT_WEEK = 16
        const val DAYS_READ_THIS_WEEK = 3
        const val READ_DAYS = (CURRENT_WEEK - 1) * DAYS_PER_WEEK + DAYS_READ_THIS_WEEK
        const val STREAK_DAYS = 14
    }
}
