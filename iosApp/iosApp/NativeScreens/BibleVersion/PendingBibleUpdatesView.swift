import Observation
import Shared
import SwiftUI

/// Keeps the pending Bible updates ViewModel for the sheet's lifetime and follows the versions it offers to update.
@Observable
final class PendingBibleUpdatesScreenModel {
    /// Nil until the updates load; the ViewModel closes the prompt when they come back empty.
    private(set) var items: [PendingBibleUpdateItem]? = nil
    /// Set by the update and cancel buttons and a swipe down: the ViewModel pops the sheet once it's done, so a second
    /// close (one tap after the other, or a swipe while updating) would pop the screen below.
    private(set) var isClosing = false

    @ObservationIgnored private let connection = ViewModelConnection<PendingBibleUpdatesViewModel> {
        try NativeViewModels.shared.createPendingBibleUpdates()
    }

    init() {
        connection.watch { viewModel in
            // A List in a generic reaches Swift as an NSArray; the watcher only sends the loaded list.
            [viewModel.pendingUpdatesWatcher.observe { [weak self] items in
                self?.items = (items as? [PendingBibleUpdateItem]) ?? []
            }]
        }
    }

    func send(_ event: PendingBibleUpdatesUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    func update() {
        close(with: PendingBibleUpdatesUiEventOnUpdateClick.shared)
    }

    func dismiss() {
        close(with: PendingBibleUpdatesUiEventOnDismissClick.shared)
    }

    var hasViewModel: Bool {
        connection.hasViewModel
    }

    func clear() {
        connection.clear()
    }

    private func close(with event: PendingBibleUpdatesUiEvent) {
        guard !isClosing else { return }
        isClosing = true
        send(event)
    }
}

/// Offers the new revisions of downloaded versions, each one checked to update unless the user unchecks it.
struct PendingBibleUpdatesView: View {
    let model: PendingBibleUpdatesScreenModel
    @State private var localization = NativeLocalization.current()

    var body: some View {
        let strings = BibleVersionText(localization: localization)
        let items = model.items ?? []
        let selectedCount = items.filter(\.isSelected).count
        NavigationStack {
            List {
                Section {
                    if model.items == nil {
                        // The updates load right after the sheet opens.
                        ProgressView()
                            .frame(maxWidth: .infinity)
                    }
                    ForEach(items, id: \.id) { item in
                        PendingBibleUpdateRow(item: item, strings: strings) {
                            model.send(PendingBibleUpdatesUiEventOnToggleVersion(id: item.id))
                        }
                    }
                } footer: {
                    Text(strings.text("updates_description"))
                }
            }
            .navigationTitle(strings.text(items.count > 1 ? "updates_available" : "update_available"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(strings.text("cancel"), action: model.dismiss)
                        .disabled(model.isClosing)
                }
            }
            .safeAreaInset(edge: .bottom) {
                Button(action: model.update) {
                    Label(strings.updateTitle(selectedCount: selectedCount), systemImage: "arrow.triangle.2.circlepath")
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(.borderedProminent)
                .controlSize(.large)
                .disabled(selectedCount == 0 || model.isClosing)
                .padding()
            }
        }
        .environment(\.locale, localization.locale)
        .followingAppLanguage($localization)
    }
}

private struct PendingBibleUpdateRow: View {
    let item: PendingBibleUpdateItem
    let strings: BibleVersionText
    let onToggle: () -> Void

    var body: some View {
        Button(action: onToggle) {
            HStack(spacing: 12) {
                Image(systemName: item.isSelected ? "checkmark.circle.fill" : "circle")
                    .foregroundStyle(item.isSelected ? Color.accentColor : Color.secondary)
                    .font(.title3)
                    .accessibilityHidden(true)
                BibleVersionAbbreviation(versionId: item.id, isSelected: false)
                VStack(alignment: .leading, spacing: 2) {
                    Text(item.name)
                        .fontWeight(.semibold)
                    if let size = item.size?.int64Value {
                        Text(strings.sizeText(size))
                            .font(.subheadline)
                            .foregroundStyle(.secondary)
                    }
                }
                Spacer(minLength: 0)
            }
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(item.isSelected ? .isSelected : [])
    }
}
