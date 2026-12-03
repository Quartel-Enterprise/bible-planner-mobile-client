@file:JsExport

package com.quare.bibleplanner.bridge

import kotlin.js.Promise

/*
 * Why: the twin of jsStoreScreenshots' startStoreScreenshots, which only a library built with
 * -Pbibleplanner.storeScreenshots=true has (scripts/readme-hero). Every other build, the deployed site's included,
 * gets this one, so the page's call refuses instead of seeding anything.
 */
@Suppress("UNUSED_PARAMETER")
fun startStoreScreenshots(
    languageTag: String,
    isDark: Boolean,
    screenCode: String?,
): Promise<Unit> = Promise.reject(
    IllegalStateException(
        "This build has no store screenshots seed: build it with -Pbibleplanner.storeScreenshots=true",
    ),
)
