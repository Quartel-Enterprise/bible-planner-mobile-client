package com.quare.bibleplanner.core.model.navigation

/*
 * Why: an overlay steps aside while a page, or an overlay that hides the ones below it, is above it, as
 * NativeSheetContent's isShownOnTop decides.
 */
data class RootOverlay<T : Any>(
    val entry: T,
    val isShown: Boolean,
)
