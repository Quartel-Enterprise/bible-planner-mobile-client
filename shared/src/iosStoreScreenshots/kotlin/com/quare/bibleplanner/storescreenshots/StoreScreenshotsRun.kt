package com.quare.bibleplanner.storescreenshots

internal data class StoreScreenshotsRun(
    val languageTag: String,
    val isDark: Boolean,
    val screen: StoreScreenshotsScreen,
    val directory: String,
)
