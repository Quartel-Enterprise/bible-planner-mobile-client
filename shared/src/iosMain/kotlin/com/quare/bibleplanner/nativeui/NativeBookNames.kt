package com.quare.bibleplanner.nativeui

import com.quare.bibleplanner.core.books.presentation.model.BookGroup
import com.quare.bibleplanner.core.books.presentation.model.getBookGroupTitles
import com.quare.bibleplanner.core.books.presentation.model.getBookTestamentTitles
import com.quare.bibleplanner.core.books.presentation.model.key
import com.quare.bibleplanner.core.books.util.getBookNames

/*
 * Why: book names, book group titles and testament titles stay in the shared Compose resources until step 4 of the
 * native UI migration gives them one native home, so the SwiftUI screens load them from there, in the language
 * Compose uses: book names by BookId name, group titles by BookGroup.key and testament titles by BookTestament name.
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
}
