import SwiftUI

/// The width a study's text column keeps on an iPad or in landscape, like the shared study's.
let studyContentMaxWidth: CGFloat = 720

/// The offer to generate a study: its symbol, title and badge, what generating costs, and the button.
struct StudyHeroView: View {
    private let messageMaxWidth: CGFloat = 300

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
        StudyCenteredScroll {
            VStack(spacing: 16) {
                AccentIconTile(systemImage: systemImage)
                HStack(spacing: 8) {
                    Text(title)
                        .font(.title2.bold())
                        .accessibilityAddTraits(.isHeader)
                    if let badge {
                        StudyBadge(badge: badge)
                    } else if isBadgeLoading {
                        StudyBadgeSkeleton()
                    }
                }
                Text(subtitle)
                    .font(.body)
                    .foregroundStyle(.secondary)
                    .multilineTextAlignment(.center)
                    .frame(maxWidth: messageMaxWidth)
                Button(action: onClick) {
                    ZStack {
                        // Keeps the button's width while the spinner shows.
                        Label(buttonTitle, systemImage: buttonSystemImage)
                            .opacity(isLoading ? 0 : 1)
                        if isLoading {
                            ProgressView()
                        }
                    }
                    .fontWeight(.semibold)
                    .padding(.horizontal, 8)
                }
                .buttonStyle(.borderedProminent)
                .controlSize(.large)
                .disabled(isLoading)
                .padding(.top, 8)
            }
            .padding(.horizontal, 32)
            .padding(.vertical, 40)
        }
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

/// A study's symbol on a small rounded tile: tinted with the accent, or filled with it for a study that is ready.
struct StudySymbolTile: View {
    let systemImage: String
    let size: CGFloat
    var isFilled = false
    var isPulsing = false

    var body: some View {
        Image(systemName: systemImage)
            .font(.system(size: size * 0.46, weight: .semibold))
            .foregroundStyle(isFilled ? Color.white : Color.accentColor)
            .symbolEffect(.pulse, isActive: isPulsing)
            .frame(width: size, height: size)
            .background(
                isFilled ? Color.accentColor : Color.accentColor.opacity(0.15),
                in: RoundedRectangle(cornerRadius: size * 0.28)
            )
            .accessibilityHidden(true)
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
                AccentIconTile(systemImage: "sparkles")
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
                .font(.subheadline)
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
        ContentUnavailableView {
            Label(strings.text("generation_error_title"), systemImage: isOffline ? "wifi.slash" : "exclamationmark.icloud")
        } description: {
            Text(strings.text(isOffline ? "connection_error_message" : "error"))
        } actions: {
            Button(action: onRetry) {
                Label(strings.text("retry"), systemImage: "arrow.clockwise")
                    .fontWeight(.semibold)
            }
            .buttonStyle(.borderedProminent)
        }
    }
}

/// The note under every study that the AI wrote it.
struct StudyDisclaimer: View {
    let strings: StudyText

    var body: some View {
        Label {
            Text(strings.text("disclaimer"))
                .font(.footnote)
                .foregroundStyle(.secondary)
        } icon: {
            Image(systemName: "sparkles")
                .font(.footnote)
                .foregroundStyle(.tertiary)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.horizontal, 14)
        .padding(.vertical, 12)
        .background(Color(uiColor: .secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 12))
    }
}

/// A heading over a study's section, like the shared study's small bold labels.
struct StudySectionLabel: View {
    let text: String
    var isFirst = false

    var body: some View {
        Text(text)
            .font(.caption.bold())
            .kerning(0.5)
            .foregroundStyle(.secondary)
            .padding(.top, isFirst ? 0 : 18)
            .padding(.bottom, 2)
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
                .font(.body.weight(.medium))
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
                        .font(.subheadline.weight(.semibold))
                        .foregroundStyle(.primary)
                        .multilineTextAlignment(.leading)
                        .frame(maxWidth: .infinity, alignment: .leading)
                    Image(systemName: "chevron.down")
                        .font(.footnote.weight(.semibold))
                        .foregroundStyle(.tertiary)
                        .rotationEffect(.degrees(isExpanded ? 180 : 0))
                        .accessibilityHidden(true)
                }
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            if isExpanded {
                Text(detail)
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .transition(.opacity)
            }
        }
        .padding(.horizontal, 16)
        .padding(.vertical, 14)
        .background(Color(uiColor: .secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 14))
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
