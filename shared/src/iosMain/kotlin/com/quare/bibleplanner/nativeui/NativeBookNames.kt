package com.quare.bibleplanner.nativeui

import com.quare.bibleplanner.core.books.presentation.model.BookGroup
import com.quare.bibleplanner.core.books.presentation.model.getBookGroupTitles
import com.quare.bibleplanner.core.books.presentation.model.getBookTestamentTitles
import com.quare.bibleplanner.core.books.presentation.model.key
import com.quare.bibleplanner.core.books.presentation.model.titleRes
import com.quare.bibleplanner.core.books.util.getBookNames
import com.quare.bibleplanner.core.books.util.getReadingLabel
import com.quare.bibleplanner.core.books.util.toBookNameResource
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.feature.bookdetails.presentation.utils.toSynopsisResource
import org.jetbrains.compose.resources.getString

/*
 * Why: book names, book group titles and testament titles stay in the shared Compose resources until step 4 of the
 * native UI migration gives them one native home, so the SwiftUI screens load them from there, in the language
 * Compose uses: book names by BookId name, group titles by BookGroup.key and testament titles by BookTestament name.
 * Book synopses and the reading label of a day's passages (book names with their chapters) come from there too.
 */
object NativeBookNames {
    // Why: Swift calls these from the main actor; without @Throws a resource read failure would terminate the app.
    @Throws(Exception::class)
    suspend fun load(): Map<String, String> = getBookNames().mapKeys { (bookId, _) -> bookId.name }

    @Throws(Exception::class)
    suspend fun loadGroupTitles(): Map<String, String> = getBookGroupTitles().mapKeys { (group, _) ->
        getGroupKey(group)
    }

    @Throws(Exception::class)
    suspend fun loadTestamentTitles(): Map<String, String> = getBookTestamentTitles().mapKeys { (testament, _) ->
        testament.name
    }

    // Why: BookGroup is a sealed interface, which Swift sees as a protocol with no stable name to key by.
    fun getGroupKey(group: BookGroup): String = group.key

    // Why: a screen about one book reads only its name and group title instead of every book's.
    @Throws(Exception::class)
    suspend fun loadBookName(bookId: BookId): String = getString(bookId.toBookNameResource())

    @Throws(Exception::class)
    suspend fun loadGroupTitle(group: BookGroup): String = getString(group.titleRes)

    @Throws(Exception::class)
    suspend fun loadSynopsis(bookId: BookId): String = getString(bookId.toSynopsisResource())

    // Why: the label the study is generated with, as the Compose sheet builds it ("Genesis 1-3, Mark 1").
    @Throws(Exception::class)
    suspend fun loadReadingLabel(passages: List<PassageModel>): String = passages.getReadingLabel()
}
