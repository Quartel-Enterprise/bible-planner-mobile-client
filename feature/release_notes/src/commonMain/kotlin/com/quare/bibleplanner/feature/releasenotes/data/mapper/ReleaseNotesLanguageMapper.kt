package com.quare.bibleplanner.feature.releasenotes.data.mapper

import com.quare.bibleplanner.core.utils.locale.Language

// Why: the name the feed and the bundled files give each language's notes.
internal class ReleaseNotesLanguageMapper {
    fun mapToCode(language: Language): String = when (language) {
        Language.ENGLISH -> ENGLISH_CODE
        Language.PORTUGUESE_BRAZIL -> "pt"
        Language.SPANISH -> "es"
    }

    companion object {
        const val ENGLISH_CODE = "en"
    }
}
