@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.di.initializeKoinForWeb
import com.quare.bibleplanner.storescreenshots.StoreScreenshotsClock
import com.quare.bibleplanner.storescreenshots.StoreScreenshotsRun
import com.quare.bibleplanner.storescreenshots.StoreScreenshotsScreen
import com.quare.bibleplanner.storescreenshots.StoreScreenshotsSeed
import com.quare.bibleplanner.storescreenshots.createStoreScreenshotsModule
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.promise
import org.koin.mp.KoinPlatform
import kotlin.js.Promise

/*
 * Why: the README's opening image (scripts/readme-hero) photographs the web app seeded as the App Store captures seed
 * the Apple apps, in a browser profile of its own. The page calls this before startBiblePlanner, which then finds Koin
 * started: on the seed's fake Supabase and clock, with the sample reading in the language and theme asked for. Only a
 * library built with -Pbibleplanner.storeScreenshots=true has it; every other build has the twin in
 * jsStoreScreenshotsOff, which refuses.
 */
fun startStoreScreenshots(
    languageTag: String,
    isDark: Boolean,
    screenCode: String?,
): Promise<Unit> = MainScope().promise {
    // Why: initializeKoinForWeb ignores a second start, which would seed through the real Supabase and clock.
    check(KoinPlatform.getKoinOrNull() == null) { "Koin already started: startStoreScreenshots must run first" }
    val run = StoreScreenshotsRun(
        languageTag = languageTag,
        isDark = isDark,
        screen = StoreScreenshotsScreen.fromCode(screenCode),
    )
    val clock = StoreScreenshotsClock()
    initializeKoinForWeb(
        overrideModules = listOf(
            createStoreScreenshotsModule(
                run = run,
                clock = clock,
            ),
        ),
    )
    StoreScreenshotsSeed(
        koin = KoinPlatform.getKoin(),
        clock = clock,
    ).seed(run)
}
