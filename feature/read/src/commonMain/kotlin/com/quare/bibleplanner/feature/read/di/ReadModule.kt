package com.quare.bibleplanner.feature.read.di

import com.quare.bibleplanner.core.chapterlistening.domain.usecase.GetAdjacentListeningChapter
import com.quare.bibleplanner.feature.read.data.repository.ReaderSettingsRepositoryImpl
import com.quare.bibleplanner.feature.read.domain.repository.ReaderSettingsRepository
import com.quare.bibleplanner.feature.read.domain.usecase.GetNextChapter
import com.quare.bibleplanner.feature.read.domain.usecase.GetPreviousChapter
import com.quare.bibleplanner.feature.read.domain.usecase.GetReadNavigationSuggestionsModelUseCase
import com.quare.bibleplanner.feature.read.domain.usecase.ObserveReaderSettings
import com.quare.bibleplanner.feature.read.domain.usecase.ReadChapterUseCases
import com.quare.bibleplanner.feature.read.domain.usecase.ReadStudyUseCases
import com.quare.bibleplanner.feature.read.domain.usecase.SetReaderFocusAid
import com.quare.bibleplanner.feature.read.domain.usecase.SetReaderFont
import com.quare.bibleplanner.feature.read.domain.usecase.SetReaderFontSize
import com.quare.bibleplanner.feature.read.domain.usecase.SetReaderNoteIcon
import com.quare.bibleplanner.feature.read.domain.usecase.SetReaderRulerLines
import com.quare.bibleplanner.feature.read.domain.usecase.SetReaderVerticalReading
import com.quare.bibleplanner.feature.read.domain.usecase.impl.GetAdjacentListeningChapterUseCase
import com.quare.bibleplanner.feature.read.domain.usecase.impl.GetNextChapterUseCase
import com.quare.bibleplanner.feature.read.domain.usecase.impl.GetPreviousChapterUseCase
import com.quare.bibleplanner.feature.read.domain.usecase.impl.ObserveReaderSettingsUseCase
import com.quare.bibleplanner.feature.read.domain.usecase.impl.SetReaderFocusAidUseCase
import com.quare.bibleplanner.feature.read.domain.usecase.impl.SetReaderFontSizeUseCase
import com.quare.bibleplanner.feature.read.domain.usecase.impl.SetReaderFontUseCase
import com.quare.bibleplanner.feature.read.domain.usecase.impl.SetReaderNoteIconUseCase
import com.quare.bibleplanner.feature.read.domain.usecase.impl.SetReaderRulerLinesUseCase
import com.quare.bibleplanner.feature.read.domain.usecase.impl.SetReaderVerticalReadingUseCase
import com.quare.bibleplanner.feature.read.presentation.ReadViewModel
import com.quare.bibleplanner.feature.read.presentation.appearance.ReaderAppearanceViewModel
import com.quare.bibleplanner.feature.read.presentation.daycompletion.ReadDayCompletionFactory
import com.quare.bibleplanner.feature.read.presentation.deletecolor.DeleteHighlightColorViewModel
import com.quare.bibleplanner.feature.read.presentation.factory.ObserveReadData
import com.quare.bibleplanner.feature.read.presentation.factory.ReadDataPresentationModelFactory
import com.quare.bibleplanner.feature.read.presentation.listening.ChapterListeningGate
import com.quare.bibleplanner.feature.read.presentation.listening.ListeningFollowRequests
import com.quare.bibleplanner.feature.read.presentation.listening.ListeningPlaybackActions
import com.quare.bibleplanner.feature.read.presentation.listening.ReadListeningViewModel
import com.quare.bibleplanner.feature.read.presentation.listening.mapper.ListeningPlayerUiModelMapper
import com.quare.bibleplanner.feature.read.presentation.listening.player.ChapterListeningPlayerViewModel
import com.quare.bibleplanner.feature.read.presentation.mapper.ChapterVersesUiModelMapper
import com.quare.bibleplanner.feature.read.presentation.mapper.ReadUiStateMapper
import com.quare.bibleplanner.feature.read.presentation.moreoptions.ReadMoreOptionsHandler
import com.quare.bibleplanner.feature.read.presentation.study.ReadChapterStudyBadgeLoader
import com.quare.bibleplanner.feature.read.presentation.study.ReadChapterStudyOpener
import com.quare.bibleplanner.feature.read.presentation.vertical.ReadVerticalChaptersFactory
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module

val featureReadModule = module {
    singleOf(::ReaderSettingsRepositoryImpl).bind<ReaderSettingsRepository>()

    factoryOf(::ObserveReaderSettingsUseCase).bind<ObserveReaderSettings>()
    factoryOf(::SetReaderFontSizeUseCase).bind<SetReaderFontSize>()
    factoryOf(::SetReaderFontUseCase).bind<SetReaderFont>()
    factoryOf(::SetReaderFocusAidUseCase).bind<SetReaderFocusAid>()
    factoryOf(::SetReaderRulerLinesUseCase).bind<SetReaderRulerLines>()
    factoryOf(::GetNextChapterUseCase).bind<GetNextChapter>()
    factoryOf(::GetPreviousChapterUseCase).bind<GetPreviousChapter>()
    factoryOf(::SetReaderVerticalReadingUseCase).bind<SetReaderVerticalReading>()
    factoryOf(::SetReaderNoteIconUseCase).bind<SetReaderNoteIcon>()

    factoryOf(::GetReadNavigationSuggestionsModelUseCase)
    factoryOf(::ReadStudyUseCases)
    factoryOf(::ReadChapterUseCases)
    factoryOf(::ChapterVersesUiModelMapper)
    factoryOf(::ReadUiStateMapper)
    factoryOf(::ReadChapterStudyOpener)
    factoryOf(::ReadMoreOptionsHandler)
    factoryOf(::ReadChapterStudyBadgeLoader)
    factoryOf(::ReadVerticalChaptersFactory)
    factoryOf(::ReadDayCompletionFactory)
    factoryOf(::ReadDataPresentationModelFactory).bind<ObserveReadData>()
    factoryOf(::GetAdjacentListeningChapterUseCase).bind<GetAdjacentListeningChapter>()
    singleOf(::ListeningFollowRequests)
    factoryOf(::ChapterListeningGate)
    factoryOf(::ListeningPlaybackActions)
    factoryOf(::ListeningPlayerUiModelMapper)
    viewModelOf(::ReadViewModel)
    viewModelOf(::ReadListeningViewModel)
    viewModel { parameters ->
        ChapterListeningPlayerViewModel(
            // Why: only the panel beside the reader asks for the embedded player; every other caller passes nothing.
            isEmbedded = parameters.getOrNull<Boolean>() == true,
            controller = get(),
            gate = get(),
            playbackActions = get(),
            navigator = get(),
            playerUiModelMapper = get(),
            trackEvent = get(),
        )
    }
    viewModelOf(::ReaderAppearanceViewModel)
    viewModelOf(::DeleteHighlightColorViewModel)
}
