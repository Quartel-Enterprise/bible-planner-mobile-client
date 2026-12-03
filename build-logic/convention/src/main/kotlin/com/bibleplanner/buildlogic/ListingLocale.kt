package com.bibleplanner.buildlogic

/** A listing language of scripts/store-screenshots/locales.tsv: its tag and the store locales it is staged under. */
data class ListingLocale(
    val tag: String,
    val playLocales: List<String>,
    val appStoreLocales: List<String>,
)
