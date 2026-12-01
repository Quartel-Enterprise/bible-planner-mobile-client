package com.quare.bibleplanner.feature.notificationpermission.presentation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey

// Why: the macOS app draws every route in SwiftUI, so it never asks the Compose entries for this one.
actual fun EntryProviderScope<NavKey>.notificationPermission() {
}
