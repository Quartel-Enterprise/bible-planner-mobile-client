import Observation
import Shared
import SwiftUI

/// Keeps the Bible version ViewModel for the sheet's lifetime and follows its state.
@Observable
final class BibleVersionScreenModel {
    private(set) var state: BibleVersionsUiState? = nil

    @ObservationIgnored private let connection = ViewModelConnection<BibleVersionViewModel> {
        try NativeViewModels.shared.createBibleVersion()
    }

    init() {
        connection.watch { viewModel in
            [viewModel.stateWatcher.observe { [weak self] state in self?.state = state }]
        }
    }

    func send(_ event: BibleVersionUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    var hasViewModel: Bool {
        connection.hasViewModel
    }

    func clear() {
        connection.clear()
    }
}

/// The Bible version sheet: every version by language, to download, pause, update or delete it and to pick the
/// default one.
struct BibleVersionView: View {
    let model: BibleVersionScreenModel
    @State private var localization = NativeLocalization.current()

    var body: some View {
        let strings = BibleVersionText(localization: localization)
        SheetNavigation(
            title: strings.text("title"),
            doneTitle: strings.text("done"),
            onDone: { model.send(BibleVersionUiEventOnDismiss.shared) }
        ) {
            List {
                Section {
                    Text(strings.text("description"))
                        .foregroundStyle(.secondary)
                }
                content(strings: strings)
            }
        }
        .environment(\.locale, localization.locale)
        .followingAppLanguage($localization)
    }

    @ViewBuilder
    private func content(strings: BibleVersionText) -> some View {
        if let success = model.state as? BibleVersionsUiStateSuccess {
            let languageNames = PreferencesText(localization: localization)
            ForEach(success.languages, id: \.self) { language in
                Section(languageNames.languageName(language)) {
                    ForEach(success.data[language] ?? [], id: \.version.id) { bible in
                        BibleVersionRow(bible: bible, strings: strings, onEvent: model.send)
                    }
                }
            }
        } else if model.state is BibleVersionsUiStateError {
            Section {
                Text(strings.text("load_error"))
                Button(strings.text("try_again")) {
                    model.send(BibleVersionUiEventTryToDownloadBibleVersionsAgain.shared)
                }
            }
        } else {
            Section {
                ProgressView()
                    .frame(maxWidth: .infinity)
            }
        }
    }
}

/// One version: a tap makes it the default, and the buttons at the end act on its download.
private struct BibleVersionRow: View {
    let bible: BibleModel
    let strings: BibleVersionText
    let onEvent: (BibleVersionUiEvent) -> Void

    var body: some View {
        let id = bible.version.id
        let download = BibleDownloadKind(bible.downloadStatus)
        HStack(spacing: 12) {
            Button {
                onEvent(BibleVersionUiEventOnSelect(id: id))
            } label: {
                HStack(spacing: 12) {
                    Image(systemName: bible.isSelected ? "checkmark.circle.fill" : "circle")
                        .foregroundStyle(bible.isSelected ? Color.accentColor : Color.secondary)
                        .font(.title3)
                        .accessibilityHidden(true)
                    BibleVersionAbbreviation(versionId: id, isSelected: bible.isSelected)
                    VStack(alignment: .leading, spacing: 4) {
                        Text(bible.version.name)
                            .fontWeight(bible.isSelected ? .semibold : .regular)
                        Text(strings.status(
                            download,
                            hasPendingUpdate: bible.hasPendingUpdate,
                            size: bible.version.size?.int64Value
                        ))
                        .font(.caption)
                        .foregroundStyle(statusColor(download))
                        if let progress = download.progress {
                            ProgressView(value: progress)
                                .tint(download == .paused(progress: progress) ? Color.secondary : Color.accentColor)
                        }
                    }
                }
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityAddTraits(bible.isSelected ? .isSelected : [])
            Spacer(minLength: 0)
            actions(download: download, id: id)
        }
    }

    private func statusColor(_ download: BibleDownloadKind) -> Color {
        download == .downloaded && bible.hasPendingUpdate ? .accentColor : .secondary
    }

    @ViewBuilder
    private func actions(download: BibleDownloadKind, id: String) -> some View {
        switch download {
        case .notStarted:
            actionButton(strings.text("download"), systemImage: "arrow.down.circle") {
                onEvent(BibleVersionUiEventOnDownload(id: id))
            }
        case .downloaded:
            if bible.hasPendingUpdate {
                actionButton(strings.text("update"), systemImage: "arrow.triangle.2.circlepath") {
                    onEvent(BibleVersionUiEventOnUpdate(id: id))
                }
            } else {
                deleteButton(id: id)
            }
        case .downloading:
            deleteButton(id: id)
            actionButton(strings.text("pause"), systemImage: "pause.circle") {
                onEvent(BibleVersionUiEventOnPause(id: id))
            }
        case .paused:
            deleteButton(id: id)
            actionButton(strings.text("resume"), systemImage: "play.circle") {
                onEvent(BibleVersionUiEventOnResume(id: id))
            }
        }
    }

    private func deleteButton(id: String) -> some View {
        actionButton(strings.text("delete"), systemImage: "trash", tint: .secondary) {
            onEvent(BibleVersionUiEventOnDelete(id: id))
        }
    }

    private func actionButton(
        _ title: String,
        systemImage: String,
        tint: Color = .accentColor,
        action: @escaping () -> Void
    ) -> some View {
        Button(action: action) {
            Image(systemName: systemImage)
                .font(.title2)
                .foregroundStyle(tint)
        }
        .buttonStyle(.borderless)
        .accessibilityLabel(title)
    }
}

/// The version's short name in a rounded square, filled when it's the default version.
struct BibleVersionAbbreviation: View {
    private static let maxLength = 3
    private static let size: CGFloat = 36
    private static let cornerRadius: CGFloat = 10

    let versionId: String
    let isSelected: Bool

    var body: some View {
        Text(versionId.prefix(Self.maxLength).uppercased())
            .font(.caption.weight(.semibold))
            .foregroundStyle(isSelected ? Color.white : Color.accentColor)
            .frame(width: Self.size, height: Self.size)
            .background(
                isSelected ? Color.accentColor : Color.accentColor.opacity(0.15),
                in: RoundedRectangle(cornerRadius: Self.cornerRadius)
            )
            .accessibilityHidden(true)
    }
}
