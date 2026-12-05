import Shared
import SwiftUI

/// One message of the thread: the user's on the trailing side on a light wash of the accent, the assistant's on the
/// leading side on a card, with a caret while its answer streams. Neither is filled with the accent, which the send
/// button keeps to itself. The AI writes plain text, so nothing reads as Markdown.
struct ChatBubble: View {
    /// The corner the bubble points with, toward whoever wrote it.
    private static let tailRadius: CGFloat = 4
    private static let userWashOpacity = 0.4

    let text: String
    let isFromUser: Bool
    let isStreaming: Bool

    var body: some View {
        content
            .font(.body)
            .foregroundStyle(.primary)
            .textSelection(.enabled)
            .padding(.horizontal, 14)
            .padding(.vertical, 10)
            .background(
                isFromUser ? Color.accentColor.opacity(Self.userWashOpacity) : GroupedCard.background,
                in: shape
            )
            .frame(maxWidth: .infinity, alignment: isFromUser ? .trailing : .leading)
            .padding(isFromUser ? Edge.Set.leading : Edge.Set.trailing, 40)
    }

    private var shape: UnevenRoundedRectangle {
        let radius = ChatLayout.bubbleCornerRadius
        return UnevenRoundedRectangle(
            topLeadingRadius: isFromUser ? radius : Self.tailRadius,
            bottomLeadingRadius: radius,
            bottomTrailingRadius: isFromUser ? Self.tailRadius : radius,
            topTrailingRadius: radius,
            style: .continuous
        )
    }

    private var content: Text {
        let message = Text(verbatim: text)
        guard isStreaming else { return message }
        return message + Text(verbatim: " ▌").foregroundStyle(Color.accentColor)
    }
}

/// Shown while the assistant works on an answer that hasn't started streaming.
struct ChatThinkingRow: View {
    let strings: ChatText

    var body: some View {
        HStack(spacing: 8) {
            ProgressView()
                .controlSize(.small)
                .tint(.accentColor)
            Text(strings.text("thinking"))
                .font(.subheadline)
                .foregroundStyle(.secondary)
        }
        .padding(4)
        .frame(maxWidth: .infinity, alignment: .leading)
        .accessibilityElement(children: .combine)
    }
}

/// A send that failed: offline with a retry, or rate limited with the seconds left before the retry comes back.
struct ChatFailureCard: View {
    let kind: ChatFailureKind
    let cooldownSeconds: Int
    let strings: ChatText
    let onRetry: () -> Void

    var body: some View {
        HStack(alignment: .top, spacing: 12) {
            Image(systemName: kind == .rateLimited ? "clock" : "wifi.slash")
                .font(.title3)
                .foregroundStyle(.secondary)
                .accessibilityHidden(true)
            VStack(alignment: .leading, spacing: 8) {
                Text(strings.failureTitle(kind))
                    .font(.body.bold())
                Text(strings.failureMessage(kind))
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
                if kind == .rateLimited, cooldownSeconds > 0 {
                    Text(strings.format("rate_limit_countdown", cooldownSeconds))
                        .font(.subheadline.weight(.semibold).monospacedDigit())
                        .foregroundStyle(.secondary)
                        .contentTransition(.numericText())
                        .padding(.horizontal, 12)
                        .padding(.vertical, 6)
                        .background(.fill.tertiary, in: Capsule())
                } else {
                    Button(action: onRetry) {
                        Text(strings.text("retry"))
                            .font(.subheadline.weight(.semibold))
                    }
                    .buttonStyle(.bordered)
                    .buttonBorderShape(.capsule)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .padding(16)
        .background(GroupedCard.background, in: RoundedRectangle(cornerRadius: 20, style: .continuous))
    }
}

/// The questions offered before the first message, each sent on a tap.
struct ChatSuggestionList: View {
    let suggestions: [String]
    let strings: ChatText
    let onEvent: (any ChatUiEvent) -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(strings.text("suggestions_label"))
                .font(.footnote.bold())
                .textCase(.uppercase)
                .kerning(0.6)
                .foregroundStyle(.secondary)
                .accessibilityAddTraits(.isHeader)
            ForEach(suggestions, id: \.self) { suggestion in
                ChatSuggestionButton(suggestion: suggestion, isChip: true, onEvent: onEvent)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

/// A suggested question: a hairline chip in the thread before the first message, or a plain row of the composer's
/// suggestion bar after it.
struct ChatSuggestionButton: View {
    private static let chipCornerRadius: CGFloat = 18

    let suggestion: String
    let isChip: Bool
    let onEvent: (any ChatUiEvent) -> Void

    var body: some View {
        Button {
            onEvent(ChatUiEventOnSuggestionClick(suggestion: suggestion))
        } label: {
            if isChip {
                label
                    .fontWeight(.medium)
                    .padding(.horizontal, 14)
                    .padding(.vertical, 9)
                    .overlay(
                        RoundedRectangle(cornerRadius: Self.chipCornerRadius, style: .continuous)
                            .strokeBorder(Color(uiColor: .separator))
                    )
                    .contentShape(RoundedRectangle(cornerRadius: Self.chipCornerRadius, style: .continuous))
            } else {
                HStack(spacing: 10) {
                    Image(systemName: "arrow.up.right")
                        .font(.footnote.weight(.semibold))
                        .foregroundStyle(.secondary)
                        .accessibilityHidden(true)
                    label
                    Spacer(minLength: 0)
                }
                .padding(.horizontal, 14)
                .padding(.vertical, 8)
                .contentShape(Rectangle())
            }
        }
        .buttonStyle(.plain)
    }

    private var label: some View {
        Text(verbatim: suggestion)
            .font(.subheadline)
            .multilineTextAlignment(.leading)
            .lineLimit(3)
            .foregroundStyle(Color.primary)
    }
}
