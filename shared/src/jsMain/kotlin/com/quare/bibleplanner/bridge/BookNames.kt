@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.books.presentation.model.getBookGroupTitles
import com.quare.bibleplanner.core.books.presentation.model.getBookTestamentTitles
import com.quare.bibleplanner.core.books.presentation.model.key
import com.quare.bibleplanner.core.books.util.getBookNames
import com.quare.bibleplanner.core.utils.suspendRunCatching
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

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
        JsBookTitles(
            groups = getBookGroupTitles()
                .map { (group, title) ->
                    JsBookTitle(
                        key = group.key,
                        title = title,
                    )
                }.toTypedArray(),
            testaments = getBookTestamentTitles()
                .map { (testament, title) ->
                    JsBookTitle(
                        key = testament.toJsKey(),
                        title = title,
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

// Why: internal, so a presenter reading one resource (a synopsis, the PIX QR code) shares this read and fallback.
internal fun <T> loadOnce(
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
