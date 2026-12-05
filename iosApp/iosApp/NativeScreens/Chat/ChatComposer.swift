import Shared
import SwiftUI

/// What floats under the thread: the suggestion bar once the thread has messages, then the field with its send button
/// beside it, the subscribe button once the free questions run out, or the wait after too many questions in a row;
/// and the free questions left. It sits over a fade of the thread rather than on a bar.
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
                Label(strings.format("cooldown_input", Int(state.cooldownSeconds)), systemImage: "hourglass")
                    .font(.subheadline)
                    .monospacedDigit()
                    .foregroundStyle(.secondary)
                    .frame(maxWidth: .infinity, minHeight: ChatComposerMetrics.controlHeight)
                    .background(.fill.tertiary, in: Capsule())
                    // The fill is translucent, and the fade above the quota is not opaque yet.
                    .background(ChatLayout.background, in: Capsule())
            case .locked:
                // The one filled control here: the send button is gone with the field.
                Button {
                    model.send(ChatUiEventOnSubscribeClick.shared)
                } label: {
                    Label(strings.text("locked_input"), systemImage: "lock.fill")
                        .fontWeight(.semibold)
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(.borderedProminent)
                .buttonBorderShape(.capsule)
                .controlSize(.large)
            }
            if let quota = state.quota, mode != .locked {
                Label(strings.freeQuestionsLeft(quota), systemImage: "bolt")
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
            }
        }
        .padding(.horizontal, 16)
        .padding(.top, 16)
        .padding(.bottom, 8)
        .frame(maxWidth: ChatLayout.contentMaxWidth)
        .frame(maxWidth: .infinity)
        .bottomFadeBackground(ChatLayout.background, opaqueFrom: 0.45)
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
            #else
            .textFieldStyle(.plain)
            #endif
            .padding(.horizontal, 16)
            .padding(.vertical, ChatComposerMetrics.fieldVerticalPadding)
            .frame(minHeight: ChatComposerMetrics.controlHeight)
            .chatFieldBackground()
            Button {
                model.send(ChatUiEventOnSendClick.shared)
            } label: {
                // Drawn by hand: a bordered prominent circle sizes itself from its label, and this one is the
                // field's height, a full touch target on iOS.
                Image(systemName: "arrow.up")
                    .font(.body.weight(.semibold))
                    .foregroundStyle(.white)
                    .frame(width: ChatComposerMetrics.controlHeight, height: ChatComposerMetrics.controlHeight)
                    .background(Color.accentColor, in: Circle())
                    .contentShape(Circle())
            }
            .buttonStyle(.plain)
            // The ViewModel ignores a blank question or one sent while an answer streams; the button says so.
            .opacity(canSend ? 1 : 0.38)
            .disabled(!canSend)
            .accessibilityLabel(strings.text("send"))
        }
    }

    private var canSend: Bool {
        !state.isAnswering && !model.input.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
    }
}

/// The field and the send button share a height, so they line up as one row: a touch target on iOS, a control on
/// the Mac.
private enum ChatComposerMetrics {
    #if os(iOS)
    static let controlHeight: CGFloat = 44
    static let fieldVerticalPadding: CGFloat = 10
    #else
    static let controlHeight: CGFloat = 30
    static let fieldVerticalPadding: CGFloat = 6
    #endif
}

private extension View {
    /// The field floats as a glass capsule on iOS, a control over the thread. A Mac text field is a bordered one on
    /// the window's background.
    @ViewBuilder
    func chatFieldBackground() -> some View {
        #if os(iOS)
        glassCard(cornerRadius: 22)
        #else
        background(Color(nsColor: .textBackgroundColor), in: RoundedRectangle(cornerRadius: 15))
            .overlay(RoundedRectangle(cornerRadius: 15).strokeBorder(Color(nsColor: .separatorColor)))
        #endif
    }
}

/// The suggestions left once the thread has messages, folded into one row that opens on a tap.
private struct ChatSuggestionBar: View {
    /// Up to this many rows show without scrolling; more scroll inside a fixed height.
    private static let rowsWithoutScrolling = 3
    private static let scrollingHeight: CGFloat = 150

    let suggestions: [String]
    let isExpanded: Bool
    let strings: ChatText
    let onEvent: (any ChatUiEvent) -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            Button {
                onEvent(ChatUiEventOnSuggestionBarToggle.shared)
            } label: {
                HStack(spacing: 8) {
                    Image(systemName: "lightbulb")
                        .foregroundStyle(.secondary)
                    Text(strings.suggestionBarTitle(count: suggestions.count))
                        .font(.subheadline.weight(.semibold))
                        .foregroundStyle(Color.primary)
                    Spacer(minLength: 0)
                    Image(systemName: "chevron.down")
                        .font(.footnote.weight(.semibold))
                        .foregroundStyle(.secondary)
                        .rotationEffect(.degrees(isExpanded ? 180 : 0))
                }
                .padding(.horizontal, 14)
                .frame(minHeight: 40)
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
        .background(GroupedCard.background, in: RoundedRectangle(cornerRadius: 20, style: .continuous))
        // The bar sits where the fade is still clear: the Mac's card fill is translucent and would show the thread.
        .background(ChatLayout.background, in: RoundedRectangle(cornerRadius: 20, style: .continuous))
        .animation(.default, value: isExpanded)
    }

    private var rows: some View {
        VStack(spacing: 0) {
            ForEach(suggestions, id: \.self) { suggestion in
                ChatSuggestionButton(suggestion: suggestion, isChip: false, onEvent: onEvent)
            }
        }
        .padding(.bottom, 6)
    }
}
