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
    /// What the study costs (free studies left, Pro, or already generated); nil until the reader knows.
    let badge: StudyBadgeText?
    let strings: ReadText
    let onTap: () -> Void

    var body: some View {
        Button(action: onTap) {
            HStack(spacing: 14) {
                Image(systemName: "sparkles")
                    .font(.title3)
                    .foregroundStyle(.tint)
                    .frame(width: 44, height: 44)
                    .background(Color(uiColor: .systemBackground), in: Circle())
                    .accessibilityHidden(true)
                VStack(alignment: .leading, spacing: 2) {
                    // The badge sits beside the title while both fit on a line, and under it otherwise.
                    ViewThatFits(in: .horizontal) {
                        HStack(spacing: 8) {
                            titleAndBadge
                        }
                        VStack(alignment: .leading, spacing: 4) {
                            titleAndBadge
                        }
                    }
                    Text(subtitle)
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                }
                Spacer(minLength: 8)
                DisclosureChevron()
            }
            .padding(16)
            .contentShape(RoundedRectangle(cornerRadius: GroupedCard.cornerRadius))
            // The card is a button that stands out at the end of the text, on glass washed with the accent.
            .tintedGlassCard(cornerRadius: GroupedCard.cornerRadius)
        }
        .buttonStyle(.plain)
    }

    @ViewBuilder
    private var titleAndBadge: some View {
        Text(strings.text("study_card_title"))
            .font(.callout.weight(.semibold))
            .foregroundStyle(.primary)
        if let badge {
            StudyBadge(badge: badge, isNeutral: true)
                .fixedSize()
        }
    }

    private var subtitle: String {
        guard let chapterLabel else { return strings.text("study_card_subtitle") }
        return strings.format("study_card_subtitle_with_chapter", chapterLabel)
    }
}

/// Ends each chapter. Paged reading names the chapters before and after, since the read button is in the reader's
/// bar; vertical reading, which has no bar and the next chapter right below, ends each chapter with its read button.
struct ReadChapterEndRow: View {
    private static let readButtonMaxWidth: CGFloat = 280

    let chapter: ReadChapterUiModel
    let suggestions: ReadNavigationSuggestionsModel?
    let strings: ReadText
    let onEvent: (any ReadUiEvent) -> Void

    var body: some View {
        Group {
            if let suggestions {
                HStack(spacing: 12) {
                    ReadChapterNamedStep(
                        suggestion: suggestions.previous,
                        isNext: false,
                        strings: strings,
                        onEvent: onEvent
                    )
                    Spacer(minLength: 0)
                    ReadChapterNamedStep(suggestion: suggestions.next, isNext: true, strings: strings, onEvent: onEvent)
                }
            } else {
                ReadStatusButton(isRead: chapter.isRead, placement: .inline, strings: strings) {
                    onEvent(
                        ReadUiEventToggleReadStatus(
                            bookId: chapter.chapter.bookId,
                            chapterNumber: chapter.chapter.chapterNumber
                        )
                    )
                }
                .frame(maxWidth: Self.readButtonMaxWidth)
                .frame(maxWidth: .infinity)
            }
        }
        .padding(.vertical, 24)
    }
}

/// The chapter before or after, by name, at the end of the text; nothing at either end of the reading order.
private struct ReadChapterNamedStep: View {
    let suggestion: ReadNavigationSuggestionModel?
    let isNext: Bool
    let strings: ReadText
    let onEvent: (any ReadUiEvent) -> Void

    var body: some View {
        if let suggestion {
            Button {
                onEvent(ReadUiEventOnNavigationSuggestionClick(suggestion: suggestion))
            } label: {
                HStack(spacing: 10) {
                    if !isNext {
                        chevron
                    }
                    VStack(alignment: isNext ? .trailing : .leading, spacing: 0) {
                        Text(strings.text(isNext ? "next" : "previous"))
                            .font(.caption)
                            .foregroundStyle(.secondary)
                        Text(strings.chapterTitle(suggestion))
                            .font(.subheadline.weight(.semibold))
                            .foregroundStyle(.primary)
                            .lineLimit(2)
                            .multilineTextAlignment(isNext ? .trailing : .leading)
                    }
                    if isNext {
                        chevron
                    }
                }
                .padding(.horizontal, 14)
                .padding(.vertical, 6)
                .background(.fill.tertiary, in: RoundedRectangle(cornerRadius: 18))
                .contentShape(RoundedRectangle(cornerRadius: 18))
            }
            .buttonStyle(.plain)
            .accessibilityLabel(strings.text(isNext ? "next_chapter" : "previous_chapter"))
            .accessibilityValue(strings.chapterTitle(suggestion))
        }
    }

    private var chevron: some View {
        Image(systemName: isNext ? "chevron.forward" : "chevron.backward")
            .font(.footnote.weight(.semibold))
            .foregroundStyle(.secondary)
    }
}

/// The paged reader's bar, floating over the end of the text: a group with the chapter before, the listen button when
/// listening is offered and the chapter after, and beside it the chapter's read button, the reader's one filled
/// control.
struct ReadBottomBar<Listen: View>: View {
    let header: ReadHeaderUiModel
    let strings: ReadText
    let onEvent: (any ReadUiEvent) -> Void
    @ViewBuilder let listen: Listen

    var body: some View {
        HStack(spacing: 8) {
            HStack(spacing: 2) {
                ReadChapterStepButton(
                    suggestion: header.navigationSuggestions.previous,
                    isNext: false,
                    strings: strings,
                    onEvent: onEvent
                )
                listen
                ReadChapterStepButton(
                    suggestion: header.navigationSuggestions.next,
                    isNext: true,
                    strings: strings,
                    onEvent: onEvent
                )
            }
            .padding(.horizontal, 6)
            .padding(.vertical, 4)
            .glassControlGroup()
            ReadStatusButton(isRead: header.isChapterRead, strings: strings) {
                onEvent(ReadUiEventToggleReadStatus(bookId: header.bookId, chapterNumber: header.chapterNumber))
            }
        }
        .padding(.horizontal)
        .padding(.top, 8)
        .padding(.bottom, 8)
        .frame(maxWidth: .infinity)
    }
}

/// Marks the chapter read, or back to unread once it is.
struct ReadStatusButton: View {
    /// Where the button stands, which decides how a read chapter's button steps back.
    enum Placement {
        /// Floating over the text beside the chapter controls: a glass capsule.
        case floating
        /// In a navigation bar, which draws its own glass under each item and shows the symbol alone.
        case bar
        /// In the text, at a chapter's end in vertical reading: bordered, since content never sits on glass.
        case inline
    }

    let isRead: Bool
    var placement: Placement = .floating
    let strings: ReadText
    let onToggle: () -> Void

    var body: some View {
        Button(action: onToggle) {
            Label(
                strings.text(isRead ? "status_read" : "mark_as_read"),
                systemImage: isRead ? "checkmark.circle.fill" : "circle"
            )
            .contentTransition(.symbolEffect(.replace))
            .fontWeight(.semibold)
            .lineLimit(1)
            .minimumScaleFactor(0.75)
            .readStateTint(isRead)
        }
        // Filled while it is the next step; a read chapter's button steps back.
        .readStatusButtonStyle(isRead: isRead, placement: placement)
        .controlSize(placement == .bar ? .regular : .large)
        .buttonBorderShape(.capsule)
        .accessibilityHint(isRead ? strings.text("mark_as_unread_hint") : "")
        .sensoryFeedback(.success, trigger: isRead) { wasRead, isReadNow in !wasRead && isReadNow }
    }
}

private extension View {
    @ViewBuilder
    func readStatusButtonStyle(isRead: Bool, placement: ReadStatusButton.Placement) -> some View {
        if !isRead {
            buttonStyle(.borderedProminent)
        } else {
            switch placement {
            case .floating: floatingSecondaryButtonStyle()
            case .bar: buttonStyle(.automatic)
            case .inline: buttonStyle(.bordered)
            }
        }
    }

    /// A read chapter's state is drawn in the tint, like every other state; an unread one keeps the color its
    /// button style gives it, which a bar before Liquid Glass draws with no fill behind.
    @ViewBuilder
    func readStateTint(_ isRead: Bool) -> some View {
        if isRead {
            foregroundStyle(.tint)
        } else {
            self
        }
    }
}

/// Opens the chapter before or after from the reader's bar, by its arrow alone for lack of room; disabled at either
/// end of the reading order.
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
                .frame(minWidth: 44, minHeight: 44)
                .contentShape(Circle())
        }
        .buttonStyle(.borderless)
        .foregroundStyle(suggestion == nil ? .tertiary : .primary)
        .disabled(suggestion == nil)
        .accessibilityLabel(strings.text(isNext ? "next_chapter" : "previous_chapter"))
        .accessibilityValue(suggestion.map { strings.chapterTitle($0) } ?? "")
    }
}
