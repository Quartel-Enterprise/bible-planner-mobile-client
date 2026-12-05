package com.quare.bibleplanner.feature.read.presentation.listening.model

import com.quare.bibleplanner.core.chapterlistening.domain.model.ReaderSidePanel
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.core.presentation.UiEvent
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics

sealed interface ReadListeningUiEvent : UiEvent {
    data class OnListenClick(
        val chapter: ChapterLocationModel,
        val source: ListeningEntrySource,
    ) : ReadListeningUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            setOf(
                AnalyticsEventNames.CHAPTER_LISTENING_ENTRY_CLICKED,
                AnalyticsEventNames.CHAPTER_LISTENING_FREE_UNLOCKED,
            ),
        )
    }

    data object OnMiniPlayerClick : ReadListeningUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.CHAPTER_LISTENING_PLAYER_OPENED,
            params = mapOf(AnalyticsParams.SOURCE to ListeningSurface.MINI_PLAYER.key),
        )
    }

    data object OnPlayPauseClick : ReadListeningUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.CHAPTER_LISTENING_CONTROL_CLICKED,
        )
    }

    data object OnNextVerseClick : ReadListeningUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.CHAPTER_LISTENING_CONTROL_CLICKED,
            params = mapOf(
                AnalyticsParams.CONTROL to ListeningControl.NEXT_VERSE.key,
                AnalyticsParams.SURFACE to ListeningSurface.MINI_PLAYER.key,
            ),
        )
    }

    data object OnCloseClick : ReadListeningUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.CHAPTER_LISTENING_STOPPED,
            params = mapOf(AnalyticsParams.SURFACE to ListeningSurface.MINI_PLAYER.key),
        )
    }

    data object OnUnavailableActionClick : ReadListeningUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            setOf(
                AnalyticsEventNames.CHAPTER_LISTENING_SIGN_IN_CLICKED,
                AnalyticsEventNames.CHAPTER_LISTENING_CONTROL_CLICKED,
            ),
        )
    }

    data object OnUnlockNextClick : ReadListeningUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            setOf(
                AnalyticsEventNames.CHAPTER_LISTENING_UNLOCK_CLICKED,
                AnalyticsEventNames.CHAPTER_LISTENING_FREE_UNLOCKED,
            ),
        )
    }

    data object OnFinishOfferDismissClick : ReadListeningUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.CHAPTER_LISTENING_FINISH_OFFER_DISMISSED,
            params = emptyMap(),
        )
    }

    data object OnBackToVerseClick : ReadListeningUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.CHAPTER_LISTENING_BACK_TO_VERSE_CLICKED,
            params = emptyMap(),
        )
    }

    data class OnSidePanelSelect(
        val panel: ReaderSidePanel,
    ) : ReadListeningUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.READER_SIDE_PANEL_SELECTED,
            params = mapOf(AnalyticsParams.PANEL to panel.key),
        )
    }

    /*
     * Why: the screen says whether a panel sits beside the reader, so listening turns it instead of opening the sheet.
     * Every new ViewModel starts without a panel, so a screen sends this when it first appears as well as on each change.
     */
    data class OnSidePanelAvailabilityChange(
        val isAvailable: Boolean,
    ) : ReadListeningUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.NotTracked
    }
}
