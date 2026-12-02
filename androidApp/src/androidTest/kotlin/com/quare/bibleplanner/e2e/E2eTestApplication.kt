package com.quare.bibleplanner.e2e

import android.app.Application
import androidx.work.Configuration
import com.google.firebase.crashlytics.FirebaseCrashlytics

/**
 * MainApplication without what it starts on create (Koin, RevenueCat): E2eApp starts Koin per flow.
 * It still provides WorkManager's configuration, since the app's manifest removes WorkManager's automatic
 * initializer and leaves it to the Application. Firebase starts itself before this, from its content provider, so
 * Crashlytics' collection is turned off here, as MainApplication does on a debug build: the flows' graph binds a
 * no-op CrashReporter, and a local run with the real google-services.json would otherwise report its crashes.
 */
class E2eTestApplication :
    Application(),
    Configuration.Provider {
    override val workManagerConfiguration: Configuration = Configuration.Builder().build()

    override fun onCreate() {
        super.onCreate()
        FirebaseCrashlytics.getInstance().isCrashlyticsCollectionEnabled = false
    }
}
