package com.quare.bibleplanner.e2e.harness

// Why: the shared flows bind no NativeAppRoot, so MainActivity draws the shared AppRoot.
internal actual val e2ePlatform: E2ePlatform = AndroidE2ePlatform()
