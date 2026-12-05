import SwiftUI

/// The width a study's text column keeps on an iPad or in landscape.
let studyContentMaxWidth: CGFloat = 680

/// The corner radius of a study's cards.
let studyCardCornerRadius: CGFloat = 20

/// The offer to generate a study: its symbol, title and badge, what generating costs, and the button.
struct StudyHeroView: View {
    let systemImage: String
    let title: String
    let badge: StudyBadgeText?
    /// Shows a placeholder badge while the badge waits for the free studies left.
    var isBadgeLoading = false
    let subtitle: String
    let buttonSystemImage: String
    let buttonTitle: String
    let isLoading: Bool
    let onClick: () -> Void

    var body: some View {
        StudyMessageLayout(
            systemImage: systemImage,
            message: subtitle,
            buttonTitle: buttonTitle,
            buttonSystemImage: buttonSystemImage,
            isLoading: isLoading,
            onClick: onClick
        ) {
            HStack(spacing: 8) {
                Text(title)
                    .font(.title2.bold())
                    .accessibilityAddTraits(.isHeader)
                if let badge {
                    StudyBadge(badge: badge, isNeutral: true)
                } else if isBadgeLoading {
                    StudyBadgeSkeleton()
                }
            }
        }
    }
}

/// What a study shows in place of its text, centered: a symbol on its tile, a title, a message and the screen's one
/// filled button. The offer to generate it and its failure are both drawn with it.
struct StudyMessageLayout<Title: View>: View {
    private let messageMaxWidth: CGFloat = 300

    let systemImage: String
    let message: String
    let buttonTitle: String
    var buttonSystemImage: String? = nil
    var isLoading = false
    let onClick: () -> Void
    @ViewBuilder let title: Title

    var body: some View {
        StudyCenteredScroll {
            VStack(spacing: 16) {
                StudyHeroTile(systemImage: systemImage)
                title
                Text(message)
                    .font(.body)
                    .foregroundStyle(.secondary)
                    .multilineTextAlignment(.center)
                    .frame(maxWidth: messageMaxWidth)
                Button(action: onClick) {
                    ZStack {
                        // Keeps the button's width while the spinner shows.
                        WideLabel(title: buttonTitle, systemImage: buttonSystemImage)
                            .opacity(isLoading ? 0 : 1)
                        if isLoading {
                            ProgressView()
                        }
                    }
                    .fontWeight(.semibold)
                    .padding(.horizontal, 8)
                }
                .studyMainButtonStyle()
                .disabled(isLoading)
                .padding(.top, 8)
            }
            .padding(.horizontal, 24)
            .padding(.vertical, 40)
        }
    }

    /// The button's label, with its symbol when it has one.
    private struct WideLabel: View {
        let title: String
        let systemImage: String?

        var body: some View {
            if let systemImage {
                Label(title, systemImage: systemImage)
            } else {
                Text(title)
            }
        }
    }
}

/// The symbol over a study's offer, progress or failure: in the tint on a neutral tile, so the screen's one filled
/// control stays its button.
struct StudyHeroTile: View {
    private let tileSize: CGFloat = 64

    let systemImage: String

    var body: some View {
        Image(systemName: systemImage)
            .font(.system(size: 28, weight: .medium))
            .foregroundStyle(Color.accentColor)
            .frame(width: tileSize, height: tileSize)
            .background(.fill.tertiary, in: RoundedRectangle(cornerRadius: 20))
            .accessibilityHidden(true)
    }
}

extension View {
    /// A study screen's one filled control: a large capsule in the tint.
    func studyMainButtonStyle() -> some View {
        buttonStyle(.borderedProminent)
            .buttonBorderShape(.capsule)
            .controlSize(.large)
    }
}

/// A scrolling column centered in the screen while it fits, so long text in a large Dynamic Type size still scrolls.
struct StudyCenteredScroll<Content: View>: View {
    @ViewBuilder let content: Content

    var body: some View {
        GeometryReader { proxy in
            ScrollView {
                content
                    .frame(maxWidth: .infinity, minHeight: proxy.size.height)
            }
            .scrollBounceBehavior(.basedOnSize)
        }
    }
}

/// A small label beside a study's title, tinted with the accent for Pro or a generated study.
struct StudyBadge: View {
    let badge: StudyBadgeText
    /// Draws an accent badge as a neutral one, beside a screen's one filled control.
    var isNeutral = false

    var body: some View {
        let isAccent = badge.isAccent && !isNeutral
        Text(badge.text)
            .font(.caption2.bold())
            .padding(.horizontal, 6)
            .padding(.vertical, 2)
            .foregroundStyle(isAccent ? Color.accentColor : Color.secondary)
            .background(
                isAccent ? Color.accentColor.opacity(0.12) : Color(uiColor: .tertiarySystemFill),
                in: RoundedRectangle(cornerRadius: 6)
            )
    }
}

/// Holds a badge's place while the free studies left load, like the shared card's shimmering badge.
struct StudyBadgeSkeleton: View {
    var body: some View {
        // Never read: the redaction draws the badge's shape in place of its text.
        StudyBadge(badge: StudyBadgeText(text: "0 free", isAccent: false))
            .redacted(reason: .placeholder)
            .accessibilityHidden(true)
    }
}

/// The study being written: what the AI is doing, how far it got, and each phase's state.
struct StudyGeneratingView: View {
    private let textMaxWidth: CGFloat = 300

    let strings: StudyText
    let subtitle: String
    let phases: [String]
    let currentPhaseIndex: Int

    var body: some View {
        StudyCenteredScroll {
            VStack(spacing: 16) {
                StudyHeroTile(systemImage: "sparkles")
                    .symbolEffect(.pulse)
                Text(strings.text("generating_title"))
                    .font(.title2.bold())
                    .multilineTextAlignment(.center)
                    .accessibilityAddTraits(.isHeader)
                Text(subtitle)
                    .font(.footnote)
                    .foregroundStyle(.secondary)
                    .multilineTextAlignment(.center)
                    .frame(maxWidth: textMaxWidth)
                ProgressView(value: Double(min(currentPhaseIndex, phases.count)), total: Double(max(phases.count, 1)))
                    .frame(maxWidth: 220)
                    .animation(.default, value: currentPhaseIndex)
                VStack(alignment: .leading, spacing: 0) {
                    ForEach(Array(phases.enumerated()), id: \.offset) { index, phase in
                        phaseRow(title: phase, index: index)
                    }
                }
                .frame(maxWidth: textMaxWidth, alignment: .leading)
                .padding(.top, 8)
            }
            .padding(32)
        }
    }

    private func phaseRow(title: String, index: Int) -> some View {
        let isDone = index < currentPhaseIndex
        let isActive = index == currentPhaseIndex
        return HStack(spacing: 12) {
            Group {
                if isDone {
                    Image(systemName: "checkmark.circle.fill")
                        .foregroundStyle(Color.accentColor)
                } else if isActive {
                    ProgressView()
                        .controlSize(.small)
                } else {
                    Image(systemName: "circle")
                        .foregroundStyle(.tertiary)
                }
            }
            .font(.title3)
            .frame(width: 24, height: 24)
            .accessibilityHidden(true)
            Text(title)
                .font(.body)
                .fontWeight(isActive ? .semibold : .regular)
                .foregroundStyle(isDone || isActive ? Color.primary : Color.secondary)
        }
        .padding(.vertical, 8)
        .accessibilityElement(children: .combine)
    }
}

/// A study that failed to generate, with the reason and a retry.
struct StudyErrorView: View {
    let strings: StudyText
    let isOffline: Bool
    let onRetry: () -> Void

    var body: some View {
        StudyMessageLayout(
            systemImage: isOffline ? "wifi.slash" : "exclamationmark.triangle",
            message: strings.text(isOffline ? "connection_error_message" : "error"),
            buttonTitle: strings.text("retry"),
            onClick: onRetry
        ) {
            Text(strings.text("generation_error_title"))
                .font(.title2.bold())
                .multilineTextAlignment(.center)
                .accessibilityAddTraits(.isHeader)
        }
    }
}

/// The note under every study that the AI wrote it.
struct StudyDisclaimer: View {
    let strings: StudyText

    var body: some View {
        Label {
            Text(strings.text("disclaimer"))
                .font(.subheadline)
                .foregroundStyle(.secondary)
        } icon: {
            Image(systemName: "sparkles")
                .font(.subheadline)
                .foregroundStyle(.secondary)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.horizontal, 14)
        .padding(.vertical, 12)
        .background(.fill.tertiary, in: RoundedRectangle(cornerRadius: 12))
    }
}

/// A heading over a study's section: a small bold label in capitals.
struct StudySectionLabel: View {
    let text: String
    var isFirst = false

    var body: some View {
        Text(text)
            .font(.footnote.bold())
            .textCase(.uppercase)
            .kerning(0.6)
            .foregroundStyle(.secondary)
            .padding(.top, isFirst ? 0 : 12)
            .frame(maxWidth: .infinity, alignment: .leading)
            .accessibilityAddTraits(.isHeader)
    }
}

/// Text that shows its first lines and a "Show more" button when it has more. The caller keeps whether it's expanded,
/// so the text stays open when its tab or section is drawn again.
struct StudyExpandableText: View {
    private let collapsedLineLimit = 3

    let text: String
    let strings: StudyText
    @Binding var isExpanded: Bool

    @State private var isTruncated = false

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(text)
                .font(.body)
                .lineLimit(isExpanded ? nil : collapsedLineLimit)
                .frame(maxWidth: .infinity, alignment: .leading)
                .background(truncationReader)
            if isTruncated || isExpanded {
                Button(strings.text(isExpanded ? "show_less" : "show_more")) {
                    withAnimation { isExpanded.toggle() }
                }
                .font(.subheadline.weight(.semibold))
                .buttonStyle(.borderless)
            }
        }
    }

    /// Tells whether the collapsed text hides lines: the whole text fits in the collapsed height only when it doesn't.
    private var truncationReader: some View {
        ViewThatFits(in: .vertical) {
            Text(text)
                .font(.body)
                .fixedSize(horizontal: false, vertical: true)
                .hidden()
                .onAppear { isTruncated = false }
            Color.clear
                .onAppear { isTruncated = true }
        }
    }
}

/// A card that shows a title and reveals its body on a tap. The caller keeps whether it's expanded, so the card stays
/// open when its tab is drawn again.
struct StudyDisclosureCard: View {
    let title: String
    let detail: String
    @Binding var isExpanded: Bool

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            Button {
                withAnimation { isExpanded.toggle() }
            } label: {
                HStack(spacing: 10) {
                    Text(title)
                        .font(.body.weight(.semibold))
                        .foregroundStyle(.primary)
                        .multilineTextAlignment(.leading)
                        .frame(maxWidth: .infinity, alignment: .leading)
                    Image(systemName: "chevron.down")
                        .font(.subheadline.weight(.semibold))
                        .foregroundStyle(.secondary)
                        .rotationEffect(.degrees(isExpanded ? 180 : 0))
                        .accessibilityHidden(true)
                }
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            if isExpanded {
                Text(detail)
                    .font(.body)
                    .foregroundStyle(.secondary)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .transition(.opacity)
            }
        }
        .studyCard()
    }
}

extension View {
    /// A card of a study's content: the grouped background's card, never glass.
    func studyCard() -> some View {
        padding(16)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(GroupedCard.background, in: RoundedRectangle(cornerRadius: studyCardCornerRadius))
    }
}

/// The header a study shows beside the day or the reader, where it has no bar: its symbol and title over what it
/// explains, and the pane's own action at the end.
struct StudyPaneHeader<Action: View>: View {
    let title: String
    let subtitle: String?
    @ViewBuilder let action: Action

    var body: some View {
        HStack(spacing: 12) {
            Image(systemName: "sparkles")
                .font(.title3)
                .foregroundStyle(Color.accentColor)
                .accessibilityHidden(true)
            VStack(alignment: .leading, spacing: 2) {
                Text(title)
                    .font(.title3.bold())
                    .accessibilityAddTraits(.isHeader)
                if let subtitle {
                    Text(subtitle)
                        .font(.subheadline)
                        .foregroundStyle(.secondary)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            action
        }
    }
}

/// Lays chips out in rows, wrapping to the next row when one is full.
/// Callers write `StudyFlowLayout().callAsFunction { ... }`, since a trailing closure right after the type reads as its
/// initializer's argument.
struct StudyFlowLayout: Layout {
    var spacing: CGFloat = 6

    func sizeThatFits(proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) -> CGSize {
        let maxWidth = proposal.width ?? .infinity
        let rows = arrange(maxWidth: maxWidth, subviews: subviews)
        let width = rows.map { $0.width }.max() ?? 0
        let height = rows.map { $0.height }.reduce(0, +) + spacing * CGFloat(max(rows.count - 1, 0))
        return CGSize(width: min(width, maxWidth), height: height)
    }

    func placeSubviews(in bounds: CGRect, proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) {
        let rows = arrange(maxWidth: bounds.width, subviews: subviews)
        var y = bounds.minY
        for row in rows {
            var x = bounds.minX
            for item in row.items {
                subviews[item.index].place(
                    at: CGPoint(x: x, y: y),
                    anchor: .topLeading,
                    proposal: ProposedViewSize(width: item.size.width, height: item.size.height)
                )
                x += item.size.width + spacing
            }
            y += row.height + spacing
        }
    }

    private struct Item {
        let index: Int
        let size: CGSize
    }

    private struct Row {
        var items: [Item] = []
        var width: CGFloat = 0
        var height: CGFloat = 0
    }

    private func arrange(maxWidth: CGFloat, subviews: Subviews) -> [Row] {
        var rows: [Row] = []
        var current = Row()
        for index in subviews.indices {
            var size = subviews[index].sizeThatFits(.unspecified)
            if size.width > maxWidth {
                // A chip wider than the row wraps its text instead of overflowing.
                size = subviews[index].sizeThatFits(ProposedViewSize(width: maxWidth, height: nil))
            }
            if !current.items.isEmpty, current.width + spacing + size.width > maxWidth {
                rows.append(current)
                current = Row()
            }
            current.width += (current.items.isEmpty ? 0 : spacing) + size.width
            current.height = max(current.height, size.height)
            current.items.append(Item(index: index, size: size))
        }
        if !current.items.isEmpty {
            rows.append(current)
        }
        return rows
    }
}
