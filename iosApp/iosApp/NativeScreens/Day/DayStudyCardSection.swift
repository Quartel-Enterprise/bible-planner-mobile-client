import Shared
import SwiftUI

/// The day's way into its AI study, like the shared card: a placeholder while it loads, the offer to generate the
/// study with the free studies left or the Pro badge, the study being generated, or the study to view.
struct DayStudyCardSection: View {
    let model: DayStudyCardModel
    let strings: StudyText

    var body: some View {
        Section {
            if let card = model.card {
                if let generation = model.state?.generation {
                    generatingRow(generation: generation)
                        .listRowBackground(Self.tintedBackground)
                } else {
                    let isLocked = DayStudyCardModeKind(card.mode) == .locked
                    idleRow(card: card, isLocked: isLocked)
                        .listRowBackground(isLocked ? Color(uiColor: .secondarySystemGroupedBackground) : Self.tintedBackground)
                }
            } else {
                skeletonRow
                    .listRowBackground(Self.tintedBackground)
            }
        }
    }

    /// The accent wash the card takes while it offers or shows a study, as the shared card's tinted container.
    private static let tintedBackground = Color.accentColor.opacity(0.12)

    private func idleRow(card: DayStudyCardUiModel, isLocked: Bool) -> some View {
        let isOpening = model.state?.isOpeningStudy ?? false
        return DayStudyCardRow(systemImage: isLocked ? "lock.fill" : "sparkles") {
            HStack(spacing: 6) {
                Text(strings.text("day_title"))
                    .font(.headline)
                if let badge = strings.dayBadge(card) {
                    StudyBadge(badge: badge)
                } else if strings.isDayBadgeLoading(card) {
                    StudyBadgeSkeleton()
                }
            }
            Text(strings.daySubtitle(card))
                .font(.subheadline)
                .foregroundStyle(.secondary)
        } trailing: {
            Button(action: model.onCardClick) {
                ZStack {
                    // Keeps the button's width while the spinner shows.
                    Text(strings.dayButton(card))
                        .opacity(isOpening ? 0 : 1)
                    if isOpening {
                        ProgressView()
                    }
                }
                .fontWeight(.semibold)
            }
            .buttonStyle(.borderedProminent)
            .buttonBorderShape(.capsule)
            .controlSize(.small)
            .disabled(isOpening)
        }
    }

    private func generatingRow(generation: DayStudyGenerationUiModel) -> some View {
        let phaseIndex = Int(generation.currentPhaseIndex)
        let phaseCount = strings.dayPhases.count
        return DayStudyCardRow(systemImage: "sparkles", isPulsing: true) {
            Text(strings.text("day_card_generating_title"))
                .font(.headline)
            Text(strings.dayPhase(index: phaseIndex))
                .font(.subheadline)
                .foregroundStyle(.secondary)
            ProgressView(value: Double(min(phaseIndex, phaseCount)), total: Double(phaseCount))
                .padding(.top, 6)
                .animation(.default, value: phaseIndex)
        } trailing: {
            Button(strings.text("day_view"), action: model.onCardClick)
                .fontWeight(.semibold)
                .buttonStyle(.borderless)
        }
    }

    /// Holds the card's place while it loads, like the shared card's shimmering skeleton.
    private var skeletonRow: some View {
        DayStudyCardRow(systemImage: "sparkles") {
            Text(strings.text("day_title"))
                .font(.headline)
            Text(strings.text("day_view_hint"))
                .font(.subheadline)
        } trailing: {
            Button(strings.text("generate")) {}
                .buttonStyle(.borderedProminent)
                .buttonBorderShape(.capsule)
                .controlSize(.small)
        }
        .redacted(reason: .placeholder)
        .disabled(true)
        .accessibilityHidden(true)
    }
}

/// The card's layout: its symbol, its text, and the button at its end.
private struct DayStudyCardRow<Content: View, Trailing: View>: View {
    let systemImage: String
    var isPulsing = false
    @ViewBuilder let content: Content
    @ViewBuilder let trailing: Trailing

    var body: some View {
        HStack(spacing: 14) {
            StudySymbolTile(systemImage: systemImage, size: 46, isPulsing: isPulsing)
            VStack(alignment: .leading, spacing: 2) {
                content
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .accessibilityElement(children: .combine)
            trailing
        }
        .padding(.vertical, 6)
    }
}
