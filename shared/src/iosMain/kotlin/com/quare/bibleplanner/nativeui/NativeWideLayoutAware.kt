package com.quare.bibleplanner.nativeui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.quare.bibleplanner.ui.utils.LocalIsWideLayout

/*
 * Why: whether a screen lays out wide (the study panel beside the day or reader, the studies without their top bar,
 * the reader's focused verse option) is decided by the shared root's width (LocalIsWideLayout), which a SwiftUI
 * screen can't measure from inside its pane or sheet, so Kotlin hands it over.
 */
fun interface NativeWideLayoutAware {
    fun onWideLayoutChange(isWide: Boolean)
}

@Composable
internal fun WideLayoutEffect(screen: NativeWideLayoutAware) {
    val isWide = LocalIsWideLayout.current
    LaunchedEffect(screen, isWide) {
        screen.onWideLayoutChange(isWide)
    }
}
