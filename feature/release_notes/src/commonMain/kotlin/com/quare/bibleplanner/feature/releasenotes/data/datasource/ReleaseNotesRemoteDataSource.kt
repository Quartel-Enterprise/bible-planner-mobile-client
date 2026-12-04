package com.quare.bibleplanner.feature.releasenotes.data.datasource

internal fun interface ReleaseNotesRemoteDataSource {
    suspend fun fetchFeed(language: String): String?
}
