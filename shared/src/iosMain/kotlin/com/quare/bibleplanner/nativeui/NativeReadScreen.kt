package com.quare.bibleplanner.nativeui

/*
 * Why: like the day, the reader opens the chapter study beside itself by the shared root's width (LocalIsWideLayout),
 * which the SwiftUI screen can't measure from inside its pane. The day completion banner stays a Compose overlay
 * (it has its own ViewModel), so its dismissal reaches the reader's ViewModel through the screen. It inherits
 * NativeScreen's members too, so it can't be a fun interface; the ktlint rule only counts its own.
 */
@Suppress("ktlint:quare:fun-interface-required")
interface NativeReadScreen : NativeScreen {
    fun onWideLayoutChange(isWide: Boolean)

    fun onDayCompletionBannerDismissed()
}
