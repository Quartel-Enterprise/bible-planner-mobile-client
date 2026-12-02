@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.model.font.ReaderFont
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.read.domain.model.ReaderFontSize
import com.quare.bibleplanner.feature.read.presentation.appearance.ReaderAppearanceUiEvent
import com.quare.bibleplanner.feature.read.presentation.appearance.ReaderAppearanceViewModel
import org.koin.mp.KoinPlatform

/*
 * Why: the reader's appearance as plain values. fontSize is in sp, which the web draws as CSS pixels, between
 * minFontSize and maxFontSize in fontSizeStep steps; font is the ReaderFont name ("LORA"), and fonts lists every one
 * in the order to show them. The web reader is always one column, so the options it doesn't draw (the reading ruler,
 * the focused verse of the wide layout) aren't offered.
 */
class JsReaderAppearance internal constructor(
    val fontSize: Double,
    val minFontSize: Double,
    val maxFontSize: Double,
    val fontSizeStep: Double,
    val font: String,
    val fonts: Array<String>,
    val isFontMenuExpanded: Boolean,
    val isNoteIconEnabled: Boolean,
    val isVerticalReadingEnabled: Boolean,
)

/*
 * Why: the reader's appearance sheet, a dialog route over the reader. React reaches its ViewModel through this
 * presenter, which clears its ViewModelHolder on dispose(); the settings it saves reach the reader through the shared
 * settings repository, and dismiss pops the sheet.
 */
class ReaderAppearancePresenter {
    private val holder = ViewModelHolder(ReaderAppearanceViewModel::class) { KoinPlatform.getKoin().get() }

    // Why: built once, so each state keeps the same array and the web's effects keyed on it don't rerun every time.
    private val fontNames = ReaderFont.entries.map { font -> font.name }.toTypedArray()

    fun observeState(onChange: (JsReaderAppearance) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { state ->
            val settings = state.settings
            onChange(
                JsReaderAppearance(
                    fontSize = settings.fontSizeSp.toDouble(),
                    minFontSize = ReaderFontSize.MIN.toDouble(),
                    maxFontSize = ReaderFontSize.MAX.toDouble(),
                    fontSizeStep = ReaderFontSize.STEP.toDouble(),
                    font = settings.font.name,
                    fonts = fontNames,
                    isFontMenuExpanded = state.isFontMenuExpanded,
                    isNoteIconEnabled = settings.isNoteIconEnabled,
                    isVerticalReadingEnabled = settings.isVerticalReadingEnabled,
                ),
            )
        }
        return JsWatch(watch::cancel)
    }

    // Why: sent while the slider moves; a size out of the range (a stale render) is ignored, here and below.
    fun handleFontSizeChange(fontSize: Double) {
        val size = fontSize.toReaderFontSize() ?: return
        send(ReaderAppearanceUiEvent.OnFontSizeChange(size))
    }

    // Why: sent once the slider is let go, with the size it was let go at.
    fun handleFontSizeChangeFinished(fontSize: Double) {
        val size = fontSize.toReaderFontSize() ?: return
        send(ReaderAppearanceUiEvent.OnFontSizeChangeFinished(size))
    }

    // Why: a name that is no ReaderFont is ignored.
    fun handleFontClick(font: String) {
        val readerFont = ReaderFont.entries.firstOrNull { entry -> entry.name == font } ?: return
        send(ReaderAppearanceUiEvent.OnFontClick(readerFont))
    }

    fun handleFontMenuToggle(isExpanded: Boolean) {
        send(ReaderAppearanceUiEvent.OnFontMenuToggle(isExpanded))
    }

    fun handleNoteIconChange(isEnabled: Boolean) {
        send(ReaderAppearanceUiEvent.OnNoteIconChange(isEnabled))
    }

    fun handleVerticalReadingChange(isEnabled: Boolean) {
        send(ReaderAppearanceUiEvent.OnVerticalReadingChange(isEnabled))
    }

    fun handleDismiss() {
        send(ReaderAppearanceUiEvent.OnDismiss)
    }

    fun dispose() {
        holder.clear()
    }

    private fun send(event: ReaderAppearanceUiEvent) {
        holder.viewModel.onEvent(event)
    }
}
