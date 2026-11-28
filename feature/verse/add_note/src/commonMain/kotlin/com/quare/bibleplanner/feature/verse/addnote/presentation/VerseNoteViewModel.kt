package com.quare.bibleplanner.feature.verse.addnote.presentation

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.books.domain.usecase.GetVersesShareContent
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.model.route.VerseNoteNavRoute
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.verseannotations.domain.usecase.DeleteVerseNote
import com.quare.bibleplanner.core.verseannotations.domain.usecase.GetVerseNote
import com.quare.bibleplanner.core.verseannotations.domain.usecase.SaveVerseNote
import com.quare.bibleplanner.feature.verse.addnote.presentation.model.VerseNoteUiEvent
import com.quare.bibleplanner.feature.verse.addnote.presentation.model.VerseNoteUiState
import com.quare.bibleplanner.ui.utils.presentation.TrackedViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class VerseNoteViewModel internal constructor(
    private val getVerseNote: GetVerseNote,
    private val saveVerseNote: SaveVerseNote,
    private val deleteVerseNote: DeleteVerseNote,
    private val getVersesShareContent: GetVersesShareContent,
    private val navigator: Navigator,
    route: VerseNoteNavRoute,
    trackEvent: TrackEvent,
) : TrackedViewModel<VerseNoteUiEvent>(trackEvent) {
    private val noteId = route.noteId
    private val chapter = ChapterRef(
        bibleVersionId = route.bibleVersionId,
        bookId = BookId.valueOf(route.bookId),
        chapterNumber = route.chapterNumber,
    )
    private val verseNumbers = route.verseNumbers

    // Why: a second save or delete tap before the write finishes would write twice and leave twice.
    private var writeJob: Job? = null

    // Why: a note that loads after the user started typing must not replace what they typed.
    private var isTextEdited = false

    val uiState: StateFlow<VerseNoteUiState>
        field = MutableStateFlow(
            VerseNoteUiState(
                bookId = chapter.bookId,
                chapterNumber = chapter.chapterNumber,
                verseNumbers = verseNumbers,
                quote = "",
                text = "",
                isSaveEnabled = false,
                isExisting = noteId != null,
                isDeleteConfirmationVisible = false,
            ),
        )

    val stateWatcher: FlowWatcher<VerseNoteUiState> by lazy { FlowWatcher(uiState, viewModelScope) }

    init {
        loadNote()
        loadQuote()
    }

    override fun handleEvent(event: VerseNoteUiEvent) {
        when (event) {
            is VerseNoteUiEvent.OnTextChange -> {
                isTextEdited = true
                uiState.update {
                    it.copy(
                        text = event.text,
                        isSaveEnabled = event.text.isNotBlank(),
                    )
                }
            }

            VerseNoteUiEvent.OnSaveClick -> saveNote()

            VerseNoteUiEvent.OnDeleteClick -> uiState.update { it.copy(isDeleteConfirmationVisible = true) }

            VerseNoteUiEvent.OnDeleteConfirm -> deleteNote()

            VerseNoteUiEvent.OnDeleteCancel -> uiState.update { it.copy(isDeleteConfirmationVisible = false) }

            // Why: a save or delete in flight leaves on its own; leaving now too would pop the screen below.
            VerseNoteUiEvent.OnDismiss -> if (writeJob?.isActive != true) navigator.navigateBack()
        }
    }

    private fun loadNote() {
        val existingNoteId = noteId ?: return
        viewModelScope.launch {
            val note = getVerseNote(existingNoteId) ?: return@launch
            if (isTextEdited) return@launch
            uiState.update {
                it.copy(
                    text = note.text,
                    isSaveEnabled = note.text.isNotBlank(),
                )
            }
        }
    }

    private fun loadQuote() {
        viewModelScope.launch {
            val shareContent = getVersesShareContent(
                bookId = chapter.bookId,
                chapterNumber = chapter.chapterNumber,
                verseNumbers = verseNumbers,
            ) ?: return@launch
            uiState.update { it.copy(quote = shareContent.text) }
        }
    }

    private fun saveNote() {
        if (writeJob?.isActive == true) return
        val text = uiState.value.text
        trackEvent(
            name = AnalyticsEventNames.VERSE_NOTE_SAVED,
            params = mapOf(
                AnalyticsParams.NOTE_LENGTH to text.length,
                AnalyticsParams.VERSE_COUNT to verseNumbers.size,
                AnalyticsParams.IS_EXISTING to (noteId != null),
            ),
        )
        writeJob = viewModelScope.launch {
            saveVerseNote(
                noteId = noteId,
                chapter = chapter,
                verseNumbers = verseNumbers,
                text = text,
            )
            navigator.navigateBack()
        }
    }

    private fun deleteNote() {
        val existingNoteId = noteId ?: return
        if (writeJob?.isActive == true) return
        uiState.update { it.copy(isDeleteConfirmationVisible = false) }
        trackEvent(
            name = AnalyticsEventNames.VERSE_NOTE_DELETED,
            params = mapOf(AnalyticsParams.VERSE_COUNT to verseNumbers.size),
        )
        writeJob = viewModelScope.launch {
            deleteVerseNote(existingNoteId)
            navigator.navigateBack()
        }
    }
}
