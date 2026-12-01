import Shared
import SwiftUI

/// The bar under the thread: the suggestion bar once the thread has messages, then the field and its send button, the
/// subscribe button once the free questions run out, or the wait after too many questions in a row; and the free
/// questions left.
struct ChatComposer: View {
    let model: ChatScreenModel
    let state: ChatUiState
    let strings: ChatText

    var body: some View {
        let mode = ChatInputModeKind(state.inputMode)
        VStack(spacing: 8) {
            if state.showSuggestionBar {
                ChatSuggestionBar(
                    suggestions: state.suggestions,
                    isExpanded: state.isSuggestionBarExpanded,
                    strings: strings,
                    onEvent: model.send
                )
            }
            switch mode {
            case .enabled:
                inputRow
            case .cooldown:
                Button {} label: {
                    Label(strings.format("cooldown_input", Int(state.cooldownSeconds)), systemImage: "hourglass")
                        .monospacedDigit()
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(.bordered)
                .controlSize(.large)
                .disabled(true)
            case .locked:
                Button {
                    model.send(ChatUiEventOnSubscribeClick.shared)
                } label: {
                    Label(strings.text("locked_input"), systemImage: "lock.fill")
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(.borderedProminent)
                .controlSize(.large)
            }
            if let quota = state.quota, mode != .locked {
                Label(strings.freeQuestionsLeft(quota), systemImage: "bolt.fill")
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
        }
        .frame(maxWidth: ChatLayout.contentMaxWidth)
        .padding(.horizontal, 12)
        .padding(.vertical, 8)
        .frame(maxWidth: .infinity)
        .background(.bar)
    }

    private var inputRow: some View {
        HStack(alignment: .bottom, spacing: 8) {
            TextField(
                strings.inputPlaceholder(contextLabel: state.contextLabel),
                text: Binding(get: { model.input }, set: model.editInput),
                axis: .vertical
            )
            .lineLimit(1...5)
            #if os(iOS)
            .textInputAutocapitalization(.sentences)
            #endif
            .padding(.horizontal, 14)
            .padding(.vertical, 9)
            .background(
                Color(uiColor: .secondarySystemBackground),
                in: RoundedRectangle(cornerRadius: 20, style: .continuous)
            )
            Button {
                model.send(ChatUiEventOnSendClick.shared)
            } label: {
                Image(systemName: "arrow.up.circle.fill")
                    .font(.system(size: 34))
            }
            // The ViewModel ignores a blank question or one sent while an answer streams; the button says so.
            .disabled(!canSend)
            .accessibilityLabel(strings.text("send"))
        }
    }

    private var canSend: Bool {
        !state.isAnswering && !model.input.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
    }
}

/// The suggestions left once the thread has messages, folded into one row that opens on a tap.
private struct ChatSuggestionBar: View {
    /// Up to this many rows show without scrolling; more scroll inside a fixed height.
    private static let rowsWithoutScrolling = 3
    private static let scrollingHeight: CGFloat = 186

    let suggestions: [String]
    let isExpanded: Bool
    let strings: ChatText
    let onEvent: (any ChatUiEvent) -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            Button {
                onEvent(ChatUiEventOnSuggestionBarToggle.shared)
            } label: {
                HStack(spacing: 8) {
                    Image(systemName: "lightbulb")
                        .foregroundStyle(.tint)
                    Text(strings.suggestionBarTitle(count: suggestions.count))
                        .font(.subheadline.weight(.medium))
                        .foregroundStyle(Color.primary)
                    Spacer(minLength: 0)
                    Image(systemName: "chevron.down")
                        .font(.footnote.weight(.semibold))
                        .foregroundStyle(.secondary)
                        .rotationEffect(.degrees(isExpanded ? 180 : 0))
                }
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityHint(strings.text(isExpanded ? "collapse" : "expand"))
            if isExpanded {
                if suggestions.count > Self.rowsWithoutScrolling {
                    ScrollView {
                        rows
                    }
                    .frame(height: Self.scrollingHeight)
                } else {
                    rows
                }
            }
        }
        .padding(10)
        .background(
            Color(uiColor: .secondarySystemBackground),
            in: RoundedRectangle(cornerRadius: 14, style: .continuous)
        )
        .animation(.default, value: isExpanded)
    }

    private var rows: some View {
        VStack(spacing: 6) {
            ForEach(suggestions, id: \.self) { suggestion in
                ChatSuggestionButton(suggestion: suggestion, onEvent: onEvent)
            }
        }
    }
}
