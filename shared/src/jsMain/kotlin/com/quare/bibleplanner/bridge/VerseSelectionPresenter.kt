@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.feature.verse.selectionmenu.presentation.VerseSelectionViewModel
import com.quare.bibleplanner.feature.verse.selectionmenu.presentation.model.VerseSelectionUiAction
import com.quare.bibleplanner.feature.verse.selectionmenu.presentation.model.VerseSelectionUiEvent
import org.koin.mp.KoinPlatform

/*
 * Why: TypeScript can't use the ChapterRef, a HighlightColor or a Kotlin List, so the panel crosses as plain values.
 * bookId is the BookId name and verseNumbers the verses as the other UIs write them ("1-3, 5"); presets come in the
 * palette's order, each locked for a free user when it needs Pro; activeColorKey is the HighlightColor key every
 * selected verse shares, null when they differ or have none; customColorPicker is null while the picker is closed.
 */
class JsVerseSelectionState internal constructor(
    val bookId: String,
    val chapterNumber: Int,
    val verseNumbers: String,
    val presets: Array<JsHighlightPreset>,
    val customColors: Array<JsHighlightColor>,
    val activeColorKey: String?,
    val isSelectionSaved: Boolean,
    val hasNote: Boolean,
    val customColorPicker: JsCustomColorPicker?,
    val isProUser: Boolean,
)

// Why: key is the preset's HighlightColor key ("teal"), which the screen sends back.
class JsHighlightPreset internal constructor(
    val key: String,
    val isLocked: Boolean,
)

// Why: hue from 0 to 360 and lightness from 0 to 100, the color the picker mixes before it is applied.
class JsCustomColorPicker internal constructor(
    val hue: Int,
    val lightness: Int,
)

/*
 * Why: the JS analogue of NativeViewModels.createVerseSelection(): React reaches the selection panel's ViewModel through
 * this presenter, which maps its state to exported types and clears its ViewModelHolder on dispose(), which also clears
 * the selection, as leaving the panel does elsewhere. The ViewModel navigates through the shared back stack (the note
 * editor, sharing, the free notes warning, the custom color paywall and its removal), which NavigationPresenter draws.
 */
class VerseSelectionPresenter {
    private val holder = ViewModelHolder(VerseSelectionViewModel::class) {
        KoinPlatform.getKoin().get()
    }

    fun observeState(onChange: (JsVerseSelectionState) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { state -> onChange(state.toJs()) }
        return JsWatch(watch::cancel)
    }

    /*
     * Why: the web says the verses were copied once the browser's copy succeeds, so it doesn't watch NotifyCopied, which
     * the ViewModel sends right after this whether or not the copy works.
     */
    fun observeCopy(onCopy: (String) -> Unit): JsWatch {
        val watch = holder.viewModel.actionWatcher.observe { action ->
            if (action is VerseSelectionUiAction.CopyToClipboard) onCopy(action.text)
        }
        return JsWatch(watch::cancel)
    }

    fun handleClose() {
        send(VerseSelectionUiEvent.OnClearSelectionClick)
    }

    // Why: a key the app doesn't know (a stale render, a newer library) is ignored, here and below.
    fun handleColorClick(colorKey: String) {
        val color = HighlightColor.fromKey(colorKey) ?: return
        send(VerseSelectionUiEvent.OnHighlightColorClick(color))
    }

    fun handleLockedColorClick() {
        send(VerseSelectionUiEvent.OnLockedColorClick)
    }

    // Why: the removal the other UIs open with a long press, which the web opens from the color's context menu.
    fun handleCustomColorRemoveClick(colorKey: String) {
        val color = HighlightColor.fromKey(colorKey) as? HighlightColor.Custom ?: return
        send(VerseSelectionUiEvent.OnCustomColorLongClick(color))
    }

    fun handleCustomColorPickerOpen() {
        send(VerseSelectionUiEvent.OnCustomColorPickerOpen)
    }

    fun handleCustomColorChange(
        hue: Int,
        lightness: Int,
    ) {
        send(
            VerseSelectionUiEvent.OnCustomColorChange(
                hue = hue,
                lightness = lightness,
            ),
        )
    }

    fun handleCustomColorApply() {
        send(VerseSelectionUiEvent.OnCustomColorApplyClick)
    }

    fun handleCustomColorCancel() {
        send(VerseSelectionUiEvent.OnCustomColorCancelClick)
    }

    fun handleToggleSavedClick() {
        send(VerseSelectionUiEvent.OnToggleSavedClick)
    }

    fun handleNoteClick() {
        send(VerseSelectionUiEvent.OnNoteClick)
    }

    fun handleShareClick() {
        send(VerseSelectionUiEvent.OnShareClick)
    }

    fun handleCopyClick() {
        send(VerseSelectionUiEvent.OnCopyClick)
    }

    fun dispose() {
        holder.clear()
    }

    private fun send(event: VerseSelectionUiEvent) {
        holder.viewModel.onEvent(event)
    }
}
