package com.quare.bibleplanner.core.model.navigation

import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.model.route.ChapterStudyNavRoute
import com.quare.bibleplanner.core.model.route.DayNavRoute
import com.quare.bibleplanner.core.model.route.DayStudyNavRoute
import com.quare.bibleplanner.core.model.route.ReadNavRoute
import com.quare.bibleplanner.core.model.route.VerseSelectionNavRoute

/*
 * Why: a host that draws the back stack without Navigation 3's scenes (the SwiftUI root) lays the entries out as
 * RootAppNavDisplay's scene strategies do: pages pushed one over another, overlays (sheets and dialogs) over them,
 * a study beside its day or reader on wide windows, and the verse selection panel over (or beside) its reader. T is
 * whatever the host keeps per entry, so an entry pushed twice stays two entries.
 */
data class RootLayout<T : Any>(
    val pages: List<RootPage<T>>,
    val overlays: List<RootOverlay<T>>,
)

fun <T : Any> List<T>.toRootLayout(
    isWide: Boolean,
    routeOf: (T) -> NavKey,
    isOverlay: (NavKey) -> Boolean,
    hidesOverlaysBelow: (NavKey) -> Boolean,
): RootLayout<T> {
    val isOverlayAt = map { entry -> isOverlay(routeOf(entry)) }
    val topPageIndex = isOverlayAt.lastIndexOf(false)
    /*
     * Why: an overlay that isn't a native sheet (the listening player, which presents itself) hides the sheets below
     * it, as NativeSheetContent's isShownOnTop only lets native sheets stack.
     */
    val topHidingOverlayIndex = indices.lastOrNull { index ->
        isOverlayAt[index] && hidesOverlaysBelow(routeOf(get(index)))
    } ?: -1
    val lowestShownIndex = maxOf(topPageIndex + 1, topHidingOverlayIndex)
    val pages = mutableListOf<RootPage<T>>()
    val overlays = mutableListOf<RootOverlay<T>>()
    forEachIndexed { index, entry ->
        if (isOverlayAt[index]) {
            overlays += RootOverlay(
                entry = entry,
                isShown = index >= lowestShownIndex,
            )
        } else {
            // Why: as the scene strategies, which only pair an entry with the ones right below it.
            val isRightAboveLastPage = index > 0 && !isOverlayAt[index - 1]
            pages.addPageEntry(
                entry = entry,
                isWide = isWide,
                canJoinLastPage = isRightAboveLastPage,
                canJoinPageBelowLast = isRightAboveLastPage && index > 1 && !isOverlayAt[index - 2],
                routeOf = routeOf,
            )
        }
    }
    return RootLayout(
        pages = pages,
        overlays = overlays,
    )
}

private fun <T : Any> MutableList<RootPage<T>>.addPageEntry(
    entry: T,
    isWide: Boolean,
    canJoinLastPage: Boolean,
    canJoinPageBelowLast: Boolean,
    routeOf: (T) -> NavKey,
) {
    val route = routeOf(entry)
    val last = lastOrNull()?.takeIf { canJoinLastPage }
    val lastMain = last?.main?.let(routeOf)
    val besideLast = last?.takeIf { page -> isWide && page.detail == null && page.panel == null }
    val isStudyOfLast = (route is DayStudyNavRoute && lastMain is DayNavRoute) ||
        (route is ChapterStudyNavRoute && lastMain is ReadNavRoute)
    when {
        besideLast != null && isStudyOfLast -> this[lastIndex] = besideLast.copy(detail = entry)

        route is VerseSelectionNavRoute && canJoinLastPage && addSelectionPanel(
            panel = entry,
            canSkipStudy = canJoinPageBelowLast,
            routeOf = routeOf,
        ) -> Unit

        else -> add(
            RootPage(
                main = entry,
                detail = null,
                panel = null,
            ),
        )
    }
}

/*
 * Why: the panel belongs to the reader under it; a chapter study between them (left by a narrowed window) joins the
 * reader's page, hidden under the panel, as VerseSelectionSceneStrategy skips it to find the reader. That strategy
 * only looks at the two entries right below the panel, so an overlay between the study and the reader keeps them
 * apart.
 */
private fun <T : Any> MutableList<RootPage<T>>.addSelectionPanel(
    panel: T,
    canSkipStudy: Boolean,
    routeOf: (T) -> NavKey,
): Boolean {
    val last = lastOrNull() ?: return false
    if (last.panel != null) return false
    val lastMain = routeOf(last.main)
    if (lastMain is ReadNavRoute) {
        this[lastIndex] = last.copy(panel = panel)
        return true
    }
    val reader = getOrNull(lastIndex - 1)?.takeIf { canSkipStudy } ?: return false
    val isStudyOverReader = lastMain is ChapterStudyNavRoute &&
        last.detail == null &&
        routeOf(reader.main) is ReadNavRoute &&
        reader.detail == null &&
        reader.panel == null
    if (!isStudyOverReader) return false
    removeAt(lastIndex)
    this[lastIndex] = reader.copy(
        detail = last.main,
        panel = panel,
    )
    return true
}
