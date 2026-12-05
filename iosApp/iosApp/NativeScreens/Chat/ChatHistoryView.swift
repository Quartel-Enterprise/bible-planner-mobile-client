import Shared
import SwiftUI

/// The conversation history as a sheet: conversations grouped by day or month, a search, and each one's rename and
/// delete from a swipe or a long press.
struct ChatHistoryView: View {
    let model: ChatScreenModel
    /// Only the history, not the whole state, so a streamed answer's tokens don't redraw the sheet.
    let history: ChatHistoryUiState
    let strings: ChatText

    var body: some View {
        NavigationStack {
            ChatHistoryList(model: model, history: history, strings: strings)
                .searchable(
                    text: model.historyQueryBinding,
                    prompt: Text(strings.text("search_conversations"))
                )
                .navigationTitle(strings.text("conversations"))
                .inlineNavigationTitle()
                .toolbar {
                    ToolbarItem(placement: .cancellationAction) {
                        Button {
                            model.send(ChatUiEventOnHistoryDismiss.shared)
                        } label: {
                            Image(systemName: "xmark")
                        }
                        .accessibilityLabel(strings.text("close"))
                    }
                    ToolbarItem(placement: .primaryAction) {
                        Button {
                            model.send(ChatUiEventOnNewConversationClick.shared)
                        } label: {
                            Label(strings.text("new_conversation"), systemImage: "square.and.pencil")
                        }
                    }
                }
        }
    }
}

/// The conversation history as a column beside the thread, on a screen wide enough for both: its title, a search
/// field of its own (the bar's belongs to the thread) and the same list as the sheet.
struct ChatHistoryColumn: View {
    let model: ChatScreenModel
    let history: ChatHistoryUiState
    let strings: ChatText

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text(strings.text("conversations"))
                .font(.title2.bold())
                .accessibilityAddTraits(.isHeader)
                .padding(.horizontal, 16)
            HStack(spacing: 8) {
                Image(systemName: "magnifyingglass")
                    .foregroundStyle(.secondary)
                    .accessibilityHidden(true)
                TextField(strings.text("search_conversations"), text: model.historyQueryBinding)
                .textFieldStyle(.plain)
                #if os(iOS)
                .textInputAutocapitalization(.never)
                #else
                .onExitCommand { model.editHistoryQuery("") }
                #endif
                .autocorrectionDisabled()
                // The system search field's clear button, which a plain field doesn't have.
                if !model.historyQuery.isEmpty {
                    Button {
                        model.editHistoryQuery("")
                    } label: {
                        Image(systemName: "xmark.circle.fill")
                            .foregroundStyle(Color.secondary)
                    }
                    .buttonStyle(.plain)
                    .accessibilityLabel(strings.text("clear_search"))
                }
            }
            .font(.subheadline)
            .padding(.horizontal, 12)
            .frame(minHeight: 36)
            .background(.fill.tertiary, in: RoundedRectangle(cornerRadius: 10))
            .padding(.horizontal, 16)
            ChatHistoryList(model: model, history: history, strings: strings)
        }
        .padding(.top, 12)
    }
}

/// The conversations of the history, with the alerts that rename and delete one. Shared by the sheet and the column.
private struct ChatHistoryList: View {
    let model: ChatScreenModel
    let history: ChatHistoryUiState
    let strings: ChatText

    /// What the rename alert's field shows; sent to the ViewModel when the rename is confirmed.
    @State private var renameText = ""

    var body: some View {
        content
            .alert(strings.text("rename"), isPresented: renameBinding) {
                TextField(strings.text("rename"), text: $renameText)
                Button(strings.text("cancel"), role: .cancel) {
                    model.send(ChatUiEventOnRenameCancel.shared)
                }
                Button(strings.text("confirm_rename")) {
                    model.send(ChatUiEventOnRenameDraftChanged(title: renameText))
                    model.send(ChatUiEventOnRenameConfirm.shared)
                }
            }
            .onChange(of: history.renamingId, initial: true) { _, renamingId in
                if renamingId != nil { renameText = history.renameDraft }
            }
            .alert(strings.text("delete_confirmation"), isPresented: deleteBinding) {
                Button(strings.text("delete"), role: .destructive) {
                    model.send(ChatUiEventOnDeleteConfirm.shared)
                }
                Button(strings.text("cancel"), role: .cancel) {
                    model.send(ChatUiEventOnDeleteCancel.shared)
                }
            }
    }

    @ViewBuilder
    private var content: some View {
        if !history.groups.isEmpty {
            let currentYear = Calendar(identifier: .gregorian).component(.year, from: Date())
            List {
                ForEach(history.groups, id: \.bucketKey) { group in
                    Section(strings.bucketTitle(group.bucket, currentYear: currentYear)) {
                        ForEach(group.conversations, id: \.id) { conversation in
                            ChatHistoryRow(conversation: conversation, strings: strings, onEvent: model.send)
                        }
                    }
                }
            }
            .groupedList()
        } else if history.hasConversations {
            ContentUnavailableView(strings.text("no_conversations_found"), systemImage: "magnifyingglass")
        } else {
            ContentUnavailableView {
                Label(strings.text("no_conversations_title"), systemImage: "bubble.left.and.bubble.right")
            } description: {
                Text(strings.text("no_conversations_body"))
            }
        }
    }

    // MARK: Bindings

    /// The alert's buttons answer it before it closes; anything else that closes it cancels, so the ViewModel doesn't
    /// keep the rename or the removal pending. A cancel after an answer changes nothing.
    private var renameBinding: Binding<Bool> {
        Binding(
            get: { history.renamingId != nil },
            set: { isShowing in
                if !isShowing, history.renamingId != nil {
                    model.send(ChatUiEventOnRenameCancel.shared)
                }
            }
        )
    }

    private var deleteBinding: Binding<Bool> {
        Binding(
            get: { history.deletingId != nil },
            set: { isShowing in
                if !isShowing, history.deletingId != nil {
                    model.send(ChatUiEventOnDeleteCancel.shared)
                }
            }
        )
    }
}

/// A conversation of the history, opened on a tap; the open one is highlighted.
private struct ChatHistoryRow: View {
    let conversation: ChatConversationUiModel
    let strings: ChatText
    let onEvent: (any ChatUiEvent) -> Void

    var body: some View {
        Button {
            onEvent(ChatUiEventOnConversationClick(conversationId: conversation.id))
        } label: {
            HStack(alignment: .firstTextBaseline, spacing: 8) {
                VStack(alignment: .leading, spacing: 2) {
                    Text(verbatim: conversation.title)
                        .foregroundStyle(Color.primary)
                        .lineLimit(1)
                    if let preview = conversation.preview {
                        // The colors by name: inside a button, the hierarchical styles are shades of the tint.
                        Text(verbatim: preview)
                            .font(.subheadline)
                            .foregroundStyle(Color.secondary)
                            .lineLimit(1)
                    }
                }
                Spacer(minLength: 8)
                Text(strings.dates.relativeTime(conversation.relativeTime))
                    .font(.caption)
                    .foregroundStyle(Color.secondary)
            }
        }
        // The open conversation is selected, not accented: the neutral fill a selected row takes.
        .listRowBackground(conversation.isActive ? Color.primary.opacity(0.1) : nil)
        .accessibilityAddTraits(conversation.isActive ? .isSelected : [])
        .swipeActions(edge: .trailing) {
            Button(action: delete) {
                Label(strings.text("delete"), systemImage: "trash")
            }
            .tint(.red)
            Button(action: rename) {
                Label(strings.text("rename"), systemImage: "pencil")
            }
            .tint(.gray)
        }
        .contextMenu {
            Button(action: rename) {
                Label(strings.text("rename"), systemImage: "pencil")
            }
            Button(role: .destructive, action: delete) {
                Label(strings.text("delete"), systemImage: "trash")
            }
        }
    }

    private func rename() {
        onEvent(ChatUiEventOnRenameConversationClick(conversationId: conversation.id))
    }

    private func delete() {
        onEvent(ChatUiEventOnDeleteConversationClick(conversationId: conversation.id))
    }
}

private extension ChatScreenModel {
    /// The history search, for the sheet's system field and the column's own.
    var historyQueryBinding: Binding<String> {
        Binding(get: { self.historyQuery }, set: self.editHistoryQuery)
    }
}

extension ChatConversationGroupUiModel {
    /// A stable identity for the group's section, since the bucket is a Kotlin sealed type.
    var bucketKey: String {
        ChatText.bucketKey(bucket)
    }
}
