@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.books.util.toVerseNumbersLabel
import com.quare.bibleplanner.core.model.route.VerseNoteNavRoute
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.verse.addnote.presentation.VerseNoteViewModel
import com.quare.bibleplanner.feature.verse.addnote.presentation.model.VerseNoteUiEvent
import org.koin.core.parameter.parametersOf
import org.koin.mp.KoinPlatform

// Why: the note editor's arguments, which its presenter takes back, so TypeScript never builds the route.
class JsVerseNoteRoute internal constructor(
    internal val route: VerseNoteNavRoute,
)

/*
 * Why: TypeScript can't use the BookId or a Kotlin List, so the editor crosses as plain values. bookId is the BookId
 * name and verseNumbers the verses as the other UIs write them ("1-3, 5"); quote is the passage's text, empty until it
 * loads; text is the note, empty until a stored one loads, then what the user typed.
 */
class JsVerseNoteState internal constructor(
    val bookId: String,
    val chapterNumber: Int,
    val verseNumbers: String,
    val quote: String,
    val text: String,
    val isSaveEnabled: Boolean,
    val isExisting: Boolean,
    val isDeleteConfirmationVisible: Boolean,
)

/*
 * Why: the JS analogue of NativeViewModels.createVerseNote(route), a dialog route over the reader or the annotations.
 * The ViewModel saves or deletes the note and pops the dialog from the shared back stack, or only pops it on dismiss.
 */
class VerseNotePresenter(
    route: JsVerseNoteRoute,
) {
    private val holder = ViewModelHolder(VerseNoteViewModel::class) {
        KoinPlatform.getKoin().get { parametersOf(route.route) }
    }

    fun observeState(onChange: (JsVerseNoteState) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { state ->
            onChange(
                JsVerseNoteState(
                    bookId = state.bookId.name,
                    chapterNumber = state.chapterNumber,
                    verseNumbers = state.verseNumbers.toVerseNumbersLabel(),
                    quote = state.quote,
                    text = state.text,
                    isSaveEnabled = state.isSaveEnabled,
                    isExisting = state.isExisting,
                    isDeleteConfirmationVisible = state.isDeleteConfirmationVisible,
                ),
            )
        }
        return JsWatch(watch::cancel)
    }

    fun handleTextChange(text: String) {
        send(VerseNoteUiEvent.OnTextChange(text))
    }

    fun handleSaveClick() {
        send(VerseNoteUiEvent.OnSaveClick)
    }

    fun handleDeleteClick() {
        send(VerseNoteUiEvent.OnDeleteClick)
    }

    fun handleDeleteConfirm() {
        send(VerseNoteUiEvent.OnDeleteConfirm)
    }

    fun handleDeleteCancel() {
        send(VerseNoteUiEvent.OnDeleteCancel)
    }

    fun handleDismiss() {
        send(VerseNoteUiEvent.OnDismiss)
    }

    fun dispose() {
        holder.clear()
    }

    private fun send(event: VerseNoteUiEvent) {
        holder.viewModel.onEvent(event)
    }
}
