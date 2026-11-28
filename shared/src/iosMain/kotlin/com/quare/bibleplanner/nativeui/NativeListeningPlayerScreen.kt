package com.quare.bibleplanner.nativeui

/*
 * Why: the player is a native sheet the SwiftUI screen presents itself, so the sheet scene asks it to slide away
 * (and back, when the route is pushed again mid-exit) instead of animating a Compose sheet. It inherits
 * NativeScreen's members too, so it can't be a fun interface; the ktlint rule only counts its own.
 */
@Suppress("ktlint:quare:fun-interface-required")
interface NativeListeningPlayerScreen : NativeScreen {
    fun presentSheet()

    fun dismissSheet(onDismissed: () -> Unit)
}
