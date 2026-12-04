import Observation
import Shared
import SwiftUI

/// Keeps the theme selection ViewModel for the sheet's lifetime and follows its state.
@Observable
final class ThemeSelectionScreenModel {
    private(set) var state: ThemeSelectionUiState? = nil

    @ObservationIgnored private let connection = ViewModelConnection<ThemeSelectionViewModel> {
        try NativeViewModels.shared.createThemeSelection()
    }

    init() {
        connection.watch { viewModel in
            [viewModel.stateWatcher.observe { [weak self] state in self?.state = state }]
        }
    }

    func send(_ event: ThemeSelectionUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    var hasViewModel: Bool {
        connection.hasViewModel
    }

    func clear() {
        connection.clear()
    }
}

/// The theme sheet: light, dark or the system appearance, the contrast, and syncing the choice to the account.
struct ThemeSelectionView: View {
    let model: ThemeSelectionScreenModel
    @State private var localization = NativeLocalization.current()

    var body: some View {
        let strings = PreferencesText(localization: localization)
        SheetNavigation(
            title: strings.text("theme_title"),
            doneTitle: strings.text("done"),
            onDone: { model.send(ThemeSelectionUiEventOnDismiss.shared) }
        ) {
            if let state = model.state {
                ThemeSelectionForm(state: state, strings: strings, onEvent: model.send)
            } else {
                ProgressView()
            }
        }
        .environment(\.locale, localization.locale)
        .followingAppLanguage($localization)
    }
}

private struct ThemeSelectionForm: View {
    let state: ThemeSelectionUiState
    let strings: PreferencesText
    let onEvent: (ThemeSelectionUiEvent) -> Void

    var body: some View {
        Form {
            Section(strings.text("appearance")) {
                ForEach(state.options, id: \.preference) { option in
                    if let theme = ThemeKind(option.preference) {
                        CheckmarkRow(
                            title: strings.themeTitle(theme),
                            systemImage: strings.themeSymbol(theme),
                            isSelected: option.isActive,
                            action: { onEvent(ThemeSelectionUiEventOnThemeSelected(theme: option.preference)) }
                        )
                    }
                }
            }
            // Only where the shared state offers dynamic colors; there the contrast follows the wallpaper instead.
            if let isMaterialYouOn = state.isMaterialYouToggleOn?.boolValue {
                dynamicColorsSection(isOn: isMaterialYouOn)
            }
            if state.isMaterialYouToggleOn?.boolValue != true {
                contrastSection
            }
            Section {
                SyncAcrossDevicesToggle(
                    title: strings.text("sync_title"),
                    isOn: state.isSyncEnabled,
                    isLoggedIn: state.isLoggedIn,
                    onToggle: { onEvent(ThemeSelectionUiEventSyncToggleClicked(isNewValueOn: $0)) },
                    onBlockedTap: { onEvent(ThemeSelectionUiEventSyncToggleBlockedClicked.shared) }
                )
            } footer: {
                Text(strings.text("theme_sync_description"))
            }
        }
    }

    private func dynamicColorsSection(isOn: Bool) -> some View {
        Section {
            HStack {
                Toggle(strings.text("dynamic_colors"), isOn: Binding(
                    get: { isOn },
                    set: { onEvent(ThemeSelectionUiEventMaterialYouToggleClicked(isNewValueOn: $0)) }
                ))
                .tint(.accentColor)
                Button {
                    onEvent(ThemeSelectionUiEventMaterialYouInfoClicked.shared)
                } label: {
                    Image(systemName: "info.circle")
                }
                .buttonStyle(.borderless)
                .accessibilityLabel(strings.text("dynamic_colors_info"))
            }
        }
    }

    private var contrastSection: some View {
        let selectedContrast = state.selectedContrast
        return Section(strings.text("contrast")) {
            Picker(strings.text("contrast"), selection: Binding<ContrastType>(
                get: { selectedContrast },
                set: { contrast in
                    if contrast != selectedContrast {
                        onEvent(ThemeSelectionUiEventOnContrastSelected(contrastType: contrast))
                    }
                }
            )) {
                ForEach(ContrastType.entries, id: \.self) { contrast in
                    if let kind = ContrastKind(contrast) {
                        Text(strings.contrastTitle(kind))
                            .tag(contrast)
                    }
                }
            }
            .pickerStyle(.segmented)
            .labelsHidden()
        }
    }
}
