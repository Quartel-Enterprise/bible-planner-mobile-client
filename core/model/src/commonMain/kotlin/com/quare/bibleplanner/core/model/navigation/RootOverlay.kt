package com.quare.bibleplanner.core.model.navigation

// Why: an overlay steps aside while a page is above it, as NativeSheetContent's isShownOnTop decides.
data class RootOverlay<T : Any>(
    val entry: T,
    val isShown: Boolean,
)
