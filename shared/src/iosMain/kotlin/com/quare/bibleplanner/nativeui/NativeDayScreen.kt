package com.quare.bibleplanner.nativeui

/*
 * Why: whether the study panel opens beside the day is decided by the shared root's width (LocalIsWideLayout), which
 * the SwiftUI screen can't measure from inside its pane, so Kotlin hands it over for the screen to send to its
 * ViewModel as DayUiEvent.OnWidthClassChanged. It inherits NativeScreen's members too, so it can't be a fun interface;
 * the ktlint rule only counts its own.
 */
@Suppress("ktlint:quare:fun-interface-required")
interface NativeDayScreen : NativeScreen {
    fun onWideLayoutChange(isWide: Boolean)
}
