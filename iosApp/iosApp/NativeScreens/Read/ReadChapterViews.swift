import Shared
import SwiftUI

/// The book's name over the chapter's big number, which opens each chapter of the text; listening marks either while
/// the narration reads it.
struct ReadChapterHeader: View {
    let chapter: ReadChapterUiModel
    let faces: ReaderFaces
    let spokenTarget: ListeningWordTargetKind?
    let strings: ReadText

    @ScaledMetric(relativeTo: .subheadline) private var bookNameSize: CGFloat = 15
    @ScaledMetric(relativeTo: .largeTitle) private var chapterNumberSize: CGFloat = 60

    var body: some View {
        VStack(spacing: 4) {
            Text(spoken(strings.bookName(chapter.chapter.bookId).uppercased(with: strings.locale), as: .chapterBook))
                .font(ReadTextStyle.displayFont(size: bookNameSize, faces: faces))
                .tracking(3)
                .foregroundStyle(.secondary)
            Text(spoken(chapter.chapter.chapterNumber.formatted(.number.locale(strings.locale)), as: .chapterNumber))
                .font(ReadTextStyle.displayFont(size: chapterNumberSize, faces: faces))
        }
        .multilineTextAlignment(.center)
        .frame(maxWidth: .infinity)
        .padding(.vertical, 24)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(strings.chapterTitle(bookId: chapter.chapter.bookId, chapterNumber: chapter.chapter.chapterNumber))
        .accessibilityAddTraits(.isHeader)
    }

    /// The narration reads the book's name and the chapter's number whole, so either is marked whole.
    private func spoken(_ text: String, as target: ListeningWordTargetKind) -> AttributedString {
        var attributed = AttributedString(text)
        if spokenTarget == target {
            ListeningWordStyle.apply(NSRange(location: 0, length: text.utf16.count), to: &attributed)
        }
        return attributed
    }
}

/// Opens the AI study of the chapter it ends; vertical reading names the chapter, since several follow each other.
struct ReadChapterStudyCard: View {
    let chapterLabel: String?
    let strings: ReadText
    let onTap: () -> Void

    var body: some View {
        Button(action: onTap) {
            HStack(spacing: 14) {
                Image(systemName: "sparkles")
                    .font(.title3)
                    .foregroundStyle(.tint)
                    .frame(width: 44, height: 44)
                    .background(Color.accentColor.opacity(0.14), in: RoundedRectangle(cornerRadius: 12))
                    .accessibilityHidden(true)
                VStack(alignment: .leading, spacing: 2) {
                    Text(strings.text("study_card_title"))
                        .font(.subheadline.weight(.semibold))
                        .foregroundStyle(.primary)
                    Text(subtitle)
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                }
                Spacer(minLength: 8)
                DisclosureChevron()
            }
            .padding(16)
            .background(Color(.secondarySystemBackground), in: RoundedRectangle(cornerRadius: 16))
            .overlay {
                RoundedRectangle(cornerRadius: 16)
                    .strokeBorder(Color.accentColor.opacity(0.3))
            }
            .contentShape(RoundedRectangle(cornerRadius: 16))
        }
        .buttonStyle(.plain)
    }

    private var subtitle: String {
        guard let chapterLabel else { return strings.text("study_card_subtitle") }
        return strings.format("study_card_subtitle_with_chapter", chapterLabel)
    }
}

/// Ends each chapter with its read button, between the chapter arrows in paged reading, where the next step is
/// the decision.
struct ReadChapterEndRow: View {
    private static let readButtonMaxWidth: CGFloat = 280

    let chapter: ReadChapterUiModel
    let suggestions: ReadNavigationSuggestionsModel?
    let strings: ReadText
    let onEvent: (any ReadUiEvent) -> Void

    var body: some View {
        HStack(alignment: .top, spacing: 12) {
            if let suggestions {
                captionedStep(suggestions.previous, isNext: false)
            }
            ReadStatusButton(isRead: chapter.isRead, strings: strings) {
                onEvent(
                    ReadUiEventToggleReadStatus(
                        bookId: chapter.chapter.bookId,
                        chapterNumber: chapter.chapter.chapterNumber
                    )
                )
            }
            .frame(maxWidth: Self.readButtonMaxWidth)
            .frame(maxWidth: .infinity)
            if let suggestions {
                captionedStep(suggestions.next, isNext: true)
            }
        }
        .padding(.vertical, 24)
    }

    private func captionedStep(_ suggestion: ReadNavigationSuggestionModel?, isNext: Bool) -> some View {
        VStack(spacing: 4) {
            ReadChapterStepButton(suggestion: suggestion, isNext: isNext, strings: strings, onEvent: onEvent)
            if let suggestion {
                // The button already reads the chapter to VoiceOver.
                Text(strings.chapterTitle(suggestion))
                    .font(.caption2)
                    .foregroundStyle(.secondary)
                    .multilineTextAlignment(.center)
                    .frame(maxWidth: 80)
                    .accessibilityHidden(true)
            }
        }
    }
}

/// The paged reader's bar: the chapter before, the listen button when listening is offered, the chapter's read button
/// and the chapter after.
struct ReadBottomBar<Listen: View>: View {
    let header: ReadHeaderUiModel
    let strings: ReadText
    let onEvent: (any ReadUiEvent) -> Void
    @ViewBuilder let listen: Listen

    var body: some View {
        HStack(spacing: 12) {
            ReadChapterStepButton(
                suggestion: header.navigationSuggestions.previous,
                isNext: false,
                strings: strings,
                onEvent: onEvent
            )
            listen
            ReadStatusButton(isRead: header.isChapterRead, strings: strings) {
                onEvent(ReadUiEventToggleReadStatus(bookId: header.bookId, chapterNumber: header.chapterNumber))
            }
            ReadChapterStepButton(
                suggestion: header.navigationSuggestions.next,
                isNext: true,
                strings: strings,
                onEvent: onEvent
            )
        }
        .padding(.horizontal)
        .padding(.vertical, 8)
        .background(.bar)
        .overlay(alignment: .top) {
            Divider()
        }
    }
}

/// Marks the chapter read, or back to unread once it is.
struct ReadStatusButton: View {
    let isRead: Bool
    let strings: ReadText
    let onToggle: () -> Void

    var body: some View {
        styled(
            Button(action: onToggle) {
                Label(
                    strings.text(isRead ? "status_read" : "mark_as_read"),
                    systemImage: isRead ? "checkmark.circle.fill" : "circle"
                )
                .contentTransition(.symbolEffect(.replace))
                .frame(maxWidth: .infinity)
            }
        )
        .controlSize(.large)
        .buttonBorderShape(.capsule)
        .accessibilityHint(isRead ? strings.text("mark_as_unread_hint") : "")
        .sensoryFeedback(.success, trigger: isRead) { wasRead, isReadNow in !wasRead && isReadNow }
    }

    @ViewBuilder
    private func styled(_ button: some View) -> some View {
        if isRead {
            button.buttonStyle(.bordered)
        } else {
            button.buttonStyle(.borderedProminent)
        }
    }
}

/// Opens the chapter before or after; disabled at either end of the reading order.
struct ReadChapterStepButton: View {
    let suggestion: ReadNavigationSuggestionModel?
    let isNext: Bool
    let strings: ReadText
    let onEvent: (any ReadUiEvent) -> Void

    var body: some View {
        Button {
            if let suggestion {
                onEvent(ReadUiEventOnNavigationSuggestionClick(suggestion: suggestion))
            }
        } label: {
            Image(systemName: isNext ? "chevron.forward" : "chevron.backward")
                .font(.body.weight(.semibold))
                .frame(minWidth: 28, minHeight: 28)
        }
        .buttonStyle(.bordered)
        .buttonBorderShape(.circle)
        .controlSize(.large)
        .disabled(suggestion == nil)
        .accessibilityLabel(strings.text(isNext ? "next_chapter" : "previous_chapter"))
        .accessibilityValue(suggestion.map { strings.chapterTitle($0) } ?? "")
    }
}
