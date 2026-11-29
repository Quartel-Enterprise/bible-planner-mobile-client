package com.quare.bibleplanner.nativeui

import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.android.navigation.NativeEntryFactory
import com.quare.bibleplanner.core.navigation.RequiredNativeEntryProvider

// Why: every route and main tab has a native Android screen, so a key no factory draws is a missing module.
internal class AndroidNativeEntryProvider(
    private val factories: List<NativeEntryFactory>,
) : RequiredNativeEntryProvider {
    override fun entryFor(key: NavKey): NavEntry<NavKey> = checkNotNull(
        factories.firstNotNullOfOrNull { factory -> factory.entryFor(key) },
    ) { "No native Android entry for $key: its android/feature module must list a NativeEntryFactory for it" }
}
