package com.quare.bibleplanner.core.navigation

import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey

/*
 * Why: an app whose native toolkit draws every route binds this instead of NativeEntryProvider, so the root
 * never builds the shared Compose entries and a route without a native screen fails instead of falling back
 * (docs/architecture/native-ui-migration.md). It is a binding rather than a RootAppNavDisplay parameter so a
 * graph without it, such as the shared end-to-end flows, keeps drawing the shared entries.
 */
fun interface RequiredNativeEntryProvider {
    fun entryFor(key: NavKey): NavEntry<NavKey>
}
