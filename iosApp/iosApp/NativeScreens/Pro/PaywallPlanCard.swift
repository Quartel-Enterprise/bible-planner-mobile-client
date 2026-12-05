import Shared
import SwiftUI

/// A plan to pick: its name and terms, its price, and the savings badge the annual plan gets. The selected plan is
/// outlined in the tint; nothing on the card is filled with it, since the subscribe button is the screen's one.
struct PaywallPlanCard: View {
    let plan: SubscriptionPlanPresentationModel
    let kind: PlanKind
    /// Stacks the price under the terms, for two cards side by side.
    let isStacked: Bool
    let strings: ProText
    let onSelect: () -> Void

    var body: some View {
        let cornerRadius = PaywallMetrics.cardCornerRadius
        Button(action: onSelect) {
            Group {
                if isStacked {
                    VStack(alignment: .leading, spacing: 4) {
                        terms
                        (Text(plan.priceDescription).font(.title3.bold())
                            + Text(verbatim: "/\(strings.planUnit(kind))").font(.footnote).foregroundStyle(.secondary))
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                } else {
                    HStack(spacing: 12) {
                        terms
                        Spacer(minLength: 8)
                        VStack(alignment: .trailing, spacing: 2) {
                            Text(plan.priceDescription)
                                .font(.title3.bold())
                            Text(strings.planPeriod(kind))
                                .font(.footnote)
                                .foregroundStyle(.secondary)
                        }
                    }
                }
            }
            .padding(16)
            .frame(maxHeight: isStacked ? .infinity : nil, alignment: .top)
            .background(GroupedCard.background, in: RoundedRectangle(cornerRadius: cornerRadius))
            .overlay(
                RoundedRectangle(cornerRadius: cornerRadius)
                    .strokeBorder(plan.isSelected ? Color.accentColor : Color.clear, lineWidth: 2)
            )
            .contentShape(RoundedRectangle(cornerRadius: cornerRadius))
        }
        .buttonStyle(.plain)
        .accessibilityElement(children: .combine)
        .accessibilityAddTraits(plan.isSelected ? .isSelected : [])
        .animation(.default, value: plan.isSelected)
    }

    private var terms: some View {
        VStack(alignment: .leading, spacing: 2) {
            // Beside the title while both fit on a line, and under it in a narrow card or a large text size.
            let title = Text(strings.planTitle(kind)).font(.headline)
            if let savePercentage = plan.savePercentage {
                let badge = saveBadge(Int(savePercentage.intValue))
                ViewThatFits(in: .horizontal) {
                    HStack(spacing: 6) {
                        title
                        badge
                    }
                    VStack(alignment: .leading, spacing: 4) {
                        title
                        badge
                    }
                }
            } else {
                title
            }
            Text(strings.planDescription(kind))
                .font(.footnote)
                .foregroundStyle(.secondary)
                .multilineTextAlignment(.leading)
        }
    }

    private func saveBadge(_ percentage: Int) -> some View {
        Text(strings.format("save_percent", percentage))
            .font(.caption2.bold())
            // Under the title in a narrow card (see `terms`), and smaller still rather than past the card's outline.
            .lineLimit(1)
            .minimumScaleFactor(0.7)
            .foregroundStyle(.primary)
            .padding(.horizontal, 8)
            .padding(.vertical, 2)
            .background(.fill.tertiary, in: Capsule())
    }
}
