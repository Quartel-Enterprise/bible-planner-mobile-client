package com.quare.bibleplanner.ui.screenshots.testing

import androidx.compose.ui.graphics.Color

/**
 * The store listings' background behind every device frame: the logo's blue, dimmed to a depth the
 * app's own accents can still outshine. See docs/store-listing-screenshots.md.
 */
val StoreScreenshotBackground: Color = Color(0xFF141C3D)

/** Where a generator writes the README grid's shots, which updateReadmeScreenshots collects. */
const val README_SCREENSHOTS_SUBDIR = "readme"

/** The README is read in English, so its shots are rendered in this locale alone. */
const val README_SCREENSHOTS_LOCALE = "en-US"
