import Observation
import Shared
import SwiftUI

/// Keeps the app language ViewModel for the sheet's lifetime and follows its state.
///
/// Its `ApplyLanguage` action isn't watched: on iOS the shared code writes `AppleLanguages` itself, which every native
/// screen follows through `followingAppLanguage`.
@Observable
final class AppLanguageScreenModel {
    private(set) var state: AppLanguageUiState? = nil

    @ObservationIgnored private let connection = ViewModelConnection<AppLanguageViewModel> {
        try NativeViewModels.shared.createAppLanguage()
    }

    init() {
        connection.watch { viewModel in
            [viewModel.stateWatcher.observe { [weak self] state in self?.state = state }]
        }
    }

    func send(_ event: AppLanguageUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    var hasViewModel: Bool {
        connection.hasViewModel
    }

    func clear() {
        connection.clear()
    }
}

/// The app language sheet: the languages the app has, and syncing the choice to the account.
struct AppLanguageView: View {
    let model: AppLanguageScreenModel
    @State private var localization = NativeLocalization.current()

    var body: some View {
        let strings = PreferencesText(localization: localization)
        SheetNavigation(
            title: strings.text("language_title"),
            doneTitle: strings.text("done"),
            onDone: { model.send(AppLanguageUiEventOnDismiss.shared) }
        ) {
            if let state = model.state {
                AppLanguageForm(state: state, strings: strings, onEvent: model.send)
            } else {
                ProgressView()
            }
        }
        .environment(\.locale, localization.locale)
        .followingAppLanguage($localization)
    }
}

private struct AppLanguageForm: View {
    let state: AppLanguageUiState
    let strings: PreferencesText
    let onEvent: (AppLanguageUiEvent) -> Void

    var body: some View {
        Form {
            Section {
                ForEach(state.languages, id: \.self) { language in
                    CheckmarkRow(
                        title: strings.languageName(language),
                        isSelected: language == state.selectedLanguage,
                        action: { onEvent(AppLanguageUiEventOnLanguageSelected(language: language)) }
                    )
                }
            }
            Section {
                SyncAcrossDevicesToggle(
                    title: strings.text("sync_title"),
                    isOn: state.isSyncEnabled,
                    isLoggedIn: state.isLoggedIn,
                    onToggle: { onEvent(AppLanguageUiEventSyncToggleClicked(isNewValueOn: $0)) },
                    onBlockedTap: { onEvent(AppLanguageUiEventSyncToggleBlockedClicked.shared) }
                )
            } footer: {
                Text(strings.text("language_sync_description"))
            }
        }
    }
}
