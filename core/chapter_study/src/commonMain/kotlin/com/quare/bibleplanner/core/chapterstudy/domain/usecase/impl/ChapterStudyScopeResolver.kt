package com.quare.bibleplanner.core.chapterstudy.domain.usecase.impl

import com.quare.bibleplanner.core.books.domain.repository.BibleRepository
import com.quare.bibleplanner.core.chapterstudy.domain.model.ChapterStudyTargetModel
import com.quare.bibleplanner.core.daystudy.domain.mapper.LanguageCodeMapper
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.provider.language.domain.usecase.GetAppLanguageFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first

internal class ChapterStudyScopeResolver(
    private val bibleRepository: BibleRepository,
    private val getAppLanguageFlow: GetAppLanguageFlow,
    private val languageCodeMapper: LanguageCodeMapper,
) {
    suspend fun resolve(target: ChapterStudyTargetModel): ChapterStudyScope = observe(target).first()

    fun observe(target: ChapterStudyTargetModel): Flow<ChapterStudyScope> = combine(
        bibleRepository.getSelectedVersionIdFlow(),
        getAppLanguageFlow(),
    ) { bibleVersionId, language ->
        ChapterStudyScope(
            chapter = ChapterRef(
                bibleVersionId = bibleVersionId,
                bookId = target.bookId,
                chapterNumber = target.chapterNumber,
            ),
            languageCode = languageCodeMapper.map(language),
        )
    }.distinctUntilChanged()
}
