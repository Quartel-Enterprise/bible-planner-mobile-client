import Shared
import SwiftUI

/// The conversation history as a sheet: conversations grouped by day or month, a search, and each one's rename and
/// delete from a swipe or a long press.
struct ChatHistoryView: View {
    let model: ChatScreenModel
    let strings: ChatText

    /// What the rename alert's field shows; sent to the ViewModel when the rename is confirmed.
    @State private var renameText = ""

    var body: some View {
        NavigationStack {
            content
                .searchable(
                    text: Binding(get: { model.historyQuery }, set: model.editHistoryQuery),
                    prompt: Text(strings.text("search_conversations"))
                )
                .navigationTitle(strings.text("conversations"))
                .navigationBarTitleDisplayMode(.inline)
                .toolbar {
                    ToolbarItem(placement: .cancellationAction) {
                        Button(strings.text("close")) {
                            model.send(ChatUiEventOnHistoryDismiss.shared)
                        }
                    }
                    ToolbarItem(placement: .primaryAction) {
                        Button {
                            model.send(ChatUiEventOnNewConversationClick.shared)
                        } label: {
                            Label(strings.text("new_conversation"), systemImage: "square.and.pencil")
                        }
                    }
                }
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
                .onChange(of: model.state?.history.renamingId, initial: true) { _, renamingId in
                    if renamingId != nil { renameText = model.state?.history.renameDraft ?? "" }
                }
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
        if let history = model.state?.history, !history.groups.isEmpty {
            List {
                ForEach(history.groups, id: \.bucketKey) { group in
                    Section(strings.bucketTitle(group.bucket)) {
                        ForEach(group.conversations, id: \.id) { conversation in
                            ChatHistoryRow(conversation: conversation, strings: strings, onEvent: model.send)
                        }
                    }
                }
            }
            .listStyle(.insetGrouped)
        } else if model.state?.history.hasConversations == true {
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
            get: { model.state?.history.renamingId != nil },
            set: { isShowing in
                if !isShowing, model.state?.history.renamingId != nil {
                    model.send(ChatUiEventOnRenameCancel.shared)
                }
            }
        )
    }

    private var deleteBinding: Binding<Bool> {
        Binding(
            get: { model.state?.history.deletingId != nil },
            set: { isShowing in
                if !isShowing, model.state?.history.deletingId != nil {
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
                        Text(verbatim: preview)
                            .font(.subheadline)
                            .foregroundStyle(.secondary)
                            .lineLimit(1)
                    }
                }
                Spacer(minLength: 8)
                Text(strings.dates.relativeTime(conversation.relativeTime))
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
        }
        .listRowBackground(conversation.isActive ? Color.accentColor.opacity(0.15) : nil)
        .accessibilityAddTraits(conversation.isActive ? .isSelected : [])
        .swipeActions(edge: .trailing) {
            Button(action: delete) {
                Label(strings.text("delete"), systemImage: "trash")
            }
            .tint(.red)
            Button(action: rename) {
                Label(strings.text("rename"), systemImage: "pencil")
            }
            .tint(.indigo)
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

extension ChatConversationGroupUiModel {
    /// A stable identity for the group's section, since the bucket is a Kotlin sealed type.
    var bucketKey: String {
        ChatText.bucketKey(bucket)
    }
}
