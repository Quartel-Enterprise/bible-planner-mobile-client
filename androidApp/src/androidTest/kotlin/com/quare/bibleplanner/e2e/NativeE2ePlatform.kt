package com.quare.bibleplanner.e2e

import com.quare.bibleplanner.di.androidAppModule
import com.quare.bibleplanner.e2e.harness.AndroidE2ePlatform
import com.quare.bibleplanner.e2e.harness.E2ePlatform

/** The app as MainApplication wires it, so MainActivity draws the native root rather than the shared AppRoot. */
internal val nativeE2ePlatform: E2ePlatform = AndroidE2ePlatform(appModules = listOf(androidAppModule))
