package com.quare.bibleplanner.e2e.harness

// Android draws the native root, whose flows are :androidApp's, and build-logic keeps every *UiTest
// off the host, so the flows never ask for this. It only lets commonTest compile for the host.
internal actual val e2ePlatform: E2ePlatform
    get() = error("The shared end-to-end flows run on the JVM; Android's run in :androidApp, on its native root")
