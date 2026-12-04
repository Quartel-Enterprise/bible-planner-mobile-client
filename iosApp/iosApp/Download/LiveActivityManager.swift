import ActivityKit
import Foundation

class LiveActivityManager {
    static let shared = LiveActivityManager()

    private var activities: [String: Activity<BibleDownloadAttributes>] = [:]
    private var lastReportedProgress: [String: Double] = [:]
    private var pausedVersionIds = Set<String>()
    private let lock = NSLock()
    private var languageTag = NativeLocalization.currentLanguageTag()
    private var languageObserver: NSObjectProtocol?

    init() {
        languageObserver = NotificationCenter.default.addObserver(
            forName: UserDefaults.didChangeNotification,
            object: nil,
            queue: nil
        ) { [weak self] _ in self?.resendTextIfLanguageChanged() }
    }

    // MARK: - Lifecycle

    /// Starts the version's Live Activity on its first progress, then updates it. A paused one
    /// always switches back to downloading; otherwise changes below 1% are skipped.
    func show(versionId: String, versionName: String, progress: Double, estimatedSecondsLeft: Double?) {
        guard ActivityAuthorizationInfo().areActivitiesEnabled else { return }
        // Resolved before the lock: it reads the defaults and may look a bundle up.
        let text = LiveActivityText.current()
        lock.lock()
        if let stored = activities[versionId], !stored.isLive {
            activities.removeValue(forKey: versionId)
            lastReportedProgress.removeValue(forKey: versionId)
            pausedVersionIds.remove(versionId)
        }
        let wasPaused = pausedVersionIds.remove(versionId) != nil
        guard let activity = activities[versionId] else {
            // Still under the lock, so two progress updates can't each start an activity for the version.
            startLocked(
                versionId: versionId,
                versionName: versionName,
                progress: progress,
                text: text
            )
            lock.unlock()
            return
        }
        let last = lastReportedProgress[versionId] ?? -1
        let shouldUpdate = wasPaused || abs(progress - last) >= 0.01
        if shouldUpdate { lastReportedProgress[versionId] = progress }
        lock.unlock()

        guard shouldUpdate else { return }
        let state = makeState(
            text: text,
            progress: progress,
            downloadState: .downloading,
            estimatedSecondsLeft: estimatedSecondsLeft
        )
        Task { await activity.update(.init(state: state, staleDate: nil)) }
    }

    /// The versions with a Live Activity this app tracks.
    var versionIds: [String] {
        lock.lock()
        defer { lock.unlock() }
        return Array(activities.keys)
    }

    /// Calls `completion` once the paused state reached the Live Activity, or right away without one.
    func pause(versionId: String, completion: @escaping () -> Void) {
        lock.lock()
        guard let activity = activities[versionId] else {
            dlog("pause SKIPPED — no active activity for \(versionId)", tag: "LIVE_ACTIVITY")
            lock.unlock()
            completion()
            return
        }
        pausedVersionIds.insert(versionId)
        let progress = lastReportedProgress[versionId] ?? 0
        lock.unlock()

        dlog("pause — \(versionId) at \(Int(progress * 100))%", tag: "LIVE_ACTIVITY")
        let state = makeState(
            text: LiveActivityText.current(),
            progress: progress,
            downloadState: .paused,
            estimatedSecondsLeft: nil
        )
        Task {
            await activity.update(.init(state: state, staleDate: nil))
            completion()
        }
    }

    /// Shows the version as complete, then dismisses it after a few seconds.
    func complete(versionId: String) {
        guard let activity = remove(versionId: versionId) else { return }
        dlog("complete — \(versionId), dismissing in 5s", tag: "LIVE_ACTIVITY")
        let finalState = makeState(
            text: LiveActivityText.current(),
            progress: 1.0,
            downloadState: .complete,
            estimatedSecondsLeft: nil
        )
        Task { await activity.end(.init(state: finalState, staleDate: nil), dismissalPolicy: .after(.now + 5)) }
    }

    func dismiss(versionId: String) {
        guard let activity = remove(versionId: versionId) else { return }
        dlog("dismiss — \(versionId)", tag: "LIVE_ACTIVITY")
        Task { await activity.end(nil, dismissalPolicy: .immediate) }
    }

    /// Re-adopts the Live Activities still up from before the app was last terminated, so they can be
    /// updated, paused or ended. Returns their version ids.
    func adoptOrphanedActivities() -> [String] {
        let all = Activity<BibleDownloadAttributes>.activities
        dlog("adoptOrphanedActivities — found \(all.count) system activities", tag: "LIVE_ACTIVITY")
        lock.lock()
        let adopted = all.filter { activity in
            let versionId = activity.attributes.versionId
            guard activity.isLive, activities[versionId] == nil else { return false }
            activities[versionId] = activity
            lastReportedProgress[versionId] = activity.content.state.progress
            if activity.content.state.downloadState == .paused {
                pausedVersionIds.insert(versionId)
            }
            return true
        }
        lock.unlock()
        // Their text is in the language of the launch that left them, or from a build that sent none.
        resendText(of: adopted)
        return adopted.map(\.attributes.versionId)
    }

    // MARK: - Helpers

    /// Must be called with `lock` held.
    private func startLocked(versionId: String, versionName: String, progress: Double, text: LiveActivityText) {
        let attributes = BibleDownloadAttributes(versionId: versionId, versionName: versionName)
        let initialState = makeState(
            text: text,
            progress: progress,
            downloadState: .downloading,
            estimatedSecondsLeft: nil
        )
        do {
            let activity = try Activity.request(
                attributes: attributes,
                content: .init(state: initialState, staleDate: nil)
            )
            activities[versionId] = activity
            lastReportedProgress[versionId] = progress
            dlog("start — \(versionId) activityId: \(activity.id)", tag: "LIVE_ACTIVITY")
        } catch {
            dlog("start FAILED — \(error)", tag: "LIVE_ACTIVITY")
        }
    }

    private func remove(versionId: String) -> Activity<BibleDownloadAttributes>? {
        lock.lock()
        defer { lock.unlock() }
        lastReportedProgress.removeValue(forKey: versionId)
        pausedVersionIds.remove(versionId)
        return activities.removeValue(forKey: versionId)
    }

    /// The state with its text in the in-app language, which the widget extension has no way to read.
    private func makeState(
        text: LiveActivityText,
        progress: Double,
        downloadState: BibleDownloadState,
        estimatedSecondsLeft: Double?
    ) -> BibleDownloadAttributes.ContentState {
        let percentLabel = text.percent(progress)
        return BibleDownloadAttributes.ContentState(
            progress: progress,
            progressStr: formatProgress(progress),
            downloadState: downloadState,
            estimatedTimeLabel: estimatedSecondsLeft.map(text.timeLeft),
            stateLabel: text.state(downloadState),
            progressLabel: text.progress(percentLabel),
            percentLabel: percentLabel
        )
    }

    /// The percentage as an older build of the widget shows it, with a dot.
    private func formatProgress(_ progress: Double) -> String {
        let rounded = Int((progress * 10000).rounded())
        let intPart = rounded / 100
        let fracPart = rounded % 100
        return fracPart == 0 ? "\(intPart)" : "\(intPart).\(String(format: "%02d", fracPart))"
    }

    /// Any defaults write posts the notification; only a new `AppleLanguages`, set by the app language screen, matters.
    private func resendTextIfLanguageChanged() {
        let currentTag = NativeLocalization.currentLanguageTag()
        lock.lock()
        guard currentTag != languageTag else {
            lock.unlock()
            return
        }
        languageTag = currentTag
        let shown = activities.values.filter(\.isLive)
        lock.unlock()
        resendText(of: shown)
    }

    /// Sends each Live Activity its current state again, with the text in the in-app language of now.
    private func resendText(of shown: [Activity<BibleDownloadAttributes>]) {
        guard !shown.isEmpty else { return }
        let text = LiveActivityText.current()
        for activity in shown {
            let current = activity.content.state
            let state = makeState(
                text: text,
                progress: current.progress,
                downloadState: current.downloadState,
                estimatedSecondsLeft: nil
            )
            Task { await activity.update(.init(state: state, staleDate: nil)) }
        }
    }
}

private extension Activity where Attributes == BibleDownloadAttributes {
    /// Ended or dismissed activities stay listed for a while but ignore updates.
    var isLive: Bool { activityState == .active || activityState == .stale }
}

/// The Live Activity's text, from the Bible version table.
private struct LiveActivityText: LocalizedStringTable {
    static let table = "BibleVersion"

    let localization: NativeLocalization

    static func current() -> LiveActivityText {
        LiveActivityText(localization: NativeLocalization.current())
    }

    func state(_ state: BibleDownloadState) -> String {
        switch state {
        case .downloading: text("live_activity_downloading")
        case .paused: text("live_activity_paused")
        case .complete: text("live_activity_complete")
        }
    }

    /// The same format as the reading plan's progress, e.g. "67.25%", or "67,25 %" in Spanish.
    func percent(_ progress: Double) -> String {
        progress.formatted(.percent.precision(.fractionLength(0...2)).locale(locale))
    }

    func progress(_ percentLabel: String) -> String {
        format("live_activity_progress", percentLabel)
    }

    func timeLeft(_ seconds: Double) -> String {
        // Rounded up, so the last second doesn't read as none left.
        let wholeSeconds = max(1, Int(seconds.rounded(.up)))
        return wholeSeconds < 60
            ? format("live_activity_seconds_left", wholeSeconds)
            : format("live_activity_minutes_left", wholeSeconds / 60)
    }
}
