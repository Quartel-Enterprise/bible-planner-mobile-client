package com.quare.bibleplanner.storescreenshots

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.quare.bibleplanner.core.datastore.createCommonDataStore
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.provider.room.db.AppDatabase
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.mp.KoinPlatform
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory

/*
 * Why: the App Store captures (docs/store-listing-screenshots.md) launch a Debug build with the -StoreScreenshots*
 * arguments. Every launch then runs on a database and a DataStore of its own, made fresh, and on a fake Supabase
 * (StoreScreenshotsServer), seeded with the sample reading before the first screen reads it, and opens the screen
 * asked for. The iOS app's launches come from a UI test, the Mac app's from capture-mac.sh. Only a Debug Xcode build
 * compiles this file (-Pbibleplanner.storeScreenshots=true); every other framework gets the no-op twin in
 * appleStoreScreenshotsOff.
 */
object StoreScreenshots {
    private const val DIRECTORY_NAME = "store-screenshots"
    private const val DATABASE_FILE_NAME = "store-screenshots.db"

    private var run: StoreScreenshotsRun? = null
    private var directory: String? = null
    private val clock = StoreScreenshotsClock()

    /*
     * Why: before initializeKoinForIos or initializeKoinForMacos, which read the overrides createStoreScreenshotsModules
     * returns.
     */
    fun prepare(
        languageTag: String,
        isDark: Boolean,
        screenCode: String?,
    ) {
        run = StoreScreenshotsRun(
            languageTag = languageTag,
            isDark = isDark,
            screen = StoreScreenshotsScreen.fromCode(screenCode),
        )
        directory = createFreshDirectory()
    }

    // Why: blocks the launch until the reading is there, off the main thread, so no seed step waits on it.
    fun seedAndOpen() {
        val run = run ?: return
        val koin = KoinPlatform.getKoin()
        runBlocking(Dispatchers.Default) {
            StoreScreenshotsSeed(
                koin = koin,
                clock = clock,
            ).seed(run)
        }
        run.screen.route?.let(koin.get<Navigator>()::navigate)
    }

    internal fun createModules(): List<Module> {
        val run = run ?: return emptyList()
        val directory = directory ?: return emptyList()
        return listOf(
            createStoreScreenshotsModule(
                run = run,
                clock = clock,
            ),
            module {
                single<RoomDatabase.Builder<AppDatabase>> {
                    Room
                        .databaseBuilder<AppDatabase>(name = "$directory/$DATABASE_FILE_NAME")
                        .setDriver(BundledSQLiteDriver())
                }
                single<DataStore<Preferences>> {
                    createCommonDataStore { fileName -> "$directory/$fileName" }
                }
            },
        )
    }

    @OptIn(ExperimentalForeignApi::class)
    private fun createFreshDirectory(): String {
        val directory = NSTemporaryDirectory() + DIRECTORY_NAME
        val fileManager = NSFileManager.defaultManager
        fileManager.removeItemAtPath(
            path = directory,
            error = null,
        )
        fileManager.createDirectoryAtPath(
            path = directory,
            withIntermediateDirectories = true,
            attributes = null,
            error = null,
        )
        return directory
    }
}

internal fun createStoreScreenshotsModules(): List<Module> = StoreScreenshots.createModules()
