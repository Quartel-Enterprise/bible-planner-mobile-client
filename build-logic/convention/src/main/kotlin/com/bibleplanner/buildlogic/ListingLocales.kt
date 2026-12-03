package com.bibleplanner.buildlogic

import java.io.File

// scripts/store-screenshots/locales.tsv, the only list of the listing's languages. The Node scripts read it with
// scripts/store-screenshots/tables.mjs by the same header names; the iOS UI test (StoreScreenshotsUITests) reads its first
// three columns.
private const val TAG_COLUMN = "tag"
private const val PLAY_LOCALES_COLUMN = "playLocales"
private const val APP_STORE_LOCALES_COLUMN = "appStoreLocales"

/**
 * The rows of locales.tsv, read by the column names of its header (the last `#` line that holds a tab). Fails naming
 * the table on a missing column or a row with another number of fields, which is how spaces typed for a tab show.
 */
fun readListingLocales(table: File): List<ListingLocale> {
    val lines = table.readLines()
    val header = checkNotNull(lines.lastOrNull { line -> line.startsWith("#") && '\t' in line }) {
        "$table has no \"# column<TAB>column\" header"
    }.removePrefix("#")
        .trim()
        .split('\t')

    fun indexOf(column: String): Int = header.indexOf(column).also { index ->
        check(index >= 0) { "$table has no $column column" }
    }
    val (tag, play, appStore) = listOf(TAG_COLUMN, PLAY_LOCALES_COLUMN, APP_STORE_LOCALES_COLUMN).map(::indexOf)
    return lines
        .filter { line -> line.isNotBlank() && !line.startsWith("#") }
        .map { line ->
            val fields = line.split('\t')
            check(fields.size == header.size) { "$table: \"$line\" has ${fields.size} fields, not ${header.size}" }
            ListingLocale(
                tag = fields[tag],
                playLocales = fields[play].toLocaleList(),
                appStoreLocales = fields[appStore].toLocaleList(),
            )
        }
}

private fun String.toLocaleList(): List<String> = split(',').map { locale -> locale.trim() }.filter { it.isNotEmpty() }
