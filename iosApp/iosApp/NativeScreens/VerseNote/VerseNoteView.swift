import Observation
import Shared
import SwiftUI

/// Keeps the verse note ViewModel for the sheet's lifetime, follows its state, and owns the note's text.
@Observable
final class VerseNoteScreenModel {
    private(set) var state: VerseNoteUiState? = nil
    /// What the editor shows: the saved note until the user types, then only what they type.
    private(set) var text = ""

    @ObservationIgnored private let connection: ViewModelConnection<VerseNoteViewModel>
    @ObservationIgnored private var isTextEdited = false

    init(route: VerseNoteNavRoute) {
        connection = ViewModelConnection { try NativeViewModels.shared.createVerseNote(route: route) }
        connection.watch { viewModel in
            [viewModel.stateWatcher.observe { [weak self] state in self?.receive(state) }]
        }
    }

    /// Typed text that isn't blank, as the shared Save button asks.
    var canSave: Bool {
        !text.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
    }

    func edit(_ newText: String) {
        guard newText != text else { return }
        isTextEdited = true
        text = newText
        send(VerseNoteUiEventOnTextChange(text: newText))
    }

    func send(_ event: VerseNoteUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    var hasViewModel: Bool {
        connection.hasViewModel
    }

    func clear() {
        connection.clear()
    }

    /// The saved note arrives once it loads; after the user typed, the ViewModel keeps their text and so does this.
    private func receive(_ state: VerseNoteUiState) {
        self.state = state
        if !isTextEdited {
            text = state.text
        }
    }
}

/// The verse note sheet: the passage and its text, the editor, and the buttons to save or delete the note.
struct VerseNoteView: View {
    private let quoteLineLimit = 3
    private let editorMinHeight: CGFloat = 160

    let model: VerseNoteScreenModel
    /// Read once: the app language can't change while the sheet covers the app.
    @State private var localization = NativeLocalization.current()
    @State private var bookNames: [String: String] = [:]
    @FocusState private var isEditorFocused: Bool
    /// The confirmation the user already answered, so it doesn't come back before the ViewModel closes it.
    @State private var isDeleteAnswered = false

    var body: some View {
        let strings = VerseNoteText(localization: localization)
        NavigationStack {
            Form {
                if let state = model.state {
                    passageSection(state: state)
                }
                Section {
                    TextField(
                        strings.text("placeholder"),
                        text: Binding(get: { model.text }, set: model.edit),
                        axis: .vertical
                    )
                    .lineLimit(6...)
                    .frame(minHeight: editorMinHeight, alignment: .top)
                    .focused($isEditorFocused)
                }
                if model.state?.isExisting == true {
                    Section {
                        Button(role: .destructive) {
                            model.send(VerseNoteUiEventOnDeleteClick.shared)
                        } label: {
                            Label(strings.text("delete"), systemImage: "trash")
                        }
                    }
                }
            }
            .navigationTitle(strings.text(model.state?.isExisting == true ? "edit_title" : "title"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(strings.text("delete_cancel")) {
                        model.send(VerseNoteUiEventOnDismiss.shared)
                    }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button(strings.text("save")) {
                        model.send(VerseNoteUiEventOnSaveClick.shared)
                    }
                    .disabled(!model.canSave)
                }
            }
        }
        .alert(deleteTitle(strings), isPresented: deleteBinding) {
            Button(strings.text("delete_confirm"), role: .destructive) {
                isDeleteAnswered = true
                model.send(VerseNoteUiEventOnDeleteConfirm.shared)
            }
            Button(strings.text("delete_cancel"), role: .cancel) {
                isDeleteAnswered = true
                model.send(VerseNoteUiEventOnDeleteCancel.shared)
            }
        } message: {
            Text(strings.text("delete_body"))
        }
        .onChange(of: model.state?.isDeleteConfirmationVisible == true) { _, isVisible in
            if !isVisible { isDeleteAnswered = false }
        }
        .onAppear { isEditorFocused = true }
        .environment(\.locale, localization.locale)
        .task {
            // Runs on the main actor, which Kotlin suspend functions called from Swift require.
            // On a failure the reference shows without its book instead of the sheet failing.
            do {
                bookNames = try await NativeBookNames.shared.load()
            } catch {
                dlog("Failed to load the book names: \(error)", tag: "VERSE_NOTE")
            }
        }
    }

    private func passageSection(state: VerseNoteUiState) -> some View {
        Section {
            if !state.quote.isEmpty {
                Text(state.quote)
                    .font(.system(.subheadline, design: .serif).italic())
                    .lineLimit(quoteLineLimit)
                    .textSelection(.enabled)
            }
        } header: {
            Text(reference(state))
                .textCase(nil)
        }
    }

    private func reference(_ state: VerseNoteUiState) -> String {
        AnnotationsText.reference(
            bookName: bookNames[state.bookId.name] ?? "",
            chapterNumber: state.chapterNumber,
            verseNumbers: state.verseNumbers
        )
    }

    private func deleteTitle(_ strings: VerseNoteText) -> String {
        guard let state = model.state else { return "" }
        return strings.format("delete_title", reference(state))
    }

    /// The alert's buttons send their own events; this only keeps it closed until the ViewModel catches up.
    private var deleteBinding: Binding<Bool> {
        Binding(
            get: { model.state?.isDeleteConfirmationVisible == true && !isDeleteAnswered },
            set: { isShowing in
                if !isShowing { isDeleteAnswered = true }
            }
        )
    }
}

/// Maps the verse note sheet's state to text in the in-app language.
struct VerseNoteText: Equatable, LocalizedStringTable {
    static let table = "VerseNote"

    let localization: NativeLocalization
}
