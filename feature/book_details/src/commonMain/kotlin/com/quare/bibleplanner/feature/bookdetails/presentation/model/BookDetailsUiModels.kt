package com.quare.bibleplanner.feature.bookdetails.presentation.model

import com.quare.bibleplanner.core.books.presentation.model.BookGroup
import com.quare.bibleplanner.core.model.book.BookChapterModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.presentation.UiEvent
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics

sealed interface BookDetailsUiState {
    data object Loading : BookDetailsUiState

    data class Success(
        val id: BookId,
        val chapters: List<BookChapterModel>,
        val progress: Float,
        val readChaptersCount: Int,
        val totalChaptersCount: Int,
        // Why: every UI shows the same whole percentage, rounded down, so it is computed once here.
        val readPercentage: Int,
        val areAllChaptersRead: Boolean,
        val isFavorite: Boolean,
        val bookGroup: BookGroup,
        val isSynopsisExpanded: Boolean,
        /*
         * Why: unmarking a finished book throws its whole progress away, so the question to ask first is shared.
         * Android and the web draw it from here; iOS and macOS still ask by themselves, and desktop does not ask.
         */
        val isConfirmingUnmarkAll: Boolean,
    ) : BookDetailsUiState
}

sealed interface BookDetailsUiEvent : UiEvent {
    data object OnBackClick : BookDetailsUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.BOOK_DETAILS_BACK_CLICKED,
            params = emptyMap(),
        )
    }

    data object OnToggleFavorite : BookDetailsUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.BOOK_FAVORITE_TOGGLED,
        )
    }

    data object OnToggleSynopsisExpanded : BookDetailsUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.SYNOPSIS_TOGGLED,
        )
    }

    data object OnToggleAllChapters : BookDetailsUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            setOf(
                AnalyticsEventNames.BOOK_READ_TOGGLED,
                AnalyticsEventNames.BOOK_UNMARK_ALL_CONFIRMATION_SHOWN,
            ),
        )
    }

    data object OnMarkAllReadClick : BookDetailsUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.BOOK_READ_TOGGLED,
        )
    }

    data object OnUnmarkAllConfirm : BookDetailsUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.BOOK_READ_TOGGLED,
        )
    }

    data object OnUnmarkAllDismiss : BookDetailsUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.BOOK_UNMARK_ALL_CONFIRMATION_DISMISSED,
        )
    }

    data class OnChapterClick(
        val chapterNumber: Int,
    ) : BookDetailsUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.CHAPTER_CLICKED,
            params = mapOf(
                AnalyticsParams.CHAPTER_NUMBER to chapterNumber,
                AnalyticsParams.SOURCE to "book_details",
            ),
        )
    }
}
