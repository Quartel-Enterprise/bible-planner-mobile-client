import Observation
import Shared
import SwiftUI
import UIKit

/// The release notes' tabs, mirrored from `ReleaseNotesTab` by name to get exhaustive switches.
enum ReleaseNotesTabKind: String {
    case latest = "LATEST"
    case upcoming = "UPCOMING"
    case pastVersions = "PAST_VERSIONS"

    init(_ tab: ReleaseNotesTab) {
        self = ReleaseNotesTabKind(rawValue: tab.name) ?? .latest
    }
}

/// The release versions' kinds, mirrored from `ReleaseVersionType` by name to get exhaustive switches.
enum ReleaseVersionKind: String {
    case latest = "LATEST"
    case upcoming = "UPCOMING"
    case past = "PAST"

    init(_ type: ReleaseVersionType) {
        self = ReleaseVersionKind(rawValue: type.name) ?? .past
    }
}

/// Maps the release notes state to text in the in-app language.
struct ReleaseNotesText: Equatable, LocalizedStringTable {
    static let table = "ReleaseNotes"

    let localization: NativeLocalization

    func tabTitle(_ tab: ReleaseNotesTab) -> String {
        switch ReleaseNotesTabKind(tab) {
        case .latest: text("tab_latest")
        case .upcoming: text("tab_upcoming")
        case .pastVersions: text("tab_past")
        }
    }

    /// The tag beside a version: the latest one and the ones not out yet; past versions have none.
    func tag(_ kind: ReleaseVersionKind) -> String? {
        switch kind {
        case .latest: text("tag_latest")
        case .upcoming: text("tag_upcoming")
        case .past: nil
        }
    }

    var dates: RelativeDateText {
        RelativeDateText(localization: localization)
    }
}

/// Keeps the release notes ViewModel for the screen's lifetime, follows its state, and opens the GitHub pages it asks
/// for.
@Observable
final class ReleaseNotesScreenModel {
    private(set) var state: (any ReleaseNotesUiState)? = nil

    @ObservationIgnored private let connection = ViewModelConnection<ReleaseNotesViewModel> {
        try NativeViewModels.shared.createReleaseNotes()
    }

    init() {
        connection.watch { viewModel in
            [
                viewModel.stateWatcher.observe { [weak self] state in self?.state = state },
                viewModel.actionWatcher.observe { action in
                    guard let openUrl = action as? ReleaseNotesUiActionOpenUrl,
                          let url = URL(string: openUrl.url) else { return }
                    UIApplication.shared.open(url)
                },
            ]
        }
    }

    func send(_ event: any ReleaseNotesUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    func clear() {
        connection.clear()
    }
}

/// Hosts the SwiftUI release notes in place of the shared Release Notes entry; the root disposes it when the entry
/// leaves the back stack.
final class SwiftUIReleaseNotesScreen: NativeScreen {
    let viewController: UIViewController
    private let model: ReleaseNotesScreenModel

    init() {
        let model = ReleaseNotesScreenModel()
        self.model = model
        let hostingController = UIHostingController(rootView: ReleaseNotesView(model: model))
        // A SwiftUI NavigationStack inside the Compose interop view gets a zero leading layout margin,
        // which pins the large title to the screen edge; a UIKit navigation controller does not.
        let navigationController = UINavigationController(rootViewController: hostingController)
        navigationController.navigationBar.prefersLargeTitles = true
        viewController = navigationController
    }

    func dispose() {
        model.clear()
    }
}
