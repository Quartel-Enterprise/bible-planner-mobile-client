package com.quare.bibleplanner.ui.screenshots.testing

/**
 * A Play device of the art (DEVICES in compose.mjs): its capture folder and the screen Robolectric draws. The screen is
 * the device's height less the status bar's [STATUS_BAR_HEIGHT_DP], which the capture adds back on top. [isWide] is
 * whether a screen that takes its layout as a flag gets the wide one, the app's two panes starting at 840 dp.
 */
enum class PlayArtDevice(
    val directory: String,
    val widthDp: Int,
    val heightDp: Int,
    val density: String,
    val isWide: Boolean,
) {
    PHONE(
        directory = "playphone",
        widthDp = 412,
        heightDp = 860,
        density = "xxhdpi",
        isWide = false,
    ),
    TABLET_7(
        directory = "playtablet7",
        widthDp = 600,
        heightDp = 928,
        density = "xhdpi",
        isWide = false,
    ),
    TABLET_10(
        directory = "playtablet10",
        widthDp = 800,
        heightDp = 1248,
        density = "xhdpi",
        isWide = true,
    ),
    ;

    /** Robolectric's qualifiers for the screen, upright. */
    val qualifiers: String
        get() = "w${widthDp}dp-h${heightDp}dp-port-$density"
}
