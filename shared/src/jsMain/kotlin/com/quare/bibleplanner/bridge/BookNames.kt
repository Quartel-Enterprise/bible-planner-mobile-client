@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.books.presentation.mapper.BookGroupMapper
import com.quare.bibleplanner.core.books.presentation.model.BookTestament
import com.quare.bibleplanner.core.books.presentation.model.titleRes
import com.quare.bibleplanner.core.books.util.getBookNames
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.suspendRunCatching
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString

/*
 * Why: book names stay in the shared Compose resources until step 4 of the native UI migration gives them one native
 * home, so React reads them from there instead of a copy of the 66 names per language.
 * id is the BookId name ("GEN", "FIRST_SA"), as the presenters give it.
 */
class JsBookName internal constructor(
    val id: String,
    val name: String,
)

/*
 * Why: book group and testament titles stay in the shared Compose resources with the book names. key is the
 * JsBookGroup key ("pentateuch") among groups, and the testament key ("old", "new") among testaments.
 */
class JsBookTitle internal constructor(
    val key: String,
    val title: String,
)

class JsBookTitles internal constructor(
    val groups: Array<JsBookTitle>,
    val testaments: Array<JsBookTitle>,
)

/*
 * Why: a suspend function can't cross into TypeScript, so the names arrive through a callback, in the language
 * Compose resolves resources in. A failed read logs and delivers no names, so a screen falls back instead of
 * waiting forever; cancel() stops a read the screen no longer needs.
 */
fun loadBookNames(onLoaded: (Array<JsBookName>) -> Unit): JsWatch = loadOnce(
    what = "book names",
    read = {
        getBookNames()
            .map { (bookId, name) ->
                JsBookName(
                    id = bookId.name,
                    name = name,
                )
            }.toTypedArray()
    },
    fallback = { emptyArray() },
    onLoaded = onLoaded,
)

// Why: like loadBookNames, a failed read logs and delivers no titles, so the screen falls back to its own text.
fun loadBookTitles(onLoaded: (JsBookTitles) -> Unit): JsWatch = loadOnce(
    what = "book titles",
    read = {
        val bookGroupMapper = BookGroupMapper()
        JsBookTitles(
            groups = BookId.entries
                .map(bookGroupMapper::fromBookId)
                .distinct()
                .map { group ->
                    JsBookTitle(
                        key = group.toJsKey(),
                        title = getString(group.titleRes),
                    )
                }.toTypedArray(),
            testaments = BookTestament.entries
                .map { testament ->
                    JsBookTitle(
                        key = testament.toJsKey(),
                        title = getString(testament.titleRes),
                    )
                }.toTypedArray(),
        )
    },
    fallback = {
        JsBookTitles(
            groups = emptyArray(),
            testaments = emptyArray(),
        )
    },
    onLoaded = onLoaded,
)

private fun <T> loadOnce(
    what: String,
    read: suspend () -> T,
    fallback: () -> T,
    onLoaded: (T) -> Unit,
): JsWatch {
    val scope = MainScope()
    scope.launch {
        val loaded = suspendRunCatching { read() }
            .onFailure { exception ->
                console.error("Could not read the $what from the shared resources", exception)
            }.getOrElse { fallback() }
        onLoaded(loaded)
    }
    return JsWatch { scope.cancel() }
}
