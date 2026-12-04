package com.quare.bibleplanner.feature.releasenotes.di

import com.quare.bibleplanner.feature.releasenotes.data.datasource.BundledReleaseNotesDataSource
import com.quare.bibleplanner.feature.releasenotes.data.datasource.ReleaseNotesRemoteDataSource
import com.quare.bibleplanner.feature.releasenotes.data.datasource.ResourceBundledReleaseNotesDataSource
import com.quare.bibleplanner.feature.releasenotes.data.datasource.SiteReleaseNotesRemoteDataSource
import com.quare.bibleplanner.feature.releasenotes.data.mapper.PlatformReleaseNotesMapper
import com.quare.bibleplanner.feature.releasenotes.data.mapper.ReleaseNotesLanguageMapper
import com.quare.bibleplanner.feature.releasenotes.data.mapper.SavedReleaseNotesMapper
import com.quare.bibleplanner.feature.releasenotes.data.parser.ReleaseNotesFeedParser
import com.quare.bibleplanner.feature.releasenotes.data.repository.ReleaseNotesRepositoryImpl
import com.quare.bibleplanner.feature.releasenotes.domain.repository.ReleaseNotesRepository
import com.quare.bibleplanner.feature.releasenotes.domain.usecase.ObserveReleaseNotes
import com.quare.bibleplanner.feature.releasenotes.domain.usecase.RefreshReleaseNotes
import com.quare.bibleplanner.feature.releasenotes.domain.usecase.impl.ObserveReleaseNotesUseCase
import com.quare.bibleplanner.feature.releasenotes.domain.usecase.impl.RefreshReleaseNotesUseCase
import com.quare.bibleplanner.feature.releasenotes.presentation.factory.ReleaseNotesUiStateFactory
import com.quare.bibleplanner.feature.releasenotes.presentation.viewmodel.ReleaseNotesViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module

val releaseNotesModule = module {
    factoryOf(::PlatformReleaseNotesMapper)
    factoryOf(::ReleaseNotesLanguageMapper)
    factoryOf(::SavedReleaseNotesMapper)
    factoryOf(::ReleaseNotesFeedParser)
    factoryOf(::SiteReleaseNotesRemoteDataSource).bind<ReleaseNotesRemoteDataSource>()
    factoryOf(::ResourceBundledReleaseNotesDataSource).bind<BundledReleaseNotesDataSource>()
    factoryOf(::ReleaseNotesRepositoryImpl).bind<ReleaseNotesRepository>()
    factoryOf(::ObserveReleaseNotesUseCase).bind<ObserveReleaseNotes>()
    factoryOf(::RefreshReleaseNotesUseCase).bind<RefreshReleaseNotes>()
    factoryOf(::ReleaseNotesUiStateFactory)
    viewModelOf(::ReleaseNotesViewModel)
}
