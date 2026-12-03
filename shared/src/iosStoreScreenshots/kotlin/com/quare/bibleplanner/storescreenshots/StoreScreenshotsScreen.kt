package com.quare.bibleplanner.storescreenshots

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.model.route.ChatEntrySource
import com.quare.bibleplanner.core.model.route.ChatNavRoute
import com.quare.bibleplanner.core.model.route.DayNavRoute
import com.quare.bibleplanner.core.model.route.DayStudyNavRoute
import com.quare.bibleplanner.core.model.route.NavRoute
import com.quare.bibleplanner.core.model.route.ReadNavRoute

/*
 * Why: the screens of scripts/store-screenshots/screens.tsv, by the code the UI test launches them with. A tab needs
 * no route: the plan is the tab the app opens on, and the UI test taps the Books tab itself. Every other screen is on
 * Genesis 1-3 (week 1, day 1 of the books plan), the passage a shopper recognises from a thumbnail.
 */
internal enum class StoreScreenshotsScreen(
    val code: String,
    val route: NavRoute?,
) {
    PLAN(
        code = "plan",
        route = null,
    ),
    BOOKS(
        code = "books",
        route = null,
    ),

    DAY(
        code = "day",
        route = DayNavRoute(
            dayNumber = SAMPLE_DAY,
            weekNumber = SAMPLE_WEEK,
            readingPlanType = ReadingPlanType.BOOKS.name,
        ),
    ),

    // Why: the chapter the seed serves the sample verses of (StoreScreenshotsBible).
    READ(
        code = "read",
        route = ReadNavRoute(
            bookId = BookId.GEN.name,
            chapterNumber = 1,
            isChapterRead = false,
            isFromBookDetails = false,
            targetVerseNumbers = emptyList(),
        ),
    ),

    // Why: the study the seed caches opens by itself; the UI test taps its context and questions tabs.
    STUDY(
        code = "study",
        route = DayStudyNavRoute(
            dayNumber = SAMPLE_DAY,
            weekNumber = SAMPLE_WEEK,
            readingPlanType = ReadingPlanType.BOOKS.name,
        ),
    ),

    // Why: the day's own thread, which the chat opens by itself, as from the study's questions.
    CHAT(
        code = "chat",
        route = ChatNavRoute(
            source = ChatEntrySource.DAY_STUDY_QUESTIONS,
            dayNumber = SAMPLE_DAY,
            weekNumber = SAMPLE_WEEK,
            readingPlanType = ReadingPlanType.BOOKS.name,
            bookId = null,
            chapterNumber = null,
        ),
    ),
    ;

    companion object {
        fun fromCode(code: String?): StoreScreenshotsScreen =
            entries.firstOrNull { screen -> screen.code == code } ?: error("Unknown store screenshot screen: $code")
    }
}
