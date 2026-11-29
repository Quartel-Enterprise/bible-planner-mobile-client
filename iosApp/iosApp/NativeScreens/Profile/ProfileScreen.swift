import Observation
import Shared
import SwiftUI
import UIKit

/// Keeps the profile's ViewModel for the tab's lifetime and follows its state and actions.
@Observable
final class ProfileScreenModel {
    private(set) var state: ProfileUiState? = nil
    private(set) var alert: ProfileAlert? = nil

    @ObservationIgnored private let connection = ViewModelConnection<ProfileViewModel> {
        try NativeViewModels.shared.createProfile()
    }

    init() {
        connection.watch { viewModel in
            [
                viewModel.stateWatcher.observe { [weak self] state in self?.state = state },
                viewModel.actionWatcher.observe { [weak self] action in self?.handle(action) },
            ]
        }
    }

    /// Whether the alert shows; the alert's own dismissal clears it.
    var isAlertShown: Bool {
        get { alert != nil }
        set { if !newValue { alert = nil } }
    }

    func send(_ event: ProfileUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    func select(_ option: ProfileOptionItemType) {
        send(ProfileUiEventOnItemClick(type: option))
    }

    func clear() {
        connection.clear()
    }

    private func handle(_ action: ProfileUiAction) {
        switch action {
        case let openLink as ProfileUiActionOpenLink:
            guard let url = URL(string: openLink.url) else { return }
            UIApplication.shared.open(url)
        case let copy as ProfileUiActionCopy:
            UIPasteboard.general.string = copy.text
        case let snackbar as ProfileUiActionShowSnackbar:
            alert = ProfileMessageKind(snackbar.message).map(ProfileAlert.message)
        case is ProfileUiActionShowNoProgressToDelete:
            alert = .noProgressToDelete
        default:
            break
        }
    }
}

/// Hosts a SwiftUI tab body inside the shared tab bar; Compose disposes it when the tab goes away for good.
final class SwiftUITabScreen: NativeScreen {
    let viewController: UIViewController
    private let onDispose: () -> Void

    init(rootView: some View, onDispose: @escaping () -> Void) {
        let hostingController = UIHostingController(rootView: rootView)
        // A SwiftUI NavigationStack inside the Compose interop view gets a zero leading layout margin,
        // which pins the large title to the screen edge; a UIKit navigation controller does not.
        let navigationController = UINavigationController(rootViewController: hostingController)
        navigationController.navigationBar.prefersLargeTitles = true
        viewController = navigationController
        self.onDispose = onDispose
    }

    func dispose() {
        onDispose()
    }
}

/// Builds the SwiftUI profile and the sheets it opens, each with its own screen model.
enum ProfileScreens {
    static func profile() -> any NativeScreen {
        let model = ProfileScreenModel()
        return SwiftUITabScreen(rootView: ProfileView(model: model), onDispose: model.clear)
    }

    static func themeSelection() -> any NativeSheetScreen {
        let model = ThemeSelectionScreenModel()
        return SwiftUISheetScreen(
            rootView: ThemeSelectionView(model: model),
            onUserDismiss: viewModelDismissal(hasViewModel: model.hasViewModel) {
                model.send(ThemeSelectionUiEventOnDismiss.shared)
            },
            onDispose: model.clear
        )
    }

    static func appLanguage() -> any NativeSheetScreen {
        let model = AppLanguageScreenModel()
        return SwiftUISheetScreen(
            rootView: AppLanguageView(model: model),
            onUserDismiss: viewModelDismissal(hasViewModel: model.hasViewModel) {
                model.send(AppLanguageUiEventOnDismiss.shared)
            },
            onDispose: model.clear
        )
    }

    static func contactSupport() -> any NativeSheetScreen {
        let model = ContactSupportScreenModel()
        return SwiftUISheetScreen(
            rootView: ContactSupportView(model: model),
            onUserDismiss: viewModelDismissal(hasViewModel: model.hasViewModel) {
                model.send(ContactSupportUiEventOnDismiss.shared)
            },
            onDispose: model.clear
        )
    }
}
