package com.quare.bibleplanner.e2e

import android.app.Application
import android.content.Context
import androidx.test.runner.AndroidJUnitRunner

/**
 * Starts the app under test with [E2eTestApplication] instead of MainApplication, which starts Koin itself: each
 * flow starts its own graph through E2eApp, with only the outside world faked.
 */
class E2eTestRunner : AndroidJUnitRunner() {
    override fun newApplication(
        classLoader: ClassLoader?,
        className: String?,
        context: Context?,
    ): Application = super.newApplication(classLoader, E2eTestApplication::class.java.name, context)
}
