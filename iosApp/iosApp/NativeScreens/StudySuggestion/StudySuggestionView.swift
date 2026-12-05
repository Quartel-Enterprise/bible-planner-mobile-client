import Observation
import Shared
import SwiftUI

/// Kotlin enums reach Swift as classes, so these mirror them by `name` to get exhaustive switches.
enum StudySuggestionModeKind: String {
    case dialog = "DIALOG"
    case banner = "BANNER"

    init?(_ mode: StudySuggestionMode) {
        self.init(rawValue: mode.name)
    }
}

enum StudySuggestionMessageKind: String {
    case enabled = "ENABLED"
    case disabled = "DISABLED"
    case modeBlocked = "MODE_BLOCKED"

    init?(_ message: StudySuggestionMessage) {
        self.init(rawValue: message.name)
    }
}

/// Maps the study suggestion sheet to text and SF Symbols in the in-app language.
struct StudySuggestionText: Equatable, LocalizedStringTable {
    static let table = "StudySuggestion"

    let localization: NativeLocalization

    func modeTitle(_ mode: StudySuggestionModeKind) -> String {
        switch mode {
        case .dialog: text("mode_dialog_title")
        case .banner: text("mode_banner_title")
        }
    }

    func modeDescription(_ mode: StudySuggestionModeKind) -> String {
        switch mode {
        case .dialog: text("mode_dialog_description")
        case .banner: text("mode_banner_description")
        }
    }

    func modeSymbol(_ mode: StudySuggestionModeKind) -> String {
        switch mode {
        case .dialog: "rectangle.center.inset.filled"
        case .banner: "rectangle.bottomthird.inset.filled"
        }
    }

    func message(_ message: StudySuggestionMessageKind) -> String {
        switch message {
        case .enabled: text("enabled_message")
        case .disabled: text("disabled_message")
        case .modeBlocked: text("mode_blocked_message")
        }
    }
}

/// Keeps the study suggestion ViewModel for the sheet's lifetime and follows its state and messages.
@Observable
final class StudySuggestionScreenModel {
    private(set) var state: StudySuggestionUiState? = nil
    /// A tap on a mode while the suggestion is off, explained in an alert.
    var isModeBlockedShown = false

    @ObservationIgnored private let connection = ViewModelConnection<StudySuggestionViewModel> {
        try NativeViewModels.shared.createStudySuggestion()
    }

    init() {
        connection.watch { viewModel in
            [
                viewModel.stateWatcher.observe { [weak self] state in self?.state = state },
                viewModel.actionWatcher.observe { [weak self] action in self?.handle(action) },
            ]
        }
    }

    func send(_ event: StudySuggestionUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    var hasViewModel: Bool {
        connection.hasViewModel
    }

    func clear() {
        connection.clear()
    }

    /// The shared snackbar would show behind this sheet: turning the suggestion on or off is already shown by the
    /// switch and its subtitle, so VoiceOver reads it, and a blocked mode gets an alert.
    private func handle(_ action: StudySuggestionUiAction) {
        guard let snackbar = action as? StudySuggestionUiActionShowSnackbar,
              let message = StudySuggestionMessageKind(snackbar.message) else { return }
        if message == .modeBlocked {
            isModeBlockedShown = true
        } else {
            let text = StudySuggestionText(localization: .current()).message(message)
            AccessibilityNotification.Announcement(text).post()
        }
    }
}

/// The study suggestion sheet: whether the day's study is offered after its last chapter, how, and syncing it.
struct StudySuggestionView: View {
    @Bindable var model: StudySuggestionScreenModel
    @State private var localization = NativeLocalization.current()

    var body: some View {
        let strings = StudySuggestionText(localization: localization)
        let preferences = PreferencesText(localization: localization)
        SheetNavigation(
            title: strings.text("title"),
            doneTitle: strings.text("done"),
            onDone: { model.send(StudySuggestionUiEventOnDismiss.shared) }
        ) {
            Form {
                Section {
                    Label(strings.text("scope_note"), systemImage: "book")
                        .foregroundStyle(.tint)
                    Text(strings.text("description"))
                        .foregroundStyle(.secondary)
                }
                if let state = model.state,
                   let settings = NativeLoadable.shared.valueOrNull(loadable: state.settings) as? StudySuggestionSettingsModel {
                    StudySuggestionSettingsSections(settings: settings, strings: strings, onEvent: model.send)
                } else {
                    Section {
                        ProgressView()
                            .frame(maxWidth: .infinity)
                    }
                }
                Section {
                    SyncAcrossDevicesToggle(
                        title: preferences.text("sync_title"),
                        isOn: model.state?.isSyncEnabled ?? false,
                        isLoggedIn: model.state?.isLoggedIn ?? false,
                        onToggle: { model.send(StudySuggestionUiEventSyncToggleClicked(isNewValueOn: $0)) },
                        onBlockedTap: { model.send(StudySuggestionUiEventSyncToggleBlockedClicked.shared) }
                    )
                } footer: {
                    Text(strings.text("sync_description"))
                }
            }
        }
        .alert(strings.message(.modeBlocked), isPresented: $model.isModeBlockedShown) {
            Button(strings.text("ok"), role: .cancel) {}
        }
        .environment(\.locale, localization.locale)
        .followingAppLanguage($localization)
    }
}

private struct StudySuggestionSettingsSections: View {
    private let disabledModesOpacity = 0.45

    let settings: StudySuggestionSettingsModel
    let strings: StudySuggestionText
    let onEvent: (StudySuggestionUiEvent) -> Void

    var body: some View {
        Section {
            Toggle(isOn: Binding(
                get: { settings.isEnabled },
                set: { onEvent(StudySuggestionUiEventOnToggleClick(isNewValueOn: $0)) }
            )) {
                VStack(alignment: .leading, spacing: 2) {
                    Text(strings.text("toggle_title"))
                    Text(strings.text(settings.isEnabled ? "toggle_subtitle_on" : "toggle_subtitle_off"))
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                }
            }
            .tint(.accentColor)
        }
        Section(strings.text("how_it_appears")) {
            ForEach(StudySuggestionMode.entries, id: \.self) { mode in
                if let kind = StudySuggestionModeKind(mode) {
                    modeRow(mode: mode, kind: kind)
                }
            }
        }
    }

    // With the suggestion off the modes stay tappable, so the tap can explain why they can't be chosen.
    private func modeRow(mode: StudySuggestionMode, kind: StudySuggestionModeKind) -> some View {
        let isSelected = settings.mode == mode
        let event: StudySuggestionUiEvent = if settings.isEnabled {
            StudySuggestionUiEventOnModeClick(mode: mode)
        } else {
            StudySuggestionUiEventOnBlockedModeClick.shared
        }
        return Button {
            onEvent(event)
        } label: {
            HStack(spacing: 14) {
                Image(systemName: strings.modeSymbol(kind))
                    .font(.title2)
                    .foregroundStyle(.tint)
                    .frame(width: 32)
                    .accessibilityHidden(true)
                VStack(alignment: .leading, spacing: 3) {
                    Text(strings.modeTitle(kind))
                        .fontWeight(.semibold)
                    Text(strings.modeDescription(kind))
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                }
                Spacer(minLength: 0)
                if isSelected {
                    Image(systemName: "checkmark")
                        .fontWeight(.semibold)
                        .foregroundStyle(Color.accentColor)
                        .accessibilityHidden(true)
                }
            }
            .contentShape(Rectangle())
            .opacity(settings.isEnabled ? 1 : disabledModesOpacity)
        }
        .choiceRowButtonStyle()
        .foregroundStyle(.primary)
        .accessibilityAddTraits(isSelected ? .isSelected : [])
    }
}

/// Builds the study suggestion sheet with its own screen model.
enum StudySuggestionScreens {
    static func studySuggestion() -> any NativeSheetScreen {
        let model = StudySuggestionScreenModel()
        let screen = SwiftUISheetScreen(
            rootView: StudySuggestionView(model: model),
            onUserDismiss: viewModelDismissal(hasViewModel: model.hasViewModel) {
                model.send(StudySuggestionUiEventOnDismiss.shared)
            },
            onDispose: model.clear
        )
        screen.profilePaneKind = .studySuggestion
        return screen
    }
}
