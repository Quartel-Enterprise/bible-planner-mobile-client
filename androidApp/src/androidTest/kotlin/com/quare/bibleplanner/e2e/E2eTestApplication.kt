package com.quare.bibleplanner.e2e

import android.app.Application
import androidx.work.Configuration

/**
 * MainApplication without what it starts on create (Koin, RevenueCat, Crashlytics): E2eApp starts Koin per flow.
 * It still provides WorkManager's configuration, since the app's manifest removes WorkManager's automatic
 * initializer and leaves it to the Application.
 */
class E2eTestApplication :
    Application(),
    Configuration.Provider {
    override val workManagerConfiguration: Configuration = Configuration.Builder().build()
}
