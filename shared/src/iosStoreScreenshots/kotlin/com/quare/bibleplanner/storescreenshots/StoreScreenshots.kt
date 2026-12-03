package com.quare.bibleplanner.storescreenshots

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.quare.bibleplanner.core.datastore.createCommonDataStore
import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.provider.analytics.SilentAnalyticsService
import com.quare.bibleplanner.core.provider.analytics.domain.service.AnalyticsService
import com.quare.bibleplanner.core.provider.room.db.AppDatabase
import com.quare.bibleplanner.core.studyunlock.domain.usecase.GatherAdsConsentIfEnabled
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.MemorySessionManager
import io.github.jan.supabase.auth.SessionManager
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.functions.Functions
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.storage.Storage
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
 * asked for. Only a Debug Xcode build compiles this
 * file (-Pbibleplanner.storeScreenshots=true); every other framework gets the no-op twin in iosStoreScreenshotsOff.
 */
object StoreScreenshots {
    private const val DIRECTORY_NAME = "store-screenshots"
    private const val DATABASE_FILE_NAME = "store-screenshots.db"
    private const val SUPABASE_URL = "https://store-screenshots.supabase.co"
    private const val SUPABASE_KEY = "store-screenshots-anon-key"

    private var run: StoreScreenshotsRun? = null
    private val clock = StoreScreenshotsClock()

    // Why: before initializeKoinForIos, which reads the overrides createStoreScreenshotsModules returns.
    fun prepare(
        languageTag: String,
        isDark: Boolean,
        screenCode: String?,
    ) {
        run = StoreScreenshotsRun(
            languageTag = languageTag,
            isDark = isDark,
            screen = StoreScreenshotsScreen.fromCode(screenCode),
            directory = createFreshDirectory(),
        )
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
        return listOf(
            module {
                // Why: signed out on every launch, so a simulator signed in to a real account never syncs the seed.
                single<SessionManager> { MemorySessionManager() }
                single<SupabaseClient> {
                    createSupabaseClient(
                        supabaseUrl = SUPABASE_URL,
                        supabaseKey = SUPABASE_KEY,
                    ) {
                        httpEngine = StoreScreenshotsServer(getSampleLanguage(run.languageTag)).createEngine()
                        install(Auth) {
                            sessionManager = get()
                            enableLifecycleCallbacks = false
                        }
                        install(Storage)
                        install(Postgrest)
                        install(Functions)
                        install(Realtime)
                    }
                }
                single<RoomDatabase.Builder<AppDatabase>> {
                    Room
                        .databaseBuilder<AppDatabase>(name = "${run.directory}/$DATABASE_FILE_NAME")
                        .setDriver(BundledSQLiteDriver())
                }
                single<DataStore<Preferences>> {
                    createCommonDataStore { fileName -> "${run.directory}/$fileName" }
                }
                single<CurrentTimestampProvider> { clock }
                single<AnalyticsService> { SilentAnalyticsService }
                // Why: the ads consent form would cover the screen being captured.
                factory<GatherAdsConsentIfEnabled> { GatherAdsConsentIfEnabled {} }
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
