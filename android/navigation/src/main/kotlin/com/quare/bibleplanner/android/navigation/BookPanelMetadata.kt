package com.quare.bibleplanner.android.navigation

import androidx.navigation3.runtime.NavMetadataKey
import androidx.navigation3.runtime.metadata

object BookListPaneKey : NavMetadataKey<Boolean>

object BookDetailPaneKey : NavMetadataKey<String>

fun getBookListPane(): Map<String, Any> = metadata { put(BookListPaneKey, true) }

fun getBookDetailPane(bookId: String): Map<String, Any> = metadata { put(BookDetailPaneKey, bookId) }
