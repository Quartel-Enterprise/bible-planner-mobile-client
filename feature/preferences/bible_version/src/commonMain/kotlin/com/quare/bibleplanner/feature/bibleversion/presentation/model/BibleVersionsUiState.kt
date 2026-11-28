package com.quare.bibleplanner.feature.bibleversion.presentation.model

import com.quare.bibleplanner.core.books.domain.model.BibleModel
import com.quare.bibleplanner.core.utils.locale.Language

sealed interface BibleVersionsUiState {
    data object Loading : BibleVersionsUiState

    data class Success(
        val data: Map<Language, List<BibleModel>>,
    ) : BibleVersionsUiState {
        // Why: a Map reaches Swift as a Dictionary, which loses the order the languages are listed in.
        val languages: List<Language> = data.keys.toList()
    }

    data object Error : BibleVersionsUiState
}
