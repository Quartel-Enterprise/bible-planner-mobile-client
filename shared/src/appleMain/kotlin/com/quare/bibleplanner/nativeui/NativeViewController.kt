package com.quare.bibleplanner.nativeui

/*
 * Why: the SwiftUI screens are hosted in UIKit on iOS and in AppKit on macOS, so the screen bridges name the platform's
 * view controller through this, and Swift sees UIViewController or NSViewController in each framework's header.
 */
expect open class NativeViewController
