package com.quare.bibleplanner.core.remoteconfig.domain.service

import co.touchlab.kermit.Logger
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigValue
import com.google.firebase.remoteconfig.remoteConfigSettings

internal class AndroidRemoteConfigService(
    private val firebaseRemoteConfig: FirebaseRemoteConfig,
    isDebugBuild: Boolean,
) : RemoteConfigDataSource {
    private val firstFetch = FirstFetchGate()

    init {
        firebaseRemoteConfig
            .setConfigSettingsAsync(
                remoteConfigSettings {
                    minimumFetchIntervalInSeconds = getMinimumFetchInterval(isDebugBuild).inWholeSeconds
                },
            ).addOnCompleteListener { settingsTask ->
                if (!settingsTask.isSuccessful) {
                    Logger.w(
                        tag = TAG,
                        throwable = settingsTask.exception,
                        messageString = "Failed to apply the remote config settings",
                    )
                }
                firebaseRemoteConfig
                    .fetchAndActivate()
                    .addOnCompleteListener { fetchTask ->
                        if (!fetchTask.isSuccessful) {
                            Logger.w(
                                tag = TAG,
                                throwable = fetchTask.exception,
                                messageString = "Failed to fetch the remote config " +
                                    "(last fetch status: $lastFetchStatusName). Every key falls back " +
                                    "to its in-app default until the next successful fetch",
                            )
                        }
                        firstFetch.completeFirstFetch()
                    }
            }
    }

    override suspend fun getBoolean(key: String): Boolean? = getRemoteValue(key)?.asBoolean()

    override suspend fun getInt(key: String): Int? = getRemoteValue(key)?.asLong()?.toInt()

    override suspend fun getString(key: String): String? = getRemoteValue(key)?.asString()

    private val lastFetchStatusName: String
        get() = when (val status = firebaseRemoteConfig.info.lastFetchStatus) {
            FirebaseRemoteConfig.LAST_FETCH_STATUS_SUCCESS -> "SUCCESS"
            FirebaseRemoteConfig.LAST_FETCH_STATUS_NO_FETCH_YET -> "NO_FETCH_YET"
            FirebaseRemoteConfig.LAST_FETCH_STATUS_FAILURE -> "FAILURE"
            FirebaseRemoteConfig.LAST_FETCH_STATUS_THROTTLED -> "THROTTLED"
            else -> "UNKNOWN ($status)"
        }

    private suspend fun getRemoteValue(key: String): FirebaseRemoteConfigValue? = getWithAwait {
        getValue(key).takeIf { it.source != FirebaseRemoteConfig.VALUE_SOURCE_STATIC }
    }

    private suspend fun <T> getWithAwait(call: FirebaseRemoteConfig.() -> T): T {
        firstFetch.awaitFirstFetch()
        return call(firebaseRemoteConfig)
    }

    override fun addConfigUpdateListener(onUpdate: () -> Unit): Cancellable {
        // Why: a lambda of its own, so cancelling removes this registration even if onUpdate is registered twice.
        val firstFetchListener = { onUpdate() }
        firstFetch.addListener(firstFetchListener)
        val registration = firebaseRemoteConfig.addOnConfigUpdateListener(
            RemoteConfigUpdateListener(
                firebaseRemoteConfig = firebaseRemoteConfig,
                onConfigUpdated = onUpdate,
            ),
        )
        return Cancellable {
            registration.remove()
            firstFetch.removeListener(firstFetchListener)
        }
    }

    companion object {
        private const val TAG = "AndroidRemoteConfigService"
    }
}
