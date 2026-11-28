package com.quare.bibleplanner.nativeui

/*
 * Why: the day, the reader and the chapter and day studies change with the shared root's width (LocalIsWideLayout):
 * the study panel opens beside the day or the reader, and the studies drop their top bar there. The SwiftUI screen
 * can't measure that from inside its pane, so Kotlin hands it over for the screen to send to its ViewModel where it
 * has a width event. It inherits NativeScreen's members too, so it can't be a fun interface; the ktlint rule only
 * counts its own.
 */
@Suppress("ktlint:quare:fun-interface-required")
interface NativeWideLayoutScreen : NativeScreen {
    fun onWideLayoutChange(isWide: Boolean)
}
