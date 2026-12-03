package com.quare.bibleplanner.storescreenshots

import org.koin.core.module.Module

/*
 * Why: the twin of appleStoreScreenshots' StoreScreenshots, which only a Debug Xcode build compiles
 * (-Pbibleplanner.storeScreenshots=true). Every other framework, a release's included, gets this one, so it carries
 * no seed and a stray call does nothing. See docs/store-listing-screenshots.md.
 */
object StoreScreenshots {
    @Suppress("UNUSED_PARAMETER")
    fun prepare(
        languageTag: String,
        isDark: Boolean,
        screenCode: String?,
    ) {
        // Why: a release build has no seed; the app starts as usual.
    }

    fun seedAndOpen() {
        // Why: a release build has no seed; the app starts as usual.
    }
}

internal fun createStoreScreenshotsModules(): List<Module> = emptyList()
