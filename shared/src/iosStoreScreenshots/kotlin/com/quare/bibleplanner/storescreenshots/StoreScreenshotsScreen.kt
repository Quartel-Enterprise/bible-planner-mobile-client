package com.quare.bibleplanner.storescreenshots

import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.model.route.DayNavRoute
import com.quare.bibleplanner.core.model.route.NavRoute

/*
 * Why: the screens of scripts/store-screenshots/screens.tsv, by the code the UI test launches them with. A tab needs
 * no route: the plan is the tab the app opens on, and the UI test taps the Books tab itself.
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

    // Why: Genesis 1-3, the passage a shopper recognises from a thumbnail, as in the Compose day shot.
    DAY(
        code = "day",
        route = DayNavRoute(
            dayNumber = 1,
            weekNumber = 1,
            readingPlanType = ReadingPlanType.BOOKS.name,
        ),
    ),
    ;

    companion object {
        fun fromCode(code: String?): StoreScreenshotsScreen =
            entries.firstOrNull { screen -> screen.code == code } ?: error("Unknown store screenshot screen: $code")
    }
}
