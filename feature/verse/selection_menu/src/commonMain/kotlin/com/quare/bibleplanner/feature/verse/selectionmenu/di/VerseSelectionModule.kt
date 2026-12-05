package com.quare.bibleplanner.feature.verse.selectionmenu.di

import com.quare.bibleplanner.feature.verse.selectionmenu.presentation.VerseSelectionViewModel
import com.quare.bibleplanner.feature.verse.selectionmenu.presentation.utils.CustomColorCodeEditor
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val verseSelectionModule = module {
    factoryOf(::CustomColorCodeEditor)
    viewModelOf(::VerseSelectionViewModel)
}
