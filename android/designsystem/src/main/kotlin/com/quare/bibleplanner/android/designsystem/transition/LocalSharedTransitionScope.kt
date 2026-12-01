package com.quare.bibleplanner.android.designsystem.transition

import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.staticCompositionLocalOf

/*
 * Why: native screens come from a NativeEntryFactory that only gets the route, so they read the root nav display's
 * shared transition scope here to share elements with each other.
 */
val LocalSharedTransitionScope = staticCompositionLocalOf<SharedTransitionScope?> { null }
