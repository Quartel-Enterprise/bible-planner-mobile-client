package com.quare.bibleplanner.nativeui

/*
 * Why: the chapter and day studies drop their top bar and sit beside the reader or the day when the shared root is
 * wide (LocalIsWideLayout), which the SwiftUI screen can't measure from inside its pane, so Kotlin hands it over for
 * the screen to send to its ViewModel where it has a width event. It inherits NativeScreen's members too, so it can't
 * be a fun interface; the ktlint rule only counts its own.
 */
@Suppress("ktlint:quare:fun-interface-required")
interface NativeStudyScreen : NativeScreen {
    fun onWideLayoutChange(isWide: Boolean)
}
