import Shared
import SwiftUI

/// A plan to pick: its name and terms, its price, and the savings badge the annual plan gets.
struct PaywallPlanCard: View {
    private let cornerRadius: CGFloat = 16

    let plan: SubscriptionPlanPresentationModel
    let kind: PlanKind
    let strings: ProText
    let onSelect: () -> Void

    var body: some View {
        Button(action: onSelect) {
            HStack(spacing: 12) {
                Image(systemName: plan.isSelected ? "checkmark.circle.fill" : "circle")
                    .font(.title2)
                    .foregroundStyle(plan.isSelected ? Color.accentColor : Color.secondary)
                    .accessibilityHidden(true)
                VStack(alignment: .leading, spacing: 4) {
                    HStack(spacing: 8) {
                        Text(strings.planTitle(kind))
                            .font(.headline)
                        if let savePercentage = plan.savePercentage {
                            saveBadge(Int(savePercentage.intValue))
                        }
                    }
                    Text(strings.planDescription(kind))
                        .font(.subheadline)
                        .foregroundStyle(.secondary)
                }
                Spacer(minLength: 8)
                VStack(alignment: .trailing, spacing: 2) {
                    Text(plan.priceDescription)
                        .font(.title3.bold())
                    Text(strings.planPeriod(kind))
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
            }
            .padding(16)
            .background(Color(uiColor: .secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: cornerRadius))
            .overlay(
                RoundedRectangle(cornerRadius: cornerRadius)
                    .strokeBorder(
                        plan.isSelected ? Color.accentColor : Color(uiColor: .separator),
                        lineWidth: plan.isSelected ? 2 : 1
                    )
            )
            .contentShape(RoundedRectangle(cornerRadius: cornerRadius))
        }
        .buttonStyle(.plain)
        .accessibilityElement(children: .combine)
        .accessibilityAddTraits(plan.isSelected ? .isSelected : [])
        .animation(.default, value: plan.isSelected)
    }

    private func saveBadge(_ percentage: Int) -> some View {
        Text(strings.format("save_percent", percentage))
            .font(.caption2.bold())
            .foregroundStyle(.white)
            .padding(.horizontal, 6)
            .padding(.vertical, 2)
            .background(Color.accentColor, in: Capsule())
    }
}
