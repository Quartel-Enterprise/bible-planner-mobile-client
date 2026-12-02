import Foundation
import FirebaseRemoteConfig
import Network
import os
import Shared

class IosRemoteConfigService: RemoteConfigDataSource {
    private let remoteConfig: RemoteConfig
    private var initializationTask: Task<Void, Never>?
    private let isInitialized = OSAllocatedUnfairLock(initialState: false)
    /// The Kotlin listeners, and the one Firebase listener that serves them all while any is registered.
    private let updateListeners = OSAllocatedUnfairLock(uncheckedState: UpdateListeners())
    private let initializationTimeout: Duration = .seconds(5)
    private let releaseMinimumFetchInterval: TimeInterval = 15 * 60

    init(remoteConfig: RemoteConfig) {
        self.remoteConfig = remoteConfig
        
        let settings = RemoteConfigSettings()
        /*
         * Why: Firebase recommends no fetch interval only while developing, since frequent fetches can be
         * throttled. A release build fetches at most every 15 minutes, so a launch within that time of the
         * last fetch reads the cached values: observed flags then get a change through the config update
         * listener, but a flag read once (as the note limits and the rewarded unlock are) keeps the cached
         * value until it is read again.
         */
        #if DEBUG
        settings.minimumFetchInterval = 0
        #else
        settings.minimumFetchInterval = releaseMinimumFetchInterval
        #endif
        remoteConfig.configSettings = settings
        
        initializationTask = Task {
            #if os(macOS)
            /*
             * Why: a Mac has no cellular-data prompt to wait on and often starts offline, where waiting for
             * the network would hold every getter for the whole initialization timeout. One attempt answers
             * them at once, with cached or default values when it fails, and the fetch is retried below once
             * the network is back.
             */
            let isFetched = await fetchAndActivate()
            #else
            await waitForNetworkAndFetch()
            #endif
            isInitialized.withLock { $0 = true }
            /*
             * Why: a getter that gave up waiting returned cached or default values, and Firebase's
             * config update listener only fires for server-side changes, not for this first fetch.
             */
            notifyUpdateListeners()
            #if os(macOS)
            if !isFetched {
                await waitForNetworkAndFetch()
                notifyUpdateListeners()
            }
            #endif
        }
    }

    func getBoolean(key: String) async throws -> KotlinBoolean? {
        await awaitInitialization()
        let value = remoteConfig.configValue(forKey: key)
        guard value.source != .static else { return nil }
        return KotlinBoolean(bool: value.boolValue)
    }

    func getInt(key: String) async throws -> KotlinInt? {
        await awaitInitialization()
        let value = remoteConfig.configValue(forKey: key)
        guard value.source != .static else { return nil }
        return KotlinInt(int: value.numberValue.int32Value)
    }

    func getString(key: String) async throws -> String? {
        await awaitInitialization()
        let value = remoteConfig.configValue(forKey: key)
        guard value.source != .static else { return nil }
        return value.stringValue
    }

    /*
     * Why: one Firebase listener activates each server update once and fans it out, rather than one
     * listener and one activation per collector. It is removed with the last listener, so the realtime
     * connection is open only while something observes a flag.
     */
    func addConfigUpdateListener(onUpdate: @escaping () -> Void) -> Cancellable {
        let id = UUID()
        updateListeners.withLockUnchecked { listeners in
            listeners.callbacks[id] = onUpdate
            if listeners.registration == nil {
                listeners.registration = remoteConfig.addOnConfigUpdateListener { [weak self] _, error in
                    if let error {
                        print("RemoteConfig: config update listener failed: \(error.localizedDescription)")
                        return
                    }
                    self?.remoteConfig.activate { _, _ in
                        self?.notifyUpdateListeners()
                    }
                }
            }
        }
        return ConfigUpdateCancellable { [updateListeners] in
            updateListeners.withLockUnchecked { listeners in
                listeners.callbacks[id] = nil
                if listeners.callbacks.isEmpty {
                    listeners.registration?.remove()
                    listeners.registration = nil
                }
            }
        }
    }

    /*
     * Why: the first fetch waits for the network without a limit (the first launch can sit on the
     * "allow wireless data" prompt), and a fetch can hang on a captive portal, so getters stop
     * waiting after a while and serve cached or default values instead of suspending forever.
     * Awaiting the task's value ignores cancellation, hence the race through a single-shot
     * continuation instead of a task group.
     */
    private func awaitInitialization() async {
        guard let initializationTask, !isInitialized.withLock({ $0 }) else { return }
        let timeout = initializationTimeout
        let isResumed = OSAllocatedUnfairLock(initialState: false)
        await withCheckedContinuation { (continuation: CheckedContinuation<Void, Never>) in
            let resumeOnce: @Sendable () -> Void = {
                let isFirst = isResumed.withLock { resumed in
                    defer { resumed = true }
                    return !resumed
                }
                if isFirst {
                    continuation.resume()
                }
            }
            Task {
                await initializationTask.value
                resumeOnce()
            }
            Task {
                try? await Task.sleep(for: timeout)
                resumeOnce()
            }
        }
    }

    private func notifyUpdateListeners() {
        let listeners = updateListeners.withLockUnchecked { Array($0.callbacks.values) }
        listeners.forEach { $0() }
    }

    private func waitForNetworkAndFetch() async {
        print("RemoteConfig: Monitoring network status...")

        /*
         * Why: iterating the monitor instead of resuming a continuation from pathUpdateHandler,
         * which crashed by resuming twice when two .satisfied updates arrived back to back
         * (Crashlytics 689b6e8f). Leaving the loop stops the monitor.
         */
        for await path in NWPathMonitor() where path.status == .satisfied {
            break
        }
        print("RemoteConfig: Network is satisfied.")

        await fetchAndActivateWithRetry()
    }

    private func fetchAndActivateWithRetry() async {
        var attempts = 0
        let maxAttempts = 3
        
        while attempts < maxAttempts {
            attempts += 1
            if await fetchAndActivate() {
                return
            }
            
            if attempts < maxAttempts {
                // Wait before retrying
                let delay = UInt64(attempts * 2) * 1_000_000_000
                print("Retrying Remote Config fetch in \(attempts * 2) seconds...")
                try? await Task.sleep(nanoseconds: delay)
            }
        }
    }
}

private extension IosRemoteConfigService {
    /// Returns whether the fetch succeeded or the config was already up to date.
    func fetchAndActivate() async -> Bool {
        do {
            let status = try await remoteConfig.fetchAndActivate()
            print("Firebase Remote Config fetch status: \(status)")
            return status != .error
        } catch {
            print("Error fetching remote config: \(error.localizedDescription)")
            return false
        }
    }
}

private struct UpdateListeners {
    var callbacks: [UUID: () -> Void] = [:]
    var registration: ConfigUpdateListenerRegistration?
}

private class ConfigUpdateCancellable: Cancellable {
    private let onCancel: () -> Void

    init(onCancel: @escaping () -> Void) {
        self.onCancel = onCancel
    }

    func cancel() {
        onCancel()
    }
}
