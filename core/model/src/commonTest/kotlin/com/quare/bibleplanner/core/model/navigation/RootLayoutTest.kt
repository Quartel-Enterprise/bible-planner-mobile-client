package com.quare.bibleplanner.core.model.navigation

import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.model.route.ChapterListeningPlayerNavRoute
import com.quare.bibleplanner.core.model.route.ChapterStudyNavRoute
import com.quare.bibleplanner.core.model.route.DayNavRoute
import com.quare.bibleplanner.core.model.route.DayStudyNavRoute
import com.quare.bibleplanner.core.model.route.LogoutNavRoute
import com.quare.bibleplanner.core.model.route.MainNavRoute
import com.quare.bibleplanner.core.model.route.PaywallEntrySource
import com.quare.bibleplanner.core.model.route.PaywallNavRoute
import com.quare.bibleplanner.core.model.route.ReadNavRoute
import com.quare.bibleplanner.core.model.route.ThemeNavRoute
import com.quare.bibleplanner.core.model.route.VerseSelectionNavRoute
import kotlin.test.Test
import kotlin.test.assertEquals

internal class RootLayoutTest {
    private val hidingOverlayRoute: NavKey = ChapterListeningPlayerNavRoute
    private val overlayRoutes: Set<NavKey> = setOf(ThemeNavRoute, LogoutNavRoute, hidingOverlayRoute)

    private val main = Entry(route = MainNavRoute)
    private val day = Entry(
        route = DayNavRoute(
            dayNumber = 1,
            weekNumber = 1,
            readingPlanType = "BOOKS",
        ),
    )
    private val dayStudy = Entry(
        route = DayStudyNavRoute(
            dayNumber = 1,
            weekNumber = 1,
            readingPlanType = "BOOKS",
        ),
    )
    private val read = Entry(
        route = ReadNavRoute(
            bookId = "GEN",
            chapterNumber = 1,
            isChapterRead = false,
            isFromBookDetails = false,
            targetVerseNumbers = emptyList(),
        ),
    )
    private val chapterStudy = Entry(
        route = ChapterStudyNavRoute(
            bookId = "GEN",
            chapterNumber = 1,
            isCompanion = true,
        ),
    )
    private val verseSelection = Entry(route = VerseSelectionNavRoute)
    private val themeSheet = Entry(route = ThemeNavRoute)
    private val logoutDialog = Entry(route = LogoutNavRoute)
    private val listeningPlayer = Entry(route = ChapterListeningPlayerNavRoute)
    private val paywall = Entry(route = PaywallNavRoute(source = PaywallEntrySource.PROFILE_MENU))

    @Test
    fun `GIVEN an empty back stack WHEN laying it out THEN has no pages and no overlays`() {
        // Given
        val entries = emptyList<Entry>()

        // When
        val layout = entries.layout(isWide = false)

        // Then
        assertEquals(
            RootLayout(
                pages = emptyList(),
                overlays = emptyList(),
            ),
            layout,
        )
    }

    @Test
    fun `GIVEN only pages WHEN laying them out THEN keeps one page per entry in stack order`() {
        // Given
        val entries = listOf(main, day, read)

        // When
        val layout = entries.layout(isWide = false)

        // Then
        assertEquals(listOf(page(main), page(day), page(read)), layout.pages)
        assertEquals(emptyList(), layout.overlays)
    }

    @Test
    fun `GIVEN the same route pushed twice WHEN laying it out THEN keeps two distinct pages`() {
        // Given
        val secondRead = Entry(route = read.route)
        val entries = listOf(main, read, secondRead)

        // When
        val layout = entries.layout(isWide = false)

        // Then
        assertEquals(listOf(page(main), page(read), page(secondRead)), layout.pages)
    }

    @Test
    fun `GIVEN a sheet on top WHEN laying it out THEN shows the sheet over the pages`() {
        // Given
        val entries = listOf(main, themeSheet)

        // When
        val layout = entries.layout(isWide = false)

        // Then
        assertEquals(listOf(page(main)), layout.pages)
        assertEquals(
            listOf(
                RootOverlay(
                    entry = themeSheet,
                    isShown = true,
                ),
            ),
            layout.overlays,
        )
    }

    @Test
    fun `GIVEN a dialog over a sheet WHEN laying them out THEN shows both in stack order`() {
        // Given
        val entries = listOf(main, themeSheet, logoutDialog)

        // When
        val layout = entries.layout(isWide = false)

        // Then
        assertEquals(listOf(page(main)), layout.pages)
        assertEquals(
            listOf(
                RootOverlay(
                    entry = themeSheet,
                    isShown = true,
                ),
                RootOverlay(
                    entry = logoutDialog,
                    isShown = true,
                ),
            ),
            layout.overlays,
        )
    }

    @Test
    fun `GIVEN a page pushed over a sheet WHEN laying it out THEN hides the sheet and keeps both pages`() {
        // Given
        val entries = listOf(main, themeSheet, paywall)

        // When
        val layout = entries.layout(isWide = false)

        // Then
        assertEquals(listOf(page(main), page(paywall)), layout.pages)
        assertEquals(
            listOf(
                RootOverlay(
                    entry = themeSheet,
                    isShown = false,
                ),
            ),
            layout.overlays,
        )
    }

    @Test
    fun `GIVEN a page between two overlays WHEN laying them out THEN hides only the overlay below it`() {
        // Given
        val entries = listOf(main, themeSheet, paywall, logoutDialog)

        // When
        val layout = entries.layout(isWide = false)

        // Then
        assertEquals(listOf(page(main), page(paywall)), layout.pages)
        assertEquals(
            listOf(
                RootOverlay(
                    entry = themeSheet,
                    isShown = false,
                ),
                RootOverlay(
                    entry = logoutDialog,
                    isShown = true,
                ),
            ),
            layout.overlays,
        )
    }

    @Test
    fun `GIVEN a wide window and a day study over its day WHEN laying out THEN puts it beside the day`() {
        // Given
        val entries = listOf(main, day, dayStudy)

        // When
        val layout = entries.layout(isWide = true)

        // Then
        assertEquals(listOf(page(main), page(day, detail = dayStudy)), layout.pages)
    }

    @Test
    fun `GIVEN a narrow window and a day study over its day WHEN laying out THEN keeps it a page`() {
        // Given
        val entries = listOf(main, day, dayStudy)

        // When
        val layout = entries.layout(isWide = false)

        // Then
        assertEquals(listOf(page(main), page(day), page(dayStudy)), layout.pages)
    }

    @Test
    fun `GIVEN a wide window and a chapter study over its reader WHEN laying out THEN puts it beside the reader`() {
        // Given
        val entries = listOf(main, read, chapterStudy)

        // When
        val layout = entries.layout(isWide = true)

        // Then
        assertEquals(listOf(page(main), page(read, detail = chapterStudy)), layout.pages)
    }

    @Test
    fun `GIVEN a narrow window and a chapter study over its reader WHEN laying out THEN keeps it a page`() {
        // Given
        val entries = listOf(main, read, chapterStudy)

        // When
        val layout = entries.layout(isWide = false)

        // Then
        assertEquals(listOf(page(main), page(read), page(chapterStudy)), layout.pages)
    }

    @Test
    fun `GIVEN a wide window and a day study over a reader WHEN laying out THEN keeps it a page`() {
        // Given
        val entries = listOf(main, read, dayStudy)

        // When
        val layout = entries.layout(isWide = true)

        // Then
        assertEquals(listOf(page(main), page(read), page(dayStudy)), layout.pages)
    }

    @Test
    fun `GIVEN a wide window and a chapter study over a day WHEN laying out THEN keeps it a page`() {
        // Given
        val entries = listOf(main, day, chapterStudy)

        // When
        val layout = entries.layout(isWide = true)

        // Then
        assertEquals(listOf(page(main), page(day), page(chapterStudy)), layout.pages)
    }

    @Test
    fun `GIVEN a wide window and a second study over a day with a detail WHEN laying out THEN keeps it a page`() {
        // Given
        val secondDayStudy = Entry(route = dayStudy.route)
        val entries = listOf(main, day, dayStudy, secondDayStudy)

        // When
        val layout = entries.layout(isWide = true)

        // Then
        assertEquals(
            listOf(page(main), page(day, detail = dayStudy), page(secondDayStudy)),
            layout.pages,
        )
    }

    @Test
    fun `GIVEN a wide window and a chapter study over a reader with a panel WHEN laying out THEN keeps it a page`() {
        // Given
        val entries = listOf(main, read, verseSelection, chapterStudy)

        // When
        val layout = entries.layout(isWide = true)

        // Then
        assertEquals(
            listOf(page(main), page(read, panel = verseSelection), page(chapterStudy)),
            layout.pages,
        )
    }

    @Test
    fun `GIVEN a narrow window and a verse selection over its reader WHEN laying out THEN makes it the panel`() {
        // Given
        val entries = listOf(main, read, verseSelection)

        // When
        val layout = entries.layout(isWide = false)

        // Then
        assertEquals(listOf(page(main), page(read, panel = verseSelection)), layout.pages)
    }

    @Test
    fun `GIVEN a wide window and a verse selection over its reader WHEN laying out THEN makes it the panel`() {
        // Given
        val entries = listOf(main, read, verseSelection)

        // When
        val layout = entries.layout(isWide = true)

        // Then
        assertEquals(listOf(page(main), page(read, panel = verseSelection)), layout.pages)
    }

    @Test
    fun `GIVEN a wide window and a selection over a reader with its study WHEN laying out THEN adds the panel`() {
        // Given
        val entries = listOf(main, read, chapterStudy, verseSelection)

        // When
        val layout = entries.layout(isWide = true)

        // Then
        assertEquals(
            listOf(
                page(main),
                page(
                    read,
                    detail = chapterStudy,
                    panel = verseSelection,
                ),
            ),
            layout.pages,
        )
    }

    @Test
    fun `GIVEN a narrow window and a selection over a study above its reader WHEN laying out THEN merges them`() {
        // Given
        val entries = listOf(main, read, chapterStudy, verseSelection)

        // When
        val layout = entries.layout(isWide = false)

        // Then
        assertEquals(
            listOf(
                page(main),
                page(
                    read,
                    detail = chapterStudy,
                    panel = verseSelection,
                ),
            ),
            layout.pages,
        )
    }

    @Test
    fun `GIVEN a verse selection with no reader under it WHEN laying it out THEN keeps it as its own page`() {
        // Given
        val entries = listOf(main, verseSelection)

        // When
        val layout = entries.layout(isWide = false)

        // Then
        assertEquals(listOf(page(main), page(verseSelection)), layout.pages)
    }

    @Test
    fun `GIVEN a verse selection over a study with no reader under it WHEN laying out THEN keeps it a page`() {
        // Given
        val entries = listOf(main, chapterStudy, verseSelection)

        // When
        val layout = entries.layout(isWide = false)

        // Then
        assertEquals(listOf(page(main), page(chapterStudy), page(verseSelection)), layout.pages)
    }

    @Test
    fun `GIVEN a verse selection over a day study WHEN laying it out THEN keeps it as its own page`() {
        // Given
        val entries = listOf(main, day, dayStudy, verseSelection)

        // When
        val layout = entries.layout(isWide = false)

        // Then
        assertEquals(
            listOf(page(main), page(day), page(dayStudy), page(verseSelection)),
            layout.pages,
        )
    }

    @Test
    fun `GIVEN a second verse selection over a reader with a panel WHEN laying out THEN keeps it a page`() {
        // Given
        val secondSelection = Entry(route = verseSelection.route)
        val entries = listOf(main, read, verseSelection, secondSelection)

        // When
        val layout = entries.layout(isWide = false)

        // Then
        assertEquals(
            listOf(page(main), page(read, panel = verseSelection), page(secondSelection)),
            layout.pages,
        )
    }

    @Test
    fun `GIVEN a wide window and a sheet between a day and its study WHEN laying out THEN keeps the study a page`() {
        // Given
        val entries = listOf(main, day, themeSheet, dayStudy)

        // When
        val layout = entries.layout(isWide = true)

        // Then
        assertEquals(listOf(page(main), page(day), page(dayStudy)), layout.pages)
    }

    @Test
    fun `GIVEN a sheet between a reader and a verse selection WHEN laying out THEN keeps the selection a page`() {
        // Given
        val entries = listOf(main, read, themeSheet, verseSelection)

        // When
        val layout = entries.layout(isWide = false)

        // Then
        assertEquals(listOf(page(main), page(read), page(verseSelection)), layout.pages)
    }

    @Test
    fun `GIVEN a sheet between a reader and its study WHEN a verse selection opens THEN keeps the selection a page`() {
        // Given
        val entries = listOf(main, read, themeSheet, chapterStudy, verseSelection)

        // When
        val layout = entries.layout(isWide = false)

        // Then
        assertEquals(
            listOf(page(main), page(read), page(chapterStudy), page(verseSelection)),
            layout.pages,
        )
    }

    @Test
    fun `GIVEN a sheet under an overlay that hides the ones below WHEN laying out THEN hides only the sheet`() {
        // Given
        val entries = listOf(main, read, themeSheet, listeningPlayer)

        // When
        val layout = entries.layout(isWide = false)

        // Then
        assertEquals(
            listOf(
                RootOverlay(
                    entry = themeSheet,
                    isShown = false,
                ),
                RootOverlay(
                    entry = listeningPlayer,
                    isShown = true,
                ),
            ),
            layout.overlays,
        )
    }

    @Test
    fun `GIVEN a sheet over an overlay that hides the ones below WHEN laying out THEN shows both`() {
        // Given
        val entries = listOf(main, read, listeningPlayer, themeSheet)

        // When
        val layout = entries.layout(isWide = false)

        // Then
        assertEquals(
            listOf(
                RootOverlay(
                    entry = listeningPlayer,
                    isShown = true,
                ),
                RootOverlay(
                    entry = themeSheet,
                    isShown = true,
                ),
            ),
            layout.overlays,
        )
    }

    private fun List<Entry>.layout(isWide: Boolean): RootLayout<Entry> = toRootLayout(
        isWide = isWide,
        routeOf = Entry::route,
        isOverlay = { route -> route in overlayRoutes },
        hidesOverlaysBelow = { route -> route == hidingOverlayRoute },
    )

    private fun page(
        main: Entry,
        detail: Entry? = null,
        panel: Entry? = null,
    ): RootPage<Entry> = RootPage(
        main = main,
        detail = detail,
        panel = panel,
    )
}

// Why: identity equality, so an entry pushed twice with the same route stays a distinct entry.
private class Entry(
    val route: NavKey,
)
