package com.quare.bibleplanner.core.model.navigation

/*
 * Why: one page of the stack. detail is the study beside main on wide windows, and panel the verse selection over
 * the reader's bottom on narrow windows or beside it on wide ones, where it takes the study's place, as
 * VerseSelectionScene does; a study the panel covers stays on the page, hidden, until the selection ends.
 */
data class RootPage<T : Any>(
    val main: T,
    val detail: T?,
    val panel: T?,
)
