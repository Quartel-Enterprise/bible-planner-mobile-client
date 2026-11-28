@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationItemUiModel
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationPeriod
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationTypeFilter
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationsContentUiModel
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationsUiAction
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationsUiEvent
import com.quare.bibleplanner.feature.verse.annotations.presentation.viewmodel.AnnotationsViewModel
import org.koin.mp.KoinPlatform
import software.quare.loadable.valueOrNull

/*
 * Why: TypeScript can't use the Loadable content, the sealed group label, a HighlightColor, a LocalDate or the
 * enums, so the screen crosses as plain values. content is null while the annotations load; pendingRemoval is the
 * passage the removal dialog asks about, null while it is closed.
 */
class JsAnnotationsState internal constructor(
    val content: JsAnnotationsContent?,
    val searchQuery: String,
    val isCustomRangePickerOpen: Boolean,
    val pendingRemoval: JsAnnotationItem?,
)

/*
 * Why: selectedPeriod is "any", "today", "last_7_days", "last_30_days" or "custom"; customRangeStart, customRangeEnd
 * and today are ISO dates ("2026-01-31"), the range null until one is applied; selectedBookId is the BookId name,
 * which the names of loadBookNames() are keyed by, null for every book.
 */
class JsAnnotationsContent internal constructor(
    val totalCount: Int,
    val shownCount: Int,
    val typeFilters: Array<JsAnnotationTypeFilter>,
    val colorFilters: Array<JsAnnotationColorFilter>,
    val bookFilters: Array<JsAnnotationBookFilter>,
    val periodFilters: Array<JsAnnotationPeriodFilter>,
    val selectedBookId: String?,
    val selectedPeriod: String,
    val customRangeStart: String?,
    val customRangeEnd: String?,
    val today: String,
    val hasActiveFilters: Boolean,
    val groups: Array<JsAnnotationGroup>,
    val otherVersions: Array<JsAnnotationsOtherVersion>,
)

// Why: type is "all", "highlights", "saved" or "notes".
class JsAnnotationTypeFilter internal constructor(
    val type: String,
    val count: Int,
    val isSelected: Boolean,
)

class JsAnnotationColorFilter internal constructor(
    val color: JsHighlightColor,
    val count: Int,
    val isSelected: Boolean,
)

// Why: bookId is null for the "all books" option.
class JsAnnotationBookFilter internal constructor(
    val bookId: String?,
    val count: Int,
    val isSelected: Boolean,
)

class JsAnnotationPeriodFilter internal constructor(
    val period: String,
    val count: Int,
    val isSelected: Boolean,
)

/*
 * Why: key is the color's stored key, which the screen sends back; preset is a preset's key ("teal"), null for a
 * custom color, which has its hue (0 to 360) and lightness (0 to 100) instead.
 */
class JsHighlightColor internal constructor(
    val key: String,
    val preset: String?,
    val hue: Int?,
    val lightness: Int?,
)

/*
 * Why: label is "today", "yesterday" or "month"; a month group has its month (1 to 12) and its year, null for a month
 * of the current year.
 */
class JsAnnotationGroup internal constructor(
    val label: String,
    val month: Int?,
    val year: Int?,
    val items: Array<JsAnnotationItem>,
)

/*
 * Why: key tells passages apart and is what the screen sends an item's events by; bookId is the BookId name and
 * verseNumbers the verses as the other UIs write them ("16-17, 19"); note is the note's text, null without one.
 */
class JsAnnotationItem internal constructor(
    val key: String,
    val bookId: String,
    val chapterNumber: Int,
    val verseNumbers: String,
    val text: String,
    val versionAbbreviation: String,
    val highlightColor: JsHighlightColor?,
    val isSaved: Boolean,
    val note: String?,
)

class JsAnnotationsOtherVersion internal constructor(
    val bibleVersionId: String,
    val versionAbbreviation: String,
    val count: Int,
)

/*
 * Why: the JS analogue of NativeViewModels' create functions for the annotations route: React reaches the
 * AnnotationsViewModel through this presenter, which maps its state to exported types and clears its ViewModelHolder
 * on dispose(). The ViewModel navigates through the shared back stack (the reader, the note editor, sharing, the free
 * notes warning), which NavigationPresenter draws. The web keeps its search field always visible, as the wide layout
 * of the other UIs does, so it never sends the search's open and close events.
 */
class AnnotationsPresenter {
    private val holder = ViewModelHolder(AnnotationsViewModel::class) {
        KoinPlatform.getKoin().get()
    }

    private val loadedContent: AnnotationsContentUiModel?
        get() = holder.viewModel.uiState.value.content
            .valueOrNull()

    fun observeState(onChange: (JsAnnotationsState) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { state -> onChange(state.toJs()) }
        return JsWatch(watch::cancel)
    }

    // Why: the other UIs say "Removed from your annotations" in the app's snackbar once a passage is removed.
    fun observeAnnotationRemoved(onRemoved: () -> Unit): JsWatch {
        val watch = holder.viewModel.actionWatcher.observe { action ->
            when (action) {
                AnnotationsUiAction.NotifyAnnotationRemoved -> onRemoved()
            }
        }
        return JsWatch(watch::cancel)
    }

    fun handleBackClick() {
        send(AnnotationsUiEvent.OnBackClick)
    }

    fun handleSearchQueryChange(query: String) {
        send(AnnotationsUiEvent.OnSearchQueryChange(query))
    }

    fun handleSearchClear() {
        send(AnnotationsUiEvent.OnSearchClearClick)
    }

    // Why: a key the app doesn't know (a stale render, a newer library) is ignored, here and below.
    fun handleTypeFilterClick(type: String) {
        val filter = AnnotationTypeFilter.entries.find { it.toJsKey() == type } ?: return
        send(AnnotationsUiEvent.OnTypeFilterClick(filter))
    }

    fun handleColorFilterClick(colorKey: String) {
        val color = HighlightColor.fromKey(colorKey) ?: return
        send(AnnotationsUiEvent.OnColorFilterClick(color))
    }

    // Why: the web's menus open and close themselves; these report it, as Android's dropdowns do.
    fun handleBookMenuOpen() {
        send(AnnotationsUiEvent.OnBookFilterClick)
    }

    fun handlePeriodMenuOpen() {
        send(AnnotationsUiEvent.OnPeriodFilterClick)
    }

    fun handleFilterMenuDismiss() {
        send(AnnotationsUiEvent.OnFilterMenuDismiss)
    }

    // Why: null picks every book.
    fun handleBookSelect(bookId: String?) {
        val book = bookId?.let { id -> BookId.entries.find { it.name == id } ?: return }
        send(AnnotationsUiEvent.OnBookSelected(book))
    }

    fun handlePeriodSelect(period: String) {
        val selected = AnnotationPeriod.entries.find { it.toJsKey() == period } ?: return
        send(AnnotationsUiEvent.OnPeriodSelected(selected))
    }

    /*
     * Why: start and end are ISO dates, end null for a single day. A malformed date, or one after today (which the
     * other UIs' pickers don't offer), changes nothing; the ViewModel orders the two ends.
     */
    fun handleCustomRangeApply(
        start: String,
        end: String?,
    ) {
        val today = loadedContent?.today ?: return
        val range = parseCustomRange(
            start = start,
            end = end,
            today = today,
        ) ?: return
        send(
            AnnotationsUiEvent.OnCustomRangeApply(
                startUtcMillis = range.first,
                endUtcMillis = range.second,
            ),
        )
    }

    fun handleCustomRangeDismiss() {
        send(AnnotationsUiEvent.OnCustomRangeDismiss)
    }

    fun handleClearFilters() {
        send(AnnotationsUiEvent.OnClearFiltersClick)
    }

    fun handleItemClick(itemKey: String) {
        val item = findItem(itemKey) ?: return
        send(AnnotationsUiEvent.OnItemClick(item))
    }

    fun handleItemMenuOpen(itemKey: String) {
        val item = findItem(itemKey) ?: return
        send(AnnotationsUiEvent.OnItemMenuClick(item))
    }

    fun handleItemMenuDismiss() {
        send(AnnotationsUiEvent.OnItemMenuDismiss)
    }

    fun handleOpenInChapterClick(itemKey: String) {
        sendMenuOption(itemKey, AnnotationsUiEvent::OnOpenInChapterClick)
    }

    fun handleNoteClick(itemKey: String) {
        sendMenuOption(itemKey, AnnotationsUiEvent::OnNoteClick)
    }

    fun handleShareClick(itemKey: String) {
        sendMenuOption(itemKey, AnnotationsUiEvent::OnShareClick)
    }

    fun handleRemoveClick(itemKey: String) {
        sendMenuOption(itemKey, AnnotationsUiEvent::OnRemoveClick)
    }

    // Why: removes the passage the dialog asks about, so the screen never names a passage the state no longer has.
    fun handleRemoveConfirm() {
        val item = holder.viewModel.uiState.value.pendingRemoval ?: return
        send(AnnotationsUiEvent.OnRemoveConfirm(item))
    }

    fun handleRemoveCancel() {
        send(AnnotationsUiEvent.OnRemoveCancel)
    }

    fun handleUseVersionClick(
        bibleVersionId: String,
        isEmptyState: Boolean,
    ) {
        send(
            AnnotationsUiEvent.OnUseVersionClick(
                bibleVersionId = bibleVersionId,
                isEmptyState = isEmptyState,
            ),
        )
    }

    fun dispose() {
        holder.clear()
    }

    /*
     * Why: the web doesn't report the close that follows a picked option, as that option closes the menu in the
     * ViewModel. An item that left the list meanwhile sends no option, so the menu is dismissed instead of left open.
     */
    private fun sendMenuOption(
        itemKey: String,
        option: (AnnotationItemUiModel) -> AnnotationsUiEvent,
    ) {
        val item = findItem(itemKey)
        send(if (item == null) AnnotationsUiEvent.OnItemMenuDismiss else option(item))
    }

    private fun findItem(itemKey: String): AnnotationItemUiModel? = loadedContent
        ?.groups
        ?.firstNotNullOfOrNull { group -> group.items.find { it.key == itemKey } }

    private fun send(event: AnnotationsUiEvent) {
        holder.viewModel.onEvent(event)
    }
}
