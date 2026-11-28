package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.books.util.toVerseNumbersLabel
import com.quare.bibleplanner.core.chapterstudy.domain.model.ChapterStudyModel
import com.quare.bibleplanner.core.chapterstudy.domain.model.CrossReferenceModel
import com.quare.bibleplanner.core.chapterstudy.domain.model.KeyVerseModel
import com.quare.bibleplanner.core.chapterstudy.domain.model.OutlineSectionModel
import com.quare.bibleplanner.feature.chapterstudy.presentation.model.ChapterStudyContentUiState
import com.quare.bibleplanner.feature.chapterstudy.presentation.model.ChapterStudyHeroUiModel
import com.quare.bibleplanner.feature.chapterstudy.presentation.model.ChapterStudyUiState

/*
 * Why: the mapping of ChapterStudyPresenter lives in a file that isn't @JsExport, so its helpers stay out of the
 * library's exports (and their names can't clash there).
 */
internal fun ChapterStudyUiState.toJs(): JsChapterStudyState = JsChapterStudyState(
    bookId = bookId.name,
    chapterNumber = chapterNumber,
    content = when (content) {
        ChapterStudyContentUiState.Loading -> "loading"
        is ChapterStudyContentUiState.NotGenerated -> "not_generated"
        is ChapterStudyContentUiState.Generating -> "generating"
        is ChapterStudyContentUiState.Failed -> "failed"
        is ChapterStudyContentUiState.Loaded -> "loaded"
    },
    hero = (content as? ChapterStudyContentUiState.NotGenerated)?.let { notGenerated ->
        notGenerated.hero.toJs(isStarting = notGenerated.isStarting)
    },
    currentPhaseIndex = (content as? ChapterStudyContentUiState.Generating)?.currentPhaseIndex ?: 0,
    isOffline = (content as? ChapterStudyContentUiState.Failed)?.isOffline == true,
    study = (content as? ChapterStudyContentUiState.Loaded)?.let { loaded ->
        loaded.study.toJs(keyVerseText = loaded.keyVerseText)
    },
)

// Why: the same choices as ChapterStudyHeroContent, which the web draws from these keys.
private fun ChapterStudyHeroUiModel.toJs(isStarting: Boolean): JsStudyHero {
    val freeLeft = quota
        ?.takeUnless { it.isUnlocked }
        ?.remainingFree
        ?.takeIf { it > 0 }
    return JsStudyHero(
        isLocked = isLocked,
        badge = when {
            isPro || isLocked -> "pro"
            freeLeft != null -> "free"
            else -> null
        },
        freeLeft = freeLeft ?: 0,
        subtitle = when {
            isLocked -> "locked"
            isPro -> "generate_pro"
            else -> "generate"
        },
        freeLimit = quota?.freeLimit ?: 0,
        button = when {
            !isLocked -> "generate"
            isRewardedUnlockOffered -> "unlock"
            else -> "subscribe"
        },
        isStarting = isStarting,
    )
}

private fun ChapterStudyModel.toJs(keyVerseText: String?): JsChapterStudy = JsChapterStudy(
    summary = summary,
    context = context,
    outline = outline.map { section -> section.toJs() }.toTypedArray(),
    peopleAndPlaces = peopleAndPlaces.toTypedArray(),
    keyVerse = keyVerse?.toJs(keyVerseText),
    crossReferences = crossReferences.map { reference -> reference.toJs() }.toTypedArray(),
    reflectionQuestions = reflectionQuestions.toTypedArray(),
)

private fun OutlineSectionModel.toJs(): JsChapterStudyOutlineSection = JsChapterStudyOutlineSection(
    verses = toVersesLabel(startVerse, endVerse),
    title = title,
)

private fun KeyVerseModel.toJs(text: String?): JsChapterStudyKeyVerse = JsChapterStudyKeyVerse(
    verses = toVersesLabel(startVerse, endVerse),
    note = note,
    text = text,
)

private fun CrossReferenceModel.toJs(): JsChapterStudyCrossReference = JsChapterStudyCrossReference(
    bookId = bookId.name,
    chapterNumber = chapterNumber,
    verses = toVersesLabel(startVerse, endVerse),
)

private fun toVersesLabel(
    startVerse: Int,
    endVerse: Int,
): String = (startVerse..endVerse).toList().toVerseNumbersLabel()
