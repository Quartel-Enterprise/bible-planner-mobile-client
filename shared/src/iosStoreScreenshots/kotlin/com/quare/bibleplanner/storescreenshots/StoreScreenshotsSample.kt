package com.quare.bibleplanner.storescreenshots

import com.quare.bibleplanner.core.utils.locale.Language

/*
 * Why: the plan day every screen past the plan lands on, Genesis 1-3: the day, the reader's chapter, the study and the
 * chat's thread all show it, as the screen routes (StoreScreenshotsScreen) and the seed (StoreScreenshotsSeed) say.
 */
internal const val SAMPLE_WEEK = 1
internal const val SAMPLE_DAY = 1

// Why: the same mapping as AppleLanguageProvider and the SwiftUI screens, so the whole screen is in one language.
internal fun getSampleLanguage(languageTag: String): Language {
    val parts = languageTag.replace('_', '-').split('-')
    val region = parts.getOrNull(1)
    return when {
        parts.first() == "pt" && region == "BR" -> Language.PORTUGUESE_BRAZIL
        parts.first().startsWith("es") -> Language.SPANISH
        else -> Language.ENGLISH
    }
}
