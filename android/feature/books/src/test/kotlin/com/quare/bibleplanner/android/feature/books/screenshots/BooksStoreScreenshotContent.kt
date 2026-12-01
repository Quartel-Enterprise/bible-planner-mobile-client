package com.quare.bibleplanner.android.feature.books.screenshots

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.theme.ExpressiveTheme
import com.quare.bibleplanner.android.feature.books.BooksContent
import com.quare.bibleplanner.core.books.presentation.model.BookGroup
import com.quare.bibleplanner.core.books.util.toBookNameResource
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.theme.Theme
import com.quare.bibleplanner.feature.books.presentation.model.BookGroupPresentationModel
import com.quare.bibleplanner.feature.books.presentation.model.BookLayoutFormat
import com.quare.bibleplanner.feature.books.presentation.model.BookPresentationModel
import com.quare.bibleplanner.feature.books.presentation.model.BookTestamentFilter
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiState
import com.quare.bibleplanner.feature.books.presentation.utils.rememberBooksLazyGridStates
import com.quare.bibleplanner.ui.theme.AppTheme
import com.quare.bibleplanner.ui.theme.model.LocalTheme
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

// Why: the prefix is the listing's order, the same slot the shared screen's shot held (see docs/store-listing-screenshots.md).
internal const val BOOKS_SCREENSHOT = "05_books"

private val pentateuch = listOf(
    SampleBook(
        id = BookId.GEN,
        totalChapters = 50,
        chaptersRead = 50,
        isFavorite = true,
    ),
    SampleBook(
        id = BookId.EXO,
        totalChapters = 40,
        chaptersRead = 40,
        isFavorite = false,
    ),
    SampleBook(
        id = BookId.LEV,
        totalChapters = 27,
        chaptersRead = 18,
        isFavorite = false,
    ),
    SampleBook(
        id = BookId.NUM,
        totalChapters = 36,
        chaptersRead = 9,
        isFavorite = false,
    ),
    SampleBook(
        id = BookId.DEU,
        totalChapters = 34,
        chaptersRead = 0,
        isFavorite = false,
    ),
)
private val historicalBooks = listOf(
    SampleBook(
        id = BookId.JOS,
        totalChapters = 24,
        chaptersRead = 12,
        isFavorite = true,
    ),
    SampleBook(
        id = BookId.JDG,
        totalChapters = 21,
        chaptersRead = 0,
        isFavorite = false,
    ),
    SampleBook(
        id = BookId.RUT,
        totalChapters = 4,
        chaptersRead = 4,
        isFavorite = false,
    ),
)

private data class SampleBook(
    val id: BookId,
    val totalChapters: Int,
    val chaptersRead: Int,
    val isFavorite: Boolean,
)

/**
 * The native books tab as the Play listing shows it: dark, in the shared theme's colors like the app
 * root draws it, with no tab bar below it.
 */
@Composable
internal fun BooksStoreScreenshotContent() {
    CompositionLocalProvider(LocalTheme provides Theme.DARK) {
        AppTheme {
            ExpressiveTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    val state = rememberBooksUiState()
                    BooksContent(
                        state = state,
                        isScrolled = false,
                        lazyGridState = rememberBooksLazyGridStates().getCurrent(state),
                        transitionScopes = null,
                        hostedTabBarHeight = 0.dp,
                        onEvent = {},
                    )
                }
            }
        }
    }
}

@Composable
private fun rememberBooksUiState(): BooksUiState.Success {
    val pentateuchBooks = pentateuch.map { book -> book.toPresentationModel() }
    val historical = historicalBooks.map { book -> book.toPresentationModel() }
    return BooksUiState.Success(
        books = pentateuchBooks + historical,
        filteredBooks = pentateuchBooks + historical,
        selectedTestamentFilter = BookTestamentFilter.All,
        searchQuery = "",
        visibleGroups = listOf(
            BookGroupPresentationModel(
                group = BookGroup.Pentateuch,
                books = pentateuchBooks,
            ),
            BookGroupPresentationModel(
                group = BookGroup.HistoricalBooks,
                books = historical,
            ),
        ),
        filterOptions = emptyList(),
        shouldShowTestamentToggle = true,
        isFilterMenuVisible = false,
        isSortMenuVisible = false,
        isTestamentMenuVisible = false,
        sortOrder = null,
        layoutFormat = BookLayoutFormat.Grid,
    )
}

@Composable
private fun SampleBook.toPresentationModel(): BookPresentationModel {
    val progress = chaptersRead.toFloat() / totalChapters
    return BookPresentationModel(
        id = id,
        name = stringResource(id.toBookNameResource()),
        chapterProgressText = "$chaptersRead/$totalChapters",
        progress = progress,
        percentageText = "${(progress * 100).roundToInt()}%",
        isCompleted = chaptersRead == totalChapters,
        isFavorite = isFavorite,
    )
}
