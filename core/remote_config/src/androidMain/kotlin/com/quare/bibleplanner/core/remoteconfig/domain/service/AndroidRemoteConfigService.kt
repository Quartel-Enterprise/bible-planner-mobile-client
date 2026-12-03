package com.quare.bibleplanner.core.remoteconfig.domain.service

import co.touchlab.kermit.Logger
import com.google.firebase.remoteconfig.ConfigUpdateListenerRegistration
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigValue
import com.google.firebase.remoteconfig.remoteConfigSettings

internal class AndroidRemoteConfigService(
    private val firebaseRemoteConfig: FirebaseRemoteConfig,
    isDebugBuild: Boolean,
) : RemoteConfigDataSource {
    private val firstFetch = FirstFetchGate()
    private val updateListenersLock = Any()
    private val updateListeners = mutableListOf<() -> Unit>()
    private var updateRegistration: ConfigUpdateListenerRegistration? = null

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

    /*
     * Why: one Firebase listener activates each server update once and fans it out, as on iOS, rather than one
     * listener and one activation per collector. It is removed with the last listener, so the realtime connection is
     * open only while something observes a flag.
     */
    override fun addConfigUpdateListener(onUpdate: () -> Unit): Cancellable {
        // Why: a lambda of its own, so cancelling removes this registration even if onUpdate is registered twice.
        val listener = { onUpdate() }
        firstFetch.addListener(listener)
        synchronized(updateListenersLock) {
            updateListeners += listener
            if (updateRegistration == null) {
                updateRegistration = firebaseRemoteConfig.addOnConfigUpdateListener(
                    RemoteConfigUpdateListener(
                        firebaseRemoteConfig = firebaseRemoteConfig,
                        onConfigUpdated = ::notifyUpdateListeners,
                    ),
                )
            }
        }
        return Cancellable {
            firstFetch.removeListener(listener)
            synchronized(updateListenersLock) {
                updateListeners.removeAll { registered -> registered === listener }
                if (updateListeners.isEmpty()) {
                    updateRegistration?.remove()
                    updateRegistration = null
                }
            }
        }
    }

    private fun notifyUpdateListeners() {
        val listeners = synchronized(updateListenersLock) { updateListeners.toList() }
        listeners.forEach { listener -> listener() }
    }

    companion object {
        private const val TAG = "AndroidRemoteConfigService"
    }
}
