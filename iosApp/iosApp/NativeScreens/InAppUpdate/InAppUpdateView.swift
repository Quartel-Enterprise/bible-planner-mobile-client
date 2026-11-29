import Observation
import Shared
import SwiftUI

/// Keeps the update prompt's ViewModel for the sheet's lifetime and follows its state.
@Observable
final class InAppUpdateScreenModel {
    private(set) var state: InAppUpdateUiState? = nil

    @ObservationIgnored private let connection: ViewModelConnection<InAppUpdateViewModel>

    init(route: InAppUpdateNavRoute) {
        connection = ViewModelConnection { try NativeViewModels.shared.createInAppUpdate(route: route) }
        connection.watch { viewModel in
            [viewModel.stateWatcher.observe { [weak self] state in self?.state = state }]
        }
    }

    func send(_ event: any InAppUpdateUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    var hasViewModel: Bool {
        connection.hasViewModel
    }

    func clear() {
        connection.clear()
    }
}

/// The update prompt: the new version, where the update installs from, and the buttons to update or wait.
struct InAppUpdateView: View {
    let model: InAppUpdateScreenModel
    @State private var localization = NativeLocalization.current()

    var body: some View {
        let strings = InAppUpdateText(localization: localization)
        // No navigation bar: the prompt's own Not Now button closes it, as a swipe down does.
        ScrollView {
            VStack(spacing: 12) {
                Image(systemName: "arrow.down.app.fill")
                    .font(.system(size: 52))
                    .foregroundStyle(Color.accentColor)
                    .accessibilityLabel(strings.text("icon_description"))
                Text(strings.text("title"))
                    .font(.title2.bold())
                    .multilineTextAlignment(.center)
                if let versionName = model.state?.versionName {
                    Text(strings.format("version", versionName))
                        .font(.subheadline)
                        .foregroundStyle(.secondary)
                }
                Text(strings.text("description"))
                    .font(.body)
                    .foregroundStyle(.secondary)
                    .multilineTextAlignment(.center)
                VStack(spacing: 8) {
                    Button {
                        model.send(InAppUpdateUiEventOnUpdateClick.shared)
                    } label: {
                        Label(strings.text("open_store"), systemImage: "arrow.down.circle")
                            .frame(maxWidth: .infinity)
                    }
                    .buttonStyle(.borderedProminent)
                    .controlSize(.large)
                    Button(strings.text("not_now")) {
                        model.send(InAppUpdateUiEventOnDismiss.shared)
                    }
                    .controlSize(.large)
                }
                .padding(.top, 8)
            }
            .frame(maxWidth: 440)
            .frame(maxWidth: .infinity)
            .padding(.horizontal, 20)
            .padding(.top, 32)
            .padding(.bottom, 16)
        }
        .environment(\.locale, localization.locale)
        .followingAppLanguage($localization)
    }
}

/// The update prompt's text in the in-app language.
struct InAppUpdateText: Equatable, LocalizedStringTable {
    static let table = "InAppUpdate"

    let localization: NativeLocalization
}

/// Builds the update prompt sheet, which pops its route through the ViewModel when swiped down.
enum InAppUpdateScreens {
    static func inAppUpdate(route: InAppUpdateNavRoute) -> any NativeSheetScreen {
        let model = InAppUpdateScreenModel(route: route)
        return SwiftUISheetScreen(
            rootView: InAppUpdateView(model: model),
            onUserDismiss: viewModelDismissal(hasViewModel: model.hasViewModel) {
                model.send(InAppUpdateUiEventOnDismiss.shared)
            },
            onDispose: model.clear
        )
    }
}
