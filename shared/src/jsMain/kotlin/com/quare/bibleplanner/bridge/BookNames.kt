@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.books.util.getBookNames
import com.quare.bibleplanner.core.utils.suspendRunCatching
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/*
 * Why: book names stay in the shared Compose resources until step 4 of the native UI migration gives them one native
 * home, so React reads them from there, as the SwiftUI screens do, instead of a copy of the 66 names per language.
 * id is the BookId name ("GEN", "FIRST_SA"), as the presenters give it.
 */
class JsBookName internal constructor(
    val id: String,
    val name: String,
)

/*
 * Why: a suspend function can't cross into TypeScript, so the names arrive through a callback, in the language
 * Compose resolves resources in. A failed read logs and delivers no names, so a screen falls back instead of
 * waiting forever; cancel() stops a read the screen no longer needs.
 */
fun loadBookNames(onLoaded: (Array<JsBookName>) -> Unit): JsWatch {
    val scope = MainScope()
    scope.launch {
        val names = suspendRunCatching { getBookNames() }
            .onFailure { exception ->
                console.error("Could not read the book names from the shared resources", exception)
            }.getOrDefault(emptyMap())
        onLoaded(
            names
                .map { (bookId, name) ->
                    JsBookName(
                        id = bookId.name,
                        name = name,
                    )
                }.toTypedArray(),
        )
    }
    return JsWatch { scope.cancel() }
}
