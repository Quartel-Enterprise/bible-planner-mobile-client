package com.quare.bibleplanner.core.remoteconfig.domain.service.impl

import com.quare.bibleplanner.core.remoteconfig.domain.service.RemoteConfigDataSource
import com.quare.bibleplanner.core.remoteconfig.domain.service.RemoteConfigService
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

internal class RemoteConfigServiceImpl(
    private val dataSource: RemoteConfigDataSource,
) : RemoteConfigService {
    override fun observeBoolean(
        key: String,
        defaultValue: Boolean,
    ): Flow<Boolean> = observeValue { getBoolean(key) ?: defaultValue }

    override fun observeInt(
        key: String,
        defaultValue: Int,
    ): Flow<Int> = observeValue { getInt(key) ?: defaultValue }

    override fun observeString(
        key: String,
        defaultValue: String,
    ): Flow<String> = observeValue { getString(key) ?: defaultValue }

    // Why: the listener goes in before the first read, or an update landing while that read runs is never heard.
    private fun <T> observeValue(read: suspend RemoteConfigDataSource.() -> T): Flow<T> = callbackFlow {
        val cancellable = dataSource.addConfigUpdateListener {
            launch { trySend(dataSource.read()) }
        }
        try {
            send(dataSource.read())
            awaitClose()
        } finally {
            cancellable.cancel()
        }
    }.distinctUntilChanged()
}
