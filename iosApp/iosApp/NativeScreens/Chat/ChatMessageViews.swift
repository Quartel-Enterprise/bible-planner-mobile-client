import Shared
import SwiftUI

/// One message of the thread: the user's on the trailing side in the accent color, the assistant's on the leading
/// side, with a caret while its answer streams. The AI writes plain text, so nothing reads as Markdown.
struct ChatBubble: View {
    let text: String
    let isFromUser: Bool
    let isStreaming: Bool

    var body: some View {
        content
            .font(.body)
            .foregroundStyle(isFromUser ? Color.white : Color.primary)
            .textSelection(.enabled)
            .padding(.horizontal, 14)
            .padding(.vertical, 10)
            .background(
                isFromUser ? Color.accentColor : Color(uiColor: .secondarySystemBackground),
                in: RoundedRectangle(cornerRadius: ChatLayout.bubbleCornerRadius, style: .continuous)
            )
            .frame(maxWidth: .infinity, alignment: isFromUser ? .trailing : .leading)
            .padding(isFromUser ? Edge.Set.leading : Edge.Set.trailing, 40)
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
            Text(strings.text("thinking"))
                .foregroundStyle(.secondary)
        }
        .padding(.horizontal, 14)
        .padding(.vertical, 10)
        .background(
            Color(uiColor: .secondarySystemBackground),
            in: RoundedRectangle(cornerRadius: ChatLayout.bubbleCornerRadius, style: .continuous)
        )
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
        VStack(alignment: .leading, spacing: 8) {
            HStack(spacing: 8) {
                Image(systemName: kind == .rateLimited ? "clock" : "wifi.slash")
                    .foregroundStyle(kind == .rateLimited ? Color.accentColor : Color.red)
                Text(strings.failureTitle(kind))
                    .font(.subheadline.weight(.semibold))
            }
            Text(strings.failureMessage(kind))
                .font(.footnote)
                .foregroundStyle(.secondary)
            if kind == .rateLimited, cooldownSeconds > 0 {
                Label(strings.format("rate_limit_countdown", cooldownSeconds), systemImage: "hourglass")
                    .font(.footnote.monospacedDigit())
                    .foregroundStyle(.secondary)
                    .contentTransition(.numericText())
            } else {
                Button(action: onRetry) {
                    Label(strings.text("retry"), systemImage: "arrow.clockwise")
                }
                .buttonStyle(.borderedProminent)
                .controlSize(.small)
            }
        }
        .padding(14)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(
            Color(uiColor: .secondarySystemBackground),
            in: RoundedRectangle(cornerRadius: ChatLayout.bubbleCornerRadius, style: .continuous)
        )
        .padding(.trailing, 24)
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
                .font(.caption.weight(.semibold))
                .foregroundStyle(.secondary)
                .accessibilityAddTraits(.isHeader)
            ForEach(suggestions, id: \.self) { suggestion in
                ChatSuggestionButton(suggestion: suggestion, onEvent: onEvent)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

/// A suggested question, in the thread before the first message or in the composer's suggestion bar after it.
struct ChatSuggestionButton: View {
    let suggestion: String
    let onEvent: (any ChatUiEvent) -> Void

    var body: some View {
        Button {
            onEvent(ChatUiEventOnSuggestionClick(suggestion: suggestion))
        } label: {
            HStack(alignment: .top, spacing: 10) {
                Text(verbatim: suggestion)
                    .multilineTextAlignment(.leading)
                    .lineLimit(3)
                    .foregroundStyle(Color.primary)
                Spacer(minLength: 0)
                Image(systemName: "arrow.up.right")
                    .font(.footnote.weight(.semibold))
                    .foregroundStyle(.tint)
            }
            .font(.subheadline)
            .padding(.horizontal, 12)
            .padding(.vertical, 10)
            .background(
                Color(uiColor: .tertiarySystemFill),
                in: RoundedRectangle(cornerRadius: 12, style: .continuous)
            )
        }
        .buttonStyle(.plain)
    }
}
